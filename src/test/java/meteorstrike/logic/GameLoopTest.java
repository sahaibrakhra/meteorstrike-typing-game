package meteorstrike.logic;
 
import static org.junit.jupiter.api.Assertions.*;
 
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
 
    private static final double WIDTH = 800;
    private static final double PLANET_Y = 500;
 
    private WordBank wordBank;
    private Planet planet;
 
    @BeforeEach
    public void setUp() {
        wordBank = new WordBank();
        wordBank.loadBank("/words/test_words.txt");
        planet = new Planet(3);
    }
 
    /** Builds a loop for level 1 on NORMAL with a fixed seed. */
    private GameLoop levelOne() {
        return new GameLoop(new Level(1), Difficulty.NORMAL, wordBank, planet,
                WIDTH, PLANET_Y, new Random(42));
    }
 
    /** Types every letter of a word into the loop. */
    private void type(GameLoop loop, String word) {
        for (char c : word.toCharArray()) {
            loop.handleKey(c);
        }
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
        assertEquals(40 * 1.5, loop.getAsteroidSpeed(), 0.001);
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
        assertEquals(a.getSize().getPoints(), loop.getScore().getCurrentScore());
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
 
    /** The level is won once enough asteroids are destroyed. */
    @Test
    public void levelClearedAfterRequiredAsteroids() {
        GameLoop loop = levelOne();
        int required = new Level(1).getRequiredAsteroids();
        for (int i = 0; i < 1000 && loop.getState() == GameState.PLAYING; i++) {
            loop.tick(0.1);
            if (!loop.getAsteroids().isEmpty()) {
                type(loop, loop.getAsteroids().get(0).getWord());
            }
        }
        assertEquals(GameState.LEVEL_CLEARED, loop.getState());
        assertEquals(required, loop.getScore().getAsteroidsDestroyed());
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
        assertEquals(40 * PowerUp.SLOW_TIME.getSpeedFactor(), slowed, 0.001);
    }
 
    /** Grapeshot is refused on a normal level and its charge is kept. */
    @Test
    public void grapeshotRefusedOnNormalLevel() {
        GameLoop loop = levelOne();
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        assertFalse(loop.activatePowerUp(2));
        assertEquals(1, loop.getPowerUps().getCount(PowerUp.GRAPESHOT));
    }
 
    /** Slow Time is refused on the boss level (FR 14). */
    @Test
    public void slowTimeRefusedOnBossLevel() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        loop.getPowerUps().collect(PowerUp.SLOW_TIME);
        assertFalse(loop.handleKey('1'));
        assertEquals(1, loop.getPowerUps().getCount(PowerUp.SLOW_TIME));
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
        assertEquals(40, a.getY() - y, 0.001);
    }
 
    /** Grapeshot on the boss level sends asteroids near the planet to the boss. */
    @Test
    public void grapeshotRedirectsNearbyAsteroids() {
        GameLoop loop = bossLevel(Difficulty.NORMAL);
        loop.tick(0.01);
        // Let the first asteroid fall close to the planet
        for (int i = 0; i < 50; i++) {
            loop.tick(0.1);
        }
        loop.getPowerUps().collect(PowerUp.GRAPESHOT);
        assertTrue(loop.handleKey('2'));
        boolean anyRedirected = false;
        for (Asteroid a : loop.getAsteroids()) {
            anyRedirected |= a.isRedirected();
        }
        assertTrue(anyRedirected);
    }
 
    /** Only the boss level has a boss. */
    @Test
    public void normalLevelHasNoBoss() {
        assertNull(levelOne().getBoss());
        assertNotNull(bossLevel(Difficulty.NORMAL).getBoss());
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
 
    /** Builds a loop for the boss level with the full word list and a big shield. */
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
        assertEquals(50, bossLevel(Difficulty.NORMAL).getBoss().getMaxHealth());
        assertEquals(75, bossLevel(Difficulty.MEDIUM).getBoss().getMaxHealth());
        assertEquals(100, bossLevel(Difficulty.HARDCORE).getBoss().getMaxHealth());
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
        assertEquals(50 - a.getWord().length(), loop.getBoss().getCurrentHealth());
    }
 
    /** The boss hits the planet every 8 seconds (FR 123). */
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
        for (int i = 0; i < 78; i++) {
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
}