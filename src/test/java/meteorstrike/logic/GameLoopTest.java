package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for GameLoop.java. Uses the small test word file, so every
 * tier 1 word is "cat" or "sun".
 *
 * <p>Some of these tests were suggested by Claude. However, the implementation is original.</p>
 *
 * @author Ettore Woods
 */
public class GameLoopTest {

    /** Width of the test play area in pixels. */
    private static final double WIDTH = 800;
    /** Where the planet's surface begins in the test play area. */
    private static final double PLANET_Y = 500;

    /** The small test word bank. */
    private WordBank wordBank;
    /** The planet used by most tests, with 3 shield bars. */
    private Planet planet;

    /** Loads the test word file and makes a fresh planet before each test. */
    @BeforeEach
    public void setUp() {
        wordBank = new WordBank();
        wordBank.loadBank("/words/test_words.txt");
        planet = new Planet(3);
    }

    /**
     * Builds a loop for level 1 on NORMAL with a fixed seed.
     *
     * @return the loop
     */
    private GameLoop levelOne() {
        return new GameLoop(new Level(1), Difficulty.NORMAL, wordBank, planet,
                WIDTH, PLANET_Y, new Random(42));
    }

    /**
     * Types every letter of a word into the loop.
     *
     * @param loop the loop to type into
     * @param word the word to type
     */
    private void type(GameLoop loop, String word) {
        for (char c : word.toCharArray()) {
            loop.handleKey(c);
        }
    }

    /**
     * Finds a falling asteroid with another one within the Grapeshot radius
     * and a first letter no other asteroid shares, so typing it locks onto it
     * straight away and never finishes another word first.
     *
     * @param loop the loop to search
     * @return the asteroid, or null if there is none
     */
    private static Asteroid grapeshotCenter(GameLoop loop) {
        for (Asteroid c : loop.getAsteroids()) {
            if (c.isRedirected()) {
                continue;
            }
            boolean unique = true;
            boolean hasNeighbour = false;
            for (Asteroid a : loop.getAsteroids()) {
                if (a == c) {
                    continue;
                }
                unique &= a.getWord().charAt(0) != c.getWord().charAt(0);
                hasNeighbour |= a.distanceTo(c.getX(), c.getY()) <= PowerUp.GRAPESHOT_RADIUS;
            }
            if (unique && hasNeighbour) {
                return c;
            }
        }
        return null;
    }

    /** A new loop is playing with nothing on screen. */
    @Test
    public void startsPlayingAndEmpty() {
        GameLoop loop = levelOne();
        assertEquals(GameState.PLAYING, loop.getState());
        assertTrue(loop.getAsteroids().isEmpty());
    }

    /** The first frame spawns one asteroid, then one per spawn interval. */
    @Test
    public void spawnsAsteroidsOverTime() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        assertEquals(1, loop.getAsteroids().size());
        loop.tick(new Level(1).getSpawnRate());
        assertEquals(2, loop.getAsteroids().size());
    }

    /** Never more on screen than the level still needs. */
    @Test
    public void stopsSpawningAtRequiredCount() {
        GameLoop loop = levelOne();
        for (int i = 0; i < 50; i++) {
            loop.tick(0.05);
            planet.reset();
        }
        assertTrue(loop.getAsteroids().size() <= new Level(1).getRequiredAsteroids());
    }

    /** Asteroid speed uses the difficulty multiplier. */
    @Test
    public void speedUsesDifficulty() {
        GameLoop loop = new GameLoop(new Level(1), Difficulty.HARDCORE, wordBank, planet,
                WIDTH, PLANET_Y, new Random(1));
        assertEquals(new Level(1).getBaseSpeed() * new Level(1).getDifficultyMultiplier(Difficulty.HARDCORE),
                loop.getAsteroidSpeed(), 0.001);
    }

    /** Asteroids fall each frame. */
    @Test
    public void asteroidsMoveDown() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        double before = a.getY();
        loop.tick(0.5);
        assertTrue(a.getY() > before);
    }

    /** Typing a whole word destroys the asteroid and scores it. */
    @Test
    public void typingWordDestroysAsteroid() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        type(loop, a.getWord());
        assertFalse(loop.getAsteroids().contains(a));
        assertEquals(1, loop.getScore().getAsteroidsDestroyed());
        assertEquals(loop.getScore().pointsFor(a.getSize()), loop.getScore().getCurrentScore());
        assertNull(loop.getTarget());
    }

    /** The first letter locks a target and wrong letters count as errors. */
    @Test
    public void firstLetterLocksTarget() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        assertTrue(loop.handleKey(a.getWord().charAt(0)));
        assertSame(a, loop.getTarget());
        assertFalse(loop.handleKey('z'));
        assertEquals(1, loop.getScore().getErrorCount());
        assertSame(a, loop.getTarget());
    }

    /** Upper case letters type the same as lower case. */
    @Test
    public void upperCaseCounts() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        type(loop, a.getWord().toUpperCase());
        assertEquals(1, loop.getScore().getAsteroidsDestroyed());
    }

    /** An asteroid that reaches the planet removes shield. */
    @Test
    public void asteroidHitDamagesPlanet() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        loop.pause();
        loop.resume();
        // 40 px/s needs 12.5 s to fall 500 px; tick in small steps
        while (planet.getCurrentShield() == 3) {
            loop.tick(0.1);
        }
        assertTrue(planet.getCurrentShield() < 3);
    }

    /** The level is lost when the shield runs out. */
    @Test
    public void gameOverWhenShieldGone() {
        GameLoop loop = levelOne();
        for (int i = 0; i < 1000 && loop.getState() == GameState.PLAYING; i++) {
            loop.tick(0.1);
        }
        assertEquals(GameState.GAME_OVER, loop.getState());
        assertTrue(planet.planetHealthZero());
    }

    /**
     * Destroying enough asteroids on level 1 starts its titan fight instead of
     * clearing the level, and beating the titan clears it.
     */
    @Test
    public void levelClearedAfterRequiredAsteroidsAndTitan() {
        GameLoop loop = levelOne();
        int required = new Level(1).getRequiredAsteroids();
        boolean fightSeen = false;
        for (int i = 0; i < 5000 && loop.getState() == GameState.PLAYING; i++) {
            loop.tick(0.1);
            if (!fightSeen && loop.isBossFightActive()) {
                fightSeen = true;
                assertEquals(required, loop.getScore().getAsteroidsDestroyed());
            }
            for (Asteroid a : loop.getAsteroids()) {
                if (!a.isRedirected()) {
                    type(loop, a.getWord());
                    break;
                }
            }
        }
        assertTrue(fightSeen);
        assertEquals(GameState.LEVEL_CLEARED, loop.getState());
        assertTrue(loop.isBossDefeated());
    }

    /** Nothing moves while paused. */
    @Test
    public void pauseStopsTheLoop() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        double y = a.getY();
        loop.pause();
        loop.tick(1.0);
        assertEquals(y, a.getY(), 0.0001);
        assertFalse(loop.handleKey(a.getWord().charAt(0)));
        loop.resume();
        assertEquals(GameState.PLAYING, loop.getState());
    }

    /** Power-up keys do nothing without a charge. */
    @Test
    public void powerUpKeyWithoutChargeDoesNothing() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        assertFalse(loop.handleKey('3'));
        assertEquals(1, loop.getAsteroids().size());
        assertEquals(0, loop.getScore().getErrorCount());
    }

    /** Key 3 with a Mega Blast charge destroys and scores everything. */
    @Test
    public void megaBlastClearsScreen() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        loop.tick(new Level(1).getSpawnRate());
        int onScreen = loop.getAsteroids().size();
        loop.getPowerUps().collect(PowerUp.MEGA_BLAST);
        assertTrue(loop.handleKey('3'));
        assertTrue(loop.getAsteroids().isEmpty());
        assertEquals(onScreen, loop.getScore().getAsteroidsDestroyed());
        assertEquals(1, loop.getPowerUpsUsed());
    }

    /**
     * A Random whose nextDouble() is always 0, so every spawned asteroid
     * carries a power-up and they all spawn at the same x.
     */
    private static final class PowerUpRandom extends Random {
        /**
         * Creates the random source.
         *
         * @param seed the seed for every other random number
         */
        PowerUpRandom(long seed) {
            super(seed);
        }

        @Override
        public double nextDouble() {
            return 0.0;
        }
    }

    /**
     * Returns the inventory the player should have after spending one charge
     * of a power-up and then collecting the power-ups of the caught asteroids.
     *
     * @param before the inventory before the power-up was used
     * @param spent  the power-up that was used
     * @param caught the asteroids it caught
     * @return the expected inventory
     */
    private static PowerUpInventory expectedAfter(PowerUpInventory before, PowerUp spent, List<Asteroid> caught) {
        PowerUpInventory expected = new PowerUpInventory();
        for (PowerUp p : PowerUp.values()) {
            for (int i = 0; i < before.getCount(p); i++) {
                expected.collect(p);
            }
        }
        expected.use(spent);
        for (Asteroid a : caught) {
            expected.collect(a.getPowerUp());
        }
        return expected;
    }

    /** Asteroids wiped out by Mega Blast still give the player their power-ups. */
    @Test
    public void megaBlastCollectsPowerUps() {
        GameLoop loop = new GameLoop(new Level(1), Difficulty.NORMAL, wordBank, new Planet(50),
                WIDTH, 100_000, new PowerUpRandom(3));
        loop.tick(0.01);
        loop.tick(new Level(1).getSpawnRate());
        List<Asteroid> onScreen = new ArrayList<>(loop.getAsteroids());
        assertTrue(onScreen.size() >= 2);
        for (Asteroid a : onScreen) {
            assertTrue(a.isPowerUp());
        }
        loop.getPowerUps().collect(PowerUp.MEGA_BLAST);
        PowerUpInventory expected = expectedAfter(loop.getPowerUps(), PowerUp.MEGA_BLAST, onScreen);
        assertTrue(loop.handleKey('3'));
        assertTrue(loop.getAsteroids().isEmpty());

        int collected = 0;
        for (PowerUp p : PowerUp.values()) {
            assertEquals(expected.getCount(p), loop.getPowerUps().getCount(p), p.name());
            collected += loop.getPowerUps().getCount(p);
        }
        assertTrue(collected > 0);
    }

    /** Asteroids caught in a Grapeshot blast give the player their power-ups too. */
    @Test
    public void grapeshotCollectsPowerUps() {
        GameLoop loop = new GameLoop(new Level(1), Difficulty.NORMAL, wordBank, new Planet(50),
                WIDTH, 100_000, new PowerUpRandom(5));
        loop.tick(0.01);
        loop.tick(new Level(1).getSpawnRate());
        Asteroid center = loop.getAsteroids().get(0);
        for (Asteroid a : loop.getAsteroids()) {
            if (a.getY() > center.getY()) {
                center = a;
            }
        }
        List<Asteroid> caught = new ArrayList<>();
        caught.add(center);
        for (Asteroid a : loop.getAsteroids()) {
            if (a != center && a.distanceTo(center.getX(), center.getY()) <= PowerUp.GRAPESHOT_RADIUS) {
                caught.add(a);
            }
        }
        assertTrue(caught.size() >= 2);
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        PowerUpInventory expected = expectedAfter(loop.getPowerUps(), PowerUp.GRAPESHOT, caught);
        assertTrue(loop.handleKey('2'));
        type(loop, center.getWord());
        for (Asteroid a : caught) {
            assertFalse(loop.getAsteroids().contains(a));
        }

        for (PowerUp p : PowerUp.values()) {
            assertEquals(expected.getCount(p), loop.getPowerUps().getCount(p), p.name());
        }
    }

    /** Key 1 with a Slow Time charge slows the asteroids. */
    @Test
    public void slowTimeSlowsAsteroids() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        loop.getPowerUps().collect(PowerUp.SLOW_TIME);
        assertTrue(loop.handleKey('1'));
        double y = a.getY();
        loop.tick(1.0);
        double slowed = a.getY() - y;
        assertEquals(new Level(1).getBaseSpeed() * PowerUp.SLOW_TIME.getSpeedFactor(), slowed, 0.001);
    }

    /** Grapeshot works on a normal level: using it arms it and spends a charge. */
    @Test
    public void grapeshotArmsOnNormalLevel() {
        GameLoop loop = levelOne();
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        assertTrue(loop.activatePowerUp(2));
        assertTrue(loop.isGrapeshotArmed());
        assertEquals(0, loop.getPowerUps().getCount(PowerUp.GRAPESHOT));
    }

    /** A second Grapeshot is refused while one is armed, and its charge is kept. */
    @Test
    public void grapeshotNotSpentTwice() {
        GameLoop loop = levelOne();
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        assertTrue(loop.handleKey('2'));
        assertFalse(loop.handleKey('2'));
        assertEquals(1, loop.getPowerUps().getCount(PowerUp.GRAPESHOT));
    }

    /**
     * The next typed asteroid destroys every asteroid within the Grapeshot
     * radius of it, and leaves the ones further away.
     */
    @Test
    public void grapeshotDestroysAsteroidsNearTypedOne() {
        // Try seeds until the spawned asteroids include a usable centre
        GameLoop loop = null;
        Asteroid center = null;
        for (int seed = 1; seed < 200 && center == null; seed++) {
            loop = new GameLoop(new Level(1), Difficulty.NORMAL, wordBank, new Planet(50),
                    WIDTH, 100_000, new Random(seed));
            loop.tick(0.01);
            // Spawn several asteroids, each one a little below the next
            for (int i = 0; i < 8; i++) {
                loop.tick(new Level(1).getSpawnRate());
            }
            center = grapeshotCenter(loop);
        }
        assertNotNull(center);
        List<Asteroid> near = new ArrayList<>();
        List<Asteroid> far = new ArrayList<>();
        for (Asteroid a : loop.getAsteroids()) {
            if (a == center) {
                continue;
            }
            (a.distanceTo(center.getX(), center.getY()) <= PowerUp.GRAPESHOT_RADIUS ? near : far).add(a);
        }
        assertFalse(near.isEmpty());
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        assertTrue(loop.handleKey('2'));
        type(loop, center.getWord());

        assertFalse(loop.isGrapeshotArmed());
        assertEquals(1, loop.getGrapeshotBlasts());
        assertFalse(loop.getAsteroids().contains(center));
        for (Asteroid a : near) {
            assertFalse(loop.getAsteroids().contains(a));
        }
        for (Asteroid a : far) {
            assertTrue(loop.getAsteroids().contains(a));
        }
        assertEquals(1 + near.size(), loop.getScore().getAsteroidsDestroyed());
    }

    /** Slow Time works on a titan level before the boss fight starts. */
    @Test
    public void slowTimeWorksOnBossLevelBeforeFight() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        loop.getPowerUps().collect(PowerUp.SLOW_TIME);
        assertTrue(loop.handleKey('1'));
        assertTrue(loop.getPowerUps().isSlowTimeActive());
    }

    /** Slow Time keeps running when the boss fight starts and can be used during it. */
    @Test
    public void slowTimeWorksDuringBossFight() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        loop.getPowerUps().collect(PowerUp.SLOW_TIME);
        loop.getPowerUps().collect(PowerUp.SLOW_TIME);
        assertTrue(loop.handleKey('1'));
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        assertTrue(loop.getPowerUps().isSlowTimeActive());
        loop.tick(PowerUp.SLOW_TIME.getDurationSeconds() + 0.1);
        assertFalse(loop.getPowerUps().isSlowTimeActive());
        assertTrue(loop.handleKey('1'));
        assertTrue(loop.getPowerUps().isSlowTimeActive());
        assertEquals(0, loop.getPowerUps().getCount(PowerUp.SLOW_TIME));
    }

    /**
     * In the boss fight Slow Time slows only asteroids falling at the planet;
     * typed asteroids flying at the titan keep full speed.
     */
    @Test
    public void slowTimeSparesAsteroidsFlyingAtBoss() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        loop.getPowerUps().collect(PowerUp.SLOW_TIME);
        assertTrue(loop.handleKey('1'));
        Asteroid thrown = loop.getAsteroids().get(0);
        type(loop, thrown.getWord());
        assertTrue(thrown.isRedirected());
        loop.tick(0.01);
        double slowed = PowerUp.SLOW_TIME.getSpeedFactor();
        assertEquals(1.0, thrown.getSpeedMultiplier(), 0.0001);
        boolean sawFalling = false;
        for (Asteroid a : loop.getAsteroids()) {
            if (!a.isRedirected()) {
                sawFalling = true;
                assertEquals(slowed, a.getSpeedMultiplier(), 0.0001);
            }
        }
        assertTrue(sawFalling);
    }

    /** Slow Time wears off and asteroids return to full speed. */
    @Test
    public void slowTimeWearsOff() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        loop.getPowerUps().collect(PowerUp.SLOW_TIME);
        loop.handleKey('1');
        loop.tick(PowerUp.SLOW_TIME.getDurationSeconds() + 0.1);
        double y = a.getY();
        loop.tick(1.0);
        assertEquals(new Level(1).getBaseSpeed(), a.getY() - y, 0.001);
    }

    /** During the boss fight, Grapeshot sends the asteroids it catches at the boss. */
    @Test
    public void grapeshotRedirectsNearbyAsteroidsInBossFight() {
        WordBank fullBank = new WordBank();
        fullBank.loadBank("/words/words.txt");
        // Try seeds until the boss fight's asteroids include a usable centre
        GameLoop loop = null;
        Asteroid center = null;
        for (int seed = 1; seed < 200 && center == null; seed++) {
            planet = new Planet(50);
            loop = new GameLoop(new Level(5), Difficulty.NORMAL, fullBank, planet,
                    WIDTH, 100_000, new Random(seed));
            for (int i = 0; i < 30; i++) {
                loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
            }
            loop.tick(0.01);
            assertTrue(loop.isBossFightActive());
            for (int i = 0; i < 5; i++) {
                loop.tick(new Level(5).getSpawnRate());
            }
            center = grapeshotCenter(loop);
        }
        List<Asteroid> near = new ArrayList<>();
        for (Asteroid a : loop.getAsteroids()) {
            if (a != center && a.distanceTo(center.getX(), center.getY()) <= PowerUp.GRAPESHOT_RADIUS) {
                near.add(a);
            }
        }
        assertNotNull(center);
        assertFalse(near.isEmpty());
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        assertTrue(loop.handleKey('2'));
        // Lock onto the centre asteroid even if another starts with the same letter
        while (loop.getTarget() != center) {
            loop.handleKey(center.getWord().charAt(0));
            if (loop.getTarget() != null && loop.getTarget() != center) {
                type(loop, loop.getTarget().getWord().substring(loop.getTarget().getTypedCount()));
            }
        }
        type(loop, center.getWord().substring(center.getTypedCount()));
        assertTrue(center.isRedirected());
        for (Asteroid a : near) {
            assertTrue(a.isRedirected() || !loop.getAsteroids().contains(a));
        }
    }

    /** Every planet level has its own titan; the tutorial has none. */
    @Test
    public void everyLevelHasATitanExceptTutorial() {
        assertNull(new GameLoop(new Level(0), Difficulty.NORMAL, wordBank, planet,
                WIDTH, PLANET_Y, new Random(3)).getBoss());
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
            Boss b = new GameLoop(new Level(lv), Difficulty.NORMAL, wordBank, new Planet(5),
                    WIDTH, PLANET_Y, new Random(3)).getBoss();
            assertNotNull(b, "level " + lv);
            assertEquals(Boss.nameFor(lv), b.getName());
            assertEquals(Boss.getStartingHealthFor(lv, Difficulty.NORMAL), b.getMaxHealth());
        }
    }

    /** During the titan fight the screen always holds ammunition, even on Easy. */
    @Test
    public void bossFightKeepsAsteroidsOnScreen() {
        GameLoop loop = farPlanet(1);
        for (int i = 0; i < new Level(1).getRequiredAsteroids(); i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        for (int i = 0; i < 20; i++) {
            for (Asteroid a : loop.getAsteroids()) {
                if (!a.isRedirected()) {
                    type(loop, a.getWord());
                    break;
                }
            }
            loop.tick(0.01);
            assertTrue(loop.getFallingCount() >= GameLoop.BOSS_FIGHT_MIN_ON_SCREEN);
        }
    }

    /** The tutorial always spawns the tutorial word. */
    @Test
    public void tutorialUsesTutorialWord() {
        GameLoop loop = new GameLoop(new Level(0), Difficulty.NORMAL, wordBank, planet,
                WIDTH, PLANET_Y, new Random(3));
        loop.tick(0.01);
        assertEquals(Level.TUTORIAL_WORD, loop.getAsteroids().get(0).getWord());
    }

    /** The tutorial cannot be lost: the planet takes no damage (FR 51). */
    @Test
    public void tutorialPlanetTakesNoDamage() {
        GameLoop loop = new GameLoop(new Level(0), Difficulty.NORMAL, wordBank, planet,
                WIDTH, PLANET_Y, new Random(3));
        for (int i = 0; i < 500; i++) {
            loop.tick(0.1);
        }
        assertEquals(3, planet.getCurrentShield());
        assertEquals(GameState.PLAYING, loop.getState());
    }

    /** Key 0 pauses and resumes (FR 23). */
    @Test
    public void zeroKeyTogglesPause() {
        GameLoop loop = levelOne();
        assertTrue(loop.handleKey('0'));
        assertEquals(GameState.PAUSED, loop.getState());
        assertTrue(loop.handleKey('0'));
        assertEquals(GameState.PLAYING, loop.getState());
    }

    /** Destroying asteroids speeds the level up, up to a cap (FR 4). */
    @Test
    public void levelSpeedsUpAsAsteroidsAreDestroyed() {
        GameLoop loop = levelOne();
        assertEquals(1.0, loop.getRampMultiplier(), 0.0001);
        double startSpeed = loop.getCurrentAsteroidSpeed();
        double startInterval = loop.getCurrentSpawnInterval();
        loop.tick(0.01);
        type(loop, loop.getAsteroids().get(0).getWord());
        assertTrue(loop.getCurrentAsteroidSpeed() > startSpeed);
        assertTrue(loop.getCurrentSpawnInterval() < startInterval);
        for (int i = 0; i < 100; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        assertEquals(1.0 + GameLoop.MAX_RAMP, loop.getRampMultiplier(), 0.0001);
    }

    /**
     * Builds a loop for the last level (Titan King) with the full word list and a big shield.
     *
     * @param difficulty the difficulty to play on
     * @return the loop
     */
    private GameLoop bossLevel(Difficulty difficulty) {
        WordBank fullBank = new WordBank();
        fullBank.loadBank("/words/words.txt");
        planet = new Planet(50);
        return new GameLoop(new Level(5), difficulty, fullBank, planet,
                WIDTH, PLANET_Y, new Random(7));
    }

    /** Boss health depends on difficulty (FR 122). */
    @Test
    public void bossHealthByDifficulty() {
        for (Difficulty d : Difficulty.values()) {
            assertEquals(Boss.getStartingHealthFor(Level.MAX_LEVEL, d), bossLevel(d).getBoss().getMaxHealth());
        }
        assertTrue(bossLevel(Difficulty.HARDCORE).getBoss().getMaxHealth()
                > bossLevel(Difficulty.NORMAL).getBoss().getMaxHealth());
    }

    /** Reaching the threshold on a boss level starts the fight instead of clearing it (FR 8). */
    @Test
    public void thresholdStartsBossFight() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        assertEquals(GameState.PLAYING, loop.getState());
    }

    /** During the boss fight a typed asteroid flies to the boss and hurts it (FR 14). */
    @Test
    public void typedAsteroidDamagesBoss() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        type(loop, a.getWord());
        assertTrue(a.isRedirected());
        assertTrue(loop.getAsteroids().contains(a));
        for (int i = 0; i < 100 && loop.getAsteroids().contains(a); i++) {
            loop.tick(0.05);
        }
        assertEquals(loop.getBoss().getMaxHealth() - a.getWord().length(), loop.getBoss().getCurrentHealth());
    }

    /** The boss hits the planet once per attack interval (FR 123). */
    @Test
    public void bossAttacksPlanet() {
        WordBank fullBank = new WordBank();
        fullBank.loadBank("/words/words.txt");
        planet = new Planet(50);
        // The planet is far away so no asteroid reaches it during the test
        GameLoop loop = new GameLoop(new Level(5), Difficulty.NORMAL, fullBank, planet,
                WIDTH, 1_000_000, new Random(7));
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        int ticks = (int) Math.round((Boss.DEFAULT_ATTACK_INTERVAL_SECONDS - 0.2) / 0.1);
        for (int i = 0; i < ticks; i++) {
            loop.tick(0.1);
        }
        assertEquals(50, planet.getCurrentShield());
        loop.tick(0.3);
        assertEquals(50 - loop.getBoss().getAttackDamage(), planet.getCurrentShield());
    }

    /** Beating the boss clears the level (FR 124). */
    @Test
    public void beatingBossClearsLevel() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        for (int i = 0; i < 5000 && loop.getState() == GameState.PLAYING; i++) {
            loop.tick(0.05);
            for (Asteroid a : loop.getAsteroids()) {
                if (!a.isRedirected()) {
                    type(loop, a.getWord());
                    break;
                }
            }
        }
        assertEquals(GameState.LEVEL_CLEARED, loop.getState());
        assertTrue(loop.isBossDefeated());
    }

    /** Restart clears the screen and score and refills the shield. */
    @Test
    public void restartResetsEverything() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        type(loop, loop.getAsteroids().get(0).getWord());
        planet.takeDamage(2);
        loop.restart();
        assertTrue(loop.getAsteroids().isEmpty());
        assertEquals(0, loop.getScore().getCurrentScore());
        assertEquals(3, planet.getCurrentShield());
        assertEquals(GameState.PLAYING, loop.getState());
    }

    /** Spawned asteroids stay inside the screen margins. */
    @Test
    public void spawnsInsideScreen() {
        GameLoop loop = levelOne();
        for (int i = 0; i < 10; i++) {
            loop.tick(1.2);
        }
        for (Asteroid a : loop.getAsteroids()) {
            assertTrue(a.getX() >= GameLoop.SPAWN_MARGIN);
            assertTrue(a.getX() <= WIDTH - GameLoop.SPAWN_MARGIN);
        }
    }

    /**
     * Builds a level loop whose planet is far away, so nothing ever crashes.
     *
     * @param levelNumber the level to play
     * @return the loop
     */
    private GameLoop farPlanet(int levelNumber) {
        return new GameLoop(new Level(levelNumber), Difficulty.NORMAL, wordBank, new Planet(5),
                WIDTH, 1_000_000, new Random(5));
    }

    /** No more asteroids fall at once than the level's cap. */
    @Test
    public void spawningStopsAtOnScreenCap() {
        GameLoop loop = farPlanet(1);
        int cap = new Level(1).getMaxOnScreen();
        for (int i = 0; i < 200; i++) {
            loop.tick(0.5);
            assertTrue(loop.getFallingCount() <= cap);
        }
        assertEquals(cap, loop.getFallingCount());
    }

    /** When room opens up on screen, spawning carries on. */
    @Test
    public void spawningResumesWhenThereIsRoom() {
        GameLoop loop = farPlanet(1);
        for (int i = 0; i < 200; i++) {
            loop.tick(0.5);
        }
        loop.getPowerUps().collect(PowerUp.MEGA_BLAST);
        assertTrue(loop.handleKey('3'));
        assertEquals(0, loop.getFallingCount());
        // A spawn that was waiting for room comes in on the next frame
        loop.tick(0.01);
        assertEquals(1, loop.getFallingCount());
    }

    /** A nearly full screen gives a free Mega Blast to a player who has none. */
    @Test
    public void pityMegaBlastWhenScreenNearlyFull() {
        GameLoop loop = farPlanet(1);
        for (int i = 0; i < 200 && loop.getPityAwards() == 0; i++) {
            loop.tick(0.5);
        }
        assertEquals(1, loop.getPityAwards());
        assertEquals(1, loop.getPowerUps().getCount(PowerUp.MEGA_BLAST));
        assertTrue(loop.getFallingCount() >= loop.getPityThreshold());
    }

    /** The free Mega Blast has a cooldown, so it cannot chain. */
    @Test
    public void pityMegaBlastHasCooldown() {
        GameLoop loop = farPlanet(1);
        double t = 0;
        while (loop.getPityAwards() == 0) {
            loop.tick(0.5);
            t += 0.5;
        }
        double firstAward = t;
        assertTrue(loop.handleKey('3'));
        // Refill the screen well inside the cooldown: no second award yet
        while (t - firstAward < GameLoop.PITY_COOLDOWN_SECONDS - 1) {
            loop.tick(0.5);
            t += 0.5;
            if (loop.getFallingCount() >= loop.getPityThreshold()) {
                assertEquals(1, loop.getPityAwards());
            }
        }
        // After the cooldown, a full screen earns another one
        for (int i = 0; i < 200 && loop.getPityAwards() == 1; i++) {
            loop.tick(0.5);
        }
        assertEquals(2, loop.getPityAwards());
    }

    /** No free Mega Blast while the player still holds one. */
    @Test
    public void noPityMegaBlastWhenPlayerHasOne() {
        GameLoop loop = farPlanet(1);
        loop.getPowerUps().collect(PowerUp.MEGA_BLAST);
        for (int i = 0; i < 200; i++) {
            loop.tick(0.5);
        }
        assertEquals(0, loop.getPityAwards());
        assertEquals(1, loop.getPowerUps().getCount(PowerUp.MEGA_BLAST));
    }

    /** The tutorial cannot be lost, so it never needs a free Mega Blast. */
    @Test
    public void noPityMegaBlastInTutorial() {
        GameLoop loop = farPlanet(0);
        for (int i = 0; i < 200; i++) {
            loop.tick(0.5);
        }
        assertEquals(0, loop.getPityAwards());
    }

    /** Asteroids are the player's ammunition in the boss fight, so they come faster. */
    @Test
    public void bossFightSpawnsFaster() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        double before = loop.getCurrentSpawnInterval();
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        double ramped = new Level(5).getSpawnRate() / loop.getRampMultiplier();
        assertEquals(ramped * GameLoop.BOSS_FIGHT_SPAWN_FACTOR, loop.getCurrentSpawnInterval(), 0.0001);
        assertTrue(loop.getCurrentSpawnInterval() < before);
    }

    /** Hardcore fills the screen up to its minimum at once; Easy spawns one at a time. */
    @Test
    public void hardcoreKeepsMinimumOnScreen() {
        GameLoop easy = new GameLoop(new Level(1), Difficulty.NORMAL, wordBank, new Planet(5),
                800, 500, new Random(1));
        GameLoop hard = new GameLoop(new Level(1), Difficulty.HARDCORE, wordBank, new Planet(5),
                800, 500, new Random(1));
        easy.tick(0.01);
        hard.tick(0.01);
        assertEquals(1, easy.getFallingCount());
        assertEquals(new Level(1).getMinOnScreen(Difficulty.HARDCORE), hard.getFallingCount());
    }

    /** The free Mega Blast never triggers just because the minimum is on screen. */
    @Test
    public void pityThresholdIsAboveMinimum() {
        GameLoop normal = new GameLoop(new Level(1), Difficulty.MEDIUM, wordBank, new Planet(5),
                800, 500, new Random(1));
        assertTrue(normal.getPityThreshold() > new Level(1).getMinOnScreen(Difficulty.MEDIUM));
        normal.tick(0.01);
        assertEquals(0, normal.getPityAwards());
    }

    /** The loop uses the difficulty's on-screen cap. */
    @Test
    public void hardcoreAllowsOneMoreOnScreen() {
        GameLoop hard = new GameLoop(new Level(2), Difficulty.HARDCORE, wordBank, new Planet(5),
                800, 500, new Random(1));
        assertEquals(new Level(2).getMaxOnScreen() + 1, hard.getMaxOnScreen());
        for (int i = 0; i < 200; i++) {
            hard.tick(0.05);
        }
        assertTrue(hard.getFallingCount() <= hard.getMaxOnScreen());
    }

    /** In the boss fight new asteroids fall faster, on every difficulty. */
    @Test
    public void bossFightAsteroidsFallFaster() {
        for (Difficulty d : Difficulty.values()) {
            GameLoop loop = bossLevel(d);
            for (int i = 0; i < 30; i++) {
                loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
            }
            double normalSpeed = loop.getAsteroidSpeed() * loop.getRampMultiplier();
            assertEquals(normalSpeed, loop.getCurrentAsteroidSpeed(), 0.0001, d.name());
            loop.tick(0.01);
            assertTrue(loop.isBossFightActive());
            assertEquals(normalSpeed * GameLoop.BOSS_FIGHT_SPEED_FACTOR, loop.getCurrentAsteroidSpeed(), 0.0001, d.name());
        }
    }

    /** A Random that never rolls a power-up, so only the guarantee can give one. */
    private static final class NoLuckRandom extends Random {
        /**
         * Creates the random source.
         *
         * @param seed the seed for every other random number
         */
        NoLuckRandom(long seed) {
            super(seed);
        }

        @Override
        public double nextDouble() {
            return 0.999;
        }
    }

    /** Even with no lucky rolls, a power-up appears by the middle of the level. */
    @Test
    public void everyLevelGetsAtLeastOnePowerUp() {
        for (int lvl = 1; lvl <= 3; lvl++) {
            GameLoop loop = new GameLoop(new Level(lvl), Difficulty.NORMAL, wordBank, new Planet(50),
                    WIDTH, 100_000, new NoLuckRandom(lvl));
            java.util.Set<Asteroid> seen = new java.util.HashSet<>();
            boolean sawPowerUp = false;
            for (int step = 0; step < 5000 && loop.getState() == GameState.PLAYING && !sawPowerUp; step++) {
                loop.tick(0.1);
                for (Asteroid a : loop.getAsteroids()) {
                    seen.add(a);
                    sawPowerUp |= a.isPowerUp();
                }
                Asteroid target = loop.getTarget();
                if (target == null && !loop.getAsteroids().isEmpty()) {
                    loop.handleKey(loop.getAsteroids().get(0).getWord().charAt(0));
                } else if (target != null) {
                    loop.handleKey(target.getWord().charAt(target.getTypedCount()));
                }
            }
            assertTrue(sawPowerUp, "Level " + lvl + " should get a power-up");
            int due = (int) Math.ceil(new Level(lvl).getRequiredAsteroids() * GameLoop.GUARANTEED_POWER_UP_POINT);
            assertTrue(seen.size() <= due, "Level " + lvl + " power-up came too late");
        }
    }

    /** The tutorial gets no forced power-up. */
    @Test
    public void tutorialHasNoForcedPowerUp() {
        GameLoop loop = new GameLoop(new Level(0), Difficulty.NORMAL, wordBank, new Planet(50),
                WIDTH, 100_000, new NoLuckRandom(1));
        for (int step = 0; step < 2000 && loop.getState() == GameState.PLAYING; step++) {
            loop.tick(0.1);
            for (Asteroid a : loop.getAsteroids()) {
                assertFalse(a.isPowerUp());
            }
            Asteroid target = loop.getTarget();
            if (target == null && !loop.getAsteroids().isEmpty()) {
                loop.handleKey(loop.getAsteroids().get(0).getWord().charAt(0));
            } else if (target != null) {
                loop.handleKey(target.getWord().charAt(target.getTypedCount()));
            }
        }
    }

    /** Hardcore never gives a free Mega Blast, even with a full screen. */
    @Test
    public void noPityMegaBlastOnHardcore() {
        GameLoop loop = new GameLoop(new Level(1), Difficulty.HARDCORE, wordBank, new Planet(5),
                WIDTH, 1_000_000, new Random(5));
        boolean screenFilled = false;
        for (int i = 0; i < 200; i++) {
            loop.tick(0.5);
            screenFilled |= loop.getFallingCount() >= loop.getPityThreshold();
        }
        assertTrue(screenFilled);
        assertEquals(0, loop.getPityAwards());
    }

    /** Grapeshot records where it went off, so the UI can draw the blast. */
    @Test
    public void grapeshotRecordsBlastPosition() {
        GameLoop loop = levelOne();
        loop.tick(0.01);
        Asteroid a = loop.getAsteroids().get(0);
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        assertTrue(loop.handleKey('2'));
        double x = a.getX();
        double y = a.getY();
        type(loop, a.getWord());
        assertEquals(1, loop.getGrapeshotBlasts());
        assertEquals(x, loop.getLastBlastX(), 0.0001);
        assertEquals(y, loop.getLastBlastY(), 0.0001);
    }

    /** NONE and null can never be used; every power-up works in the boss fight. */
    @Test
    public void canUsePowerUpRules() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        assertFalse(loop.canUsePowerUp(null));
        assertFalse(loop.canUsePowerUp(PowerUp.NONE));
        assertTrue(loop.canUsePowerUp(PowerUp.SLOW_TIME));
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        assertTrue(loop.canUsePowerUp(PowerUp.SLOW_TIME));
        assertTrue(loop.canUsePowerUp(PowerUp.GRAPESHOT));
        assertTrue(loop.canUsePowerUp(PowerUp.MEGA_BLAST));
    }

    /** Mega Blast clears falling asteroids but leaves the ones already flying at the boss. */
    @Test
    public void megaBlastSparesAsteroidsFlyingAtBoss() {
        WordBank fullBank = new WordBank();
        fullBank.loadBank("/words/words.txt");
        GameLoop loop = new GameLoop(new Level(5), Difficulty.NORMAL, fullBank, new Planet(50),
                WIDTH, 1_000_000, new Random(7));
        for (int i = 0; i < 30; i++) {
            loop.getScore().addDestroyedAsteroid(AsteroidSize.SMALL);
        }
        loop.tick(0.01);
        assertTrue(loop.isBossFightActive());
        for (int i = 0; i < 3; i++) {
            loop.tick(loop.getCurrentSpawnInterval());
        }
        assertTrue(loop.getFallingCount() >= 2);
        // Lock onto any asteroid and finish its word, so it flies at the boss
        Asteroid first = loop.getAsteroids().get(0);
        loop.handleKey(first.getWord().charAt(0));
        Asteroid flying = loop.getTarget();
        type(loop, flying.getWord().substring(flying.getTypedCount()));
        assertTrue(flying.isRedirected());
        loop.getPowerUps().collect(PowerUp.MEGA_BLAST);
        assertTrue(loop.handleKey('3'));
        assertEquals(0, loop.getFallingCount());
        assertTrue(loop.getAsteroids().contains(flying));
    }
}
