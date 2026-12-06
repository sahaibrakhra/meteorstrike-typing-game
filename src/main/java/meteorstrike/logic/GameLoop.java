package meteorstrike.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Runs one level of the game. Each frame the UI calls {@link #tick(double)},
 * which spawns new asteroids, moves every asteroid onscreen, processes damage delt to planet, 
 * and checks whether the level is won or lost. Every key the
 * player presses goes to {@link #handleKey(char)}: letters type the word on
 * the targeted asteroid, keys 1 to 3 use a power-up, and 0 pauses.
 *
 * <p>Power-ups can be obtained by destroying special asteroids that emit a coloured 
 * glow. Attained power charges  are held in a {@link PowerUpInventory}. 
 * Keys: 1 = Slow Time, 2 = Grapeshot, 3 = Mega Blast. Slow Time merely slows 
 * the rate of fall of all on screen asteroids.
 * Grapeshot arms an area blast: the next asteroid typed also destroys every
 * asteroid within {@link PowerUp#GRAPESHOT_RADIUS} of it. Megablast is a screen wipe.</p>
 *
 * <p>The level is won when enough asteroids are destroyed and lost when the
 * planet's shield reaches zero (FR 8, 13). Asteroids fall faster on higher levels 
 * and also fall faster as you destroy asteroids within a level. 
 * Asteroids density increases with difficulty.</p>
 *
 * <p>Every level ends with a {@link Boss}. During the boss phase,
 * typed asteroids are redirected to the boss and deal damage. The
 * boss attacks the planet off cooldown, and the level is won 
 * when the boss is defeated.</p>
 *
 * <p>This class is the GameEngine from the class diagram: it has no JavaFX
 * dependencies, so the UI's AnimationTimer only needs to pass in the time
 * since the last frame.</p>
 *
 * @author Ettore Woods
 */
public class GameLoop {

    /** Asteroids spawn at least this far from the left and right edges (px). This ensures no word cutoff by screen edge*/
    public static final double SPAWN_MARGIN = 40.0;

    /** How much faster each destroyed asteroid makes the level. */
    public static final double RAMP_PER_ASTEROID = 0.02;

    /** The most the level can speed up. */
    public static final double MAX_RAMP = 0.2;

    /**
     * A free Mega Blast is given when the falling asteroids on screen come
     * within this many of the level's cap and the player has none.
     */
    public static final int PITY_MARGIN = 1;

    /** A free Mega Blast never triggers with fewer falling asteroids than this. */
    public static final int PITY_MIN_ASTEROIDS = 2;

     /** Seconds after a free Mega Blast before another can be given. This prevents the game from giving 
      * too many which trivializes gameplay.
     */
    public static final double PITY_COOLDOWN_SECONDS = 20.0;

    /**
     * During the boss fight asteroids are the player's ammunition, so they
     * spawn this much more often (0.5 means twice as often).
     */
    public static final double BOSS_FIGHT_SPAWN_FACTOR = 0.6;

    /** During the boss fight, new asteroids fall this much faster on every difficulty. */
    public static final double BOSS_FIGHT_SPEED_FACTOR = 1.15;

    /**
     * If no power-up has appeared by the time half of a level's threshold asteroid's are destroyed,
     * then one is guaranteed to spawn on the next. This is to ensure at least one power up
     * spawns per level.
     */
    public static final double GUARANTEED_POWER_UP_POINT = 0.5;

    /**
     * Fewest falling asteroids kept on screen during the boss fight, so a
     * fast typist always has ammunition and the titan's WPM target is reachable.
     * Capped by the level's on-screen limit.
     */
    public static final int BOSS_FIGHT_MIN_ON_SCREEN = 3;

    /** Where the boss sits, in pixels, from the top of the screen. */
    public static final double BOSS_Y = 120.0;

    /** The level being played. */
    private final Level level;

    /** The planet the player defends. */
    private final Planet planet;

    /** The word source for new asteroids. */
    private final WordBank wordBank;

    /** Random numbers for spawn position of asteroids and power-up chance. Suggested by Claude*/
    private final Random random;

    /** The score, typing speed and errors for this attempt. */
    private final Score score;

    /** The width of the play area in pixels. Mentioned by Claude */
    private final double screenWidth;

    /** The y position where the planet's surface begins. */
    private final double planetY;

    /** The fall speed of new asteroids after the difficulty multiplier. */
    private final double asteroidSpeed;

    /** The most falling asteroids allowed on screen at once on the chosen difficulty. */
    private final int maxOnScreen;

    /** The fewest falling asteroids kept on screen on the chosen difficulty. */
    private final int minOnScreen;

    /** The chance that a new asteroid carries a power-up on the chosen difficulty. Suggested by Claude. */
    private final double powerUpChance;

    /** Whether a free Mega Blast can be given on the chosen difficulty. Disabled only on Hardcore, can be altered in the future. Recommended by Claude as we were uncertain which difficulties we wanted it for.*/
    private final boolean pityEnabled;

    /** The asteroids currently on screen. */
    private final List<Asteroid> asteroids = new ArrayList<>();

    /** The power-ups the player holds and Slow Time. */
    private final PowerUpInventory powerUps = new PowerUpInventory();

    /** The boss. */
    private final Boss boss;

    /** The asteroid the player is typing, or null if none is locked. Suggested by Claude*/
    private Asteroid target;

    /** The current phase of the level. Suggested by Claude. */
    private GameState state;

    /** Seconds since the last asteroid spawned. */
    private double spawnTimer;

    /** How many power-ups the player used this attempt. */
    private int powerUpsUsed;

    /** How many asteroids have spawned this attempt. */
    private int asteroidsSpawned;

    /** True once an asteroid carrying a power-up has spawned this attempt. */
    private boolean powerUpSpawned;

    /** True once the boss fight has started on a boss level. */
    private boolean bossFightActive;

    /** Seconds until another free Mega Blast can be given. */
    private double pityCooldown;

    /** How many free Mega Blasts were given this attempt, so the UI can announce a new one. */
    private int pityAwards;

    /** True after Grapeshot is used, until the next asteroid is typed. */
    private boolean grapeshotArmed;

    /** How many Grapeshot blasts have gone off, so the UI can spot a new one. */
    private int grapeshotBlasts;

    /** Where the last Grapeshot blast went off (x-value). Suggested by Claude. */
    private double lastBlastX;

    /** Where the last Grapeshot blast went off (y-value). Suggested by Claude. */
    private double lastBlastY;

    /**
     * Creates a game loop for one level, ready to play.
     *
     * @param level       the level to play
     * @param difficulty  the player's difficulty, which scales asteroid speed and boss health
     * @param wordBank    a loaded word bank
     * @param planet      the planet to defend
     * @param screenWidth the width of the play area in pixels
     * @param planetY     the y position where the planet's surface begins
     * @throws IllegalArgumentException if any object is null or a size is not positive
     */
    public GameLoop(Level level, Difficulty difficulty, WordBank wordBank, Planet planet,
                    double screenWidth, double planetY) {
        this(level, difficulty, wordBank, planet, screenWidth, planetY, new Random());
    }

    /**
     * Creates a game loop with a chosen random source, so tests can repeat a game. Assisted in implementation by Claude.
     *
     * @param level       the level to play
     * @param difficulty  the player's difficulty, which scales asteroid speed and boss health
     * @param wordBank    a loaded word bank
     * @param planet      the planet to defend
     * @param screenWidth the width of the play area in pixels
     * @param planetY     the y position where the planet's surface begins
     * @param random      the random source for spawning
     * @throws IllegalArgumentException if any object is null or a size is not positive
     */
    public GameLoop(Level level, Difficulty difficulty, WordBank wordBank, Planet planet,
                    double screenWidth, double planetY, Random random) {
        if (level == null || difficulty == null || wordBank == null || planet == null
                || random == null) {
            throw new IllegalArgumentException("level, difficulty, wordBank, planet and random must not be null");
        }
        if (screenWidth <= 0 || planetY <= 0) {
            throw new IllegalArgumentException("screenWidth and planetY must be positive");
        }
        this.level = level;
        this.wordBank = wordBank;
        this.planet = planet;
        this.screenWidth = screenWidth;
        this.planetY = planetY;
        this.random = random;
        this.score = new Score(difficulty.getPointMultiplier());
        this.asteroidSpeed = level.getBaseSpeed() * level.getDifficultyMultiplier(difficulty);
        this.maxOnScreen = level.getMaxOnScreen(difficulty);
        this.minOnScreen = level.getMinOnScreen(difficulty);
        this.powerUpChance = level.getPowerUpChance(difficulty);
        this.pityEnabled = level.givesPityMegaBlast(difficulty);
        this.boss = level.isBossLevel() ? new Boss(level.getLevelNumber(), difficulty, screenWidth / 2, BOSS_Y) : null;
        restart();
    }

    /**
     * Starts the level again from the beginning: clears the screen, the
     * score and power-ups, refills the planet's shield and heals the boss.
     */
    public void restart() {
        asteroids.clear();
        powerUps.reset();
        target = null;
        score.reset();
        planet.reset();
        powerUpsUsed = 0;
        bossFightActive = false;
        asteroidsSpawned = 0;
        powerUpSpawned = false;
        grapeshotArmed = false;
        grapeshotBlasts = 0;
        pityCooldown = 0;
        pityAwards = 0;
        if (boss != null) {
            boss.reset();
        }
        // Start full so the first asteroid appears on the first frame
        spawnTimer = level.getSpawnRate();
        state = GameState.PLAYING;
    }

    /**
     * Runs one frame. Does nothing unless the level is being played. This method was generated by Claude.
     *
     * @param deltaSeconds the time since the last frame, in seconds
     * @throws IllegalArgumentException if deltaSeconds is negative
     */
    public void tick(double deltaSeconds) {
        if (deltaSeconds < 0) {
            throw new IllegalArgumentException("deltaSeconds must not be negative");
        }
        if (state != GameState.PLAYING) {
            return;
        }
        score.update(deltaSeconds);
        powerUps.update(deltaSeconds);
        updateSpawning(deltaSeconds);
        updatePityMegaBlast(deltaSeconds);
        applySpeedMultiplier();
        moveAsteroids(deltaSeconds);
        updateBoss(deltaSeconds);
        checkWinOrLose();
    }

    /**
     * Handles one key press. Letters type the targeted word, keys 1 to 3
     * use a power-up, and 0 pauses or resumes (FR 23). Other keys are
     * ignored. Only 0 works while paused. Assisted by Claude in implementation.
     *
     * @param key the character the player typed
     * @return true if the key did something (a correct letter, a used
     *         power-up, or a pause or resume), false if it was wrong or ignored
     */
    public boolean handleKey(char key) {
        if (key == '0') {
            return togglePause();
        }
        if (state != GameState.PLAYING) {
            return false;
        }
        if (key >= '1' && key <= '3') {
            return activatePowerUp(Character.getNumericValue(key));
        }
        if (!Character.isLetter(key)) {
            return false;
        }
        boolean correct = typeLetter(Character.toLowerCase(key));
        checkWinOrLose();
        return correct;
    }

    /**
     * Uses the power-up bound to a number key (1 Slow Time, 2 Grapeshot,
     * 3 Mega Blast). A power-up is not spent if it cannot be used right now,
     * if Slow Time is already running, or if Grapeshot is already armed. Assited by Claude.
     *
     * @param key the number key pressed, 1 to 3
     * @return true if a power-up was used
     */
    public boolean activatePowerUp(int key) {
        PowerUp powerUp = PowerUpInventory.forKey(key);
        if (state != GameState.PLAYING || !canUsePowerUp(powerUp)) {
            return false;
        }
        if (powerUp == PowerUp.SLOW_TIME && powerUps.isSlowTimeActive()) {
            return false;
        }
        if (powerUp == PowerUp.GRAPESHOT && grapeshotArmed) {
            return false;
        }
        if (!powerUps.use(powerUp)) {
            return false;
        }
        switch (powerUp) {
            case SLOW_TIME:
                applySpeedMultiplier();
                break;
            case GRAPESHOT:
                grapeshotArmed = true;
                break;
            case MEGA_BLAST:
                for (Asteroid asteroid : new ArrayList<>(asteroids)) {
                    if (!asteroid.isRedirected()) {
                        destroy(asteroid);
                    }
                }
                break;
        }
        powerUpsUsed++;
        checkWinOrLose();
        return true;
    }

    /**
     * Pauses the level. Asteroids stop and play time is not counted.
     */
    public void pause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
        }
    }

    /**
     * Resumes a paused level.
     */
    public void resume() {
        if (state == GameState.PAUSED) {
            state = GameState.PLAYING;
        }
    }

    /**
     * Pauses a running level or resumes a paused one.
     *
     * @return true if the state changed
     */
    public boolean togglePause() {
        if (state == GameState.PLAYING) {
            pause();
            return true;
        }
        if (state == GameState.PAUSED) {
            resume();
            return true;
        }
        return false;
    }

    /**
     * Spawns a new asteroid each time the spawn interval passes. On a normal
     * level, no more are spawned once the ones on screen are enough to clear it.
     * Generated by Claude.
     *
     * @param deltaSeconds the time since the last frame, in seconds
     */
    private void updateSpawning(double deltaSeconds) {
        double interval = getCurrentSpawnInterval();
        spawnTimer += deltaSeconds;
        while (spawnTimer >= interval && needsMoreAsteroids()) {
            spawnAsteroid();
            spawnTimer -= interval;
        }
        // Keep the screen busy on harder difficulties, and always stocked in the boss fight
        int floor = bossFightActive ? Math.max(minOnScreen, Math.min(maxOnScreen, BOSS_FIGHT_MIN_ON_SCREEN)) : minOnScreen;
        while (getFallingCount() < floor && needsMoreAsteroids()) {
            spawnAsteroid();
            spawnTimer = 0;
        }
        // Do not save up spawns while the screen is full
        spawnTimer = Math.min(spawnTimer, interval);
    }

    /**
     * Checks whether more asteroids are needed. On a boss level they keep
     * coming until the boss is beaten.
     *
     * @return true if destroyed plus on-screen asteroids are fewer than
     *         required, or this is a boss level
     */
    private boolean needsMoreAsteroids() {
        if (getFallingCount() >= maxOnScreen) {
            return false;
        }
        if (level.isBossLevel()) {
            return true;
        }
        return score.getAsteroidsDestroyed() + asteroids.size() < level.getRequiredAsteroids();
    }

    /**
     * Counts the asteroids still falling toward the planet (not the ones
     * flying at the boss), which is what the on-screen cap limits.
     *
     * @return the number of falling asteroids
     */
    public int getFallingCount() {
        int count = 0;
        for (Asteroid asteroid : asteroids) {
            if (!asteroid.isRedirected()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns the most falling asteroids allowed on screen at once, after difficulty.
     *
     * @return the on-screen cap
     */
    public int getMaxOnScreen() {
        return maxOnScreen;
    }

    /**
     * Returns how many falling asteroids trigger a free Mega Blast. Generated by Claude.
     *
     * @return the threshold, at least PITY_MIN_ASTEROIDS and above the on-screen minimum
     */
    public int getPityThreshold() {
        return Math.max(Math.max(PITY_MIN_ASTEROIDS, minOnScreen + 1), maxOnScreen - PITY_MARGIN);
    }

    /**
     * Gives a free Mega Blast when the screen is nearly full, the player has
     * none, and the cooldown has run out. Not in the tutorial, which cannot be lost.
     * Method generated by Claude.
     *
     * @param deltaSeconds the time since the last frame, in seconds
     */
    private void updatePityMegaBlast(double deltaSeconds) {
        pityCooldown = Math.max(0, pityCooldown - deltaSeconds);
        if (!pityEnabled || level.isTutorial() || pityCooldown > 0
                || powerUps.getCount(PowerUp.MEGA_BLAST) > 0
                || getFallingCount() < getPityThreshold()) {
            return;
        }
        if (powerUps.collect(PowerUp.MEGA_BLAST)) {
            pityAwards++;
            pityCooldown = PITY_COOLDOWN_SECONDS;
        }
    }

    /**
     * Returns how many free Mega Blasts were given this attempt.
     *
     * @return the number given
     */
    public int getPityAwards() {
        return pityAwards;
    }

    /**
     * Returns how much faster the level is now, from destroyed asteroids (FR 4).
     *
     * @return 1.0 at the start, up to 1.0 + MAX_RAMP
     */
    public double getRampMultiplier() {
        return 1.0 + Math.min(MAX_RAMP, score.getAsteroidsDestroyed() * RAMP_PER_ASTEROID);
    }

    /**
     * Returns the fall speed a new asteroid would get now, after difficulty,
     * the ramp from destroyed asteroids and the boss fight speed-up.
     *
     * @return the speed in pixels per second
     */
    public double getCurrentAsteroidSpeed() {
        double speed = asteroidSpeed * getRampMultiplier();
        return bossFightActive ? speed * BOSS_FIGHT_SPEED_FACTOR : speed;
    }

    /**
     * Returns the time between spawns now, shorter as the level ramps up
     * and during the boss fight.
     *
     * @return seconds between spawns
     */
    public double getCurrentSpawnInterval() {
        double interval = level.getSpawnRate() / getRampMultiplier();
        return bossFightActive ? interval * BOSS_FIGHT_SPAWN_FACTOR : interval;
    }

    /**
     * Creates one asteroid at the top of the screen with a random word, a
     * size that matches the word's length, a random x position and,
     * sometimes, a power-up. Method generated by Claude.
     */
    private void spawnAsteroid() {
        String word = level.isTutorial()
                ? Level.TUTORIAL_WORD
                : wordBank.getRandomWord(level.getWordTier());
        AsteroidSize size = AsteroidSize.forWord(word);
        double usableWidth = Math.max(0, screenWidth - 2 * SPAWN_MARGIN);
        double x = usableWidth > 0 ? SPAWN_MARGIN + random.nextDouble() * usableWidth : screenWidth / 2;
        asteroidsSpawned++;
        PowerUp powerUp = choosePowerUp();
        if (powerUp == PowerUp.NONE && powerUpIsOverdue()) {
            powerUp = randomAllowedPowerUp();
        }
        if (powerUp != PowerUp.NONE) {
            powerUpSpawned = true;
        }
        Asteroid asteroid = new Asteroid(word, size, x, getCurrentAsteroidSpeed(), powerUp);
        asteroid.setSpeedMultiplier(powerUps.getSpeedMultiplier());
        asteroids.add(asteroid);
    }

    /**
     * Picks a power-up for a new asteroid (FR 10, 14).
     *
     * @return a power-up allowed on this level, or NONE
     */
    private PowerUp choosePowerUp() {
        if (random.nextDouble() >= powerUpChance) {
            return PowerUp.NONE;
        }
        return randomAllowedPowerUp();
    }

    /**
     * Checks whether the guaranteed power-up is due: none has appeared yet and
     * enough of the level has spawned. Never in the tutorial.
     *
     * @return true if the next asteroid must carry a power-up
     */
    private boolean powerUpIsOverdue() {
        if (powerUpSpawned || level.isTutorial()) {
            return false;
        }
        int due = Math.max(1, (int) Math.ceil(level.getRequiredAsteroids() * GUARANTEED_POWER_UP_POINT));
        return asteroidsSpawned >= due;
    }

    /**
     * Picks one of the power-ups allowed right now, at random.
     *
     * @return a power-up allowed on this level, or NONE if there are none
     */
    private PowerUp randomAllowedPowerUp() {
        List<PowerUp> allowed = new ArrayList<>();
        for (PowerUp powerUp : PowerUp.values()) {
            if (canUsePowerUp(powerUp)) {
                allowed.add(powerUp);
            }
        }
        return allowed.isEmpty() ? PowerUp.NONE : allowed.get(random.nextInt(allowed.size()));
    }

    /**
     * Sets every falling asteroid's speed to match Slow Time, so it starts and
     * ends for all of them at once. Asteroids flying at the boss always keep
     * full speed, so Slow Time never delays damage to the boss.
     */
    private void applySpeedMultiplier() {
        double multiplier = powerUps.getSpeedMultiplier();
        for (Asteroid asteroid : asteroids) {
            asteroid.setSpeedMultiplier(asteroid.isRedirected() ? 1.0 : multiplier);
        }
    }

    /**
     * Moves every asteroid. Ones that reach the planet damage its shield and
     * are removed (FR 3). Redirected ones that reach the boss count as
     * destroyed and, during the boss fight, damage the boss.
     * 
     * This method was MODIFIED by Claude, not fully written.
     *
     * @param deltaSeconds the time since the last frame, in seconds
     */
    private void moveAsteroids(double deltaSeconds) {
        Iterator<Asteroid> it = asteroids.iterator();
        while (it.hasNext()) {
            Asteroid asteroid = it.next();
            asteroid.update(deltaSeconds);
            boolean crashed = asteroid.hasReachedPlanet(planetY);
            if (!crashed && !asteroid.hasReachedTarget()) {
                continue;
            }
            it.remove();
            if (asteroid == target) {
                target = null;
            }
            if (crashed) {
                damagePlanet(asteroid.getSize().getDamage());
            } else {
                score.addDestroyedAsteroid(asteroid.getSize());
                if (bossFightActive) {
                    boss.takeDamage(bossDamageFor(asteroid));
                }
            }
        }
    }

    /**
     * Lets the boss attack the planet when its timer runs out (FR 123).
     *
     * @param deltaSeconds the time since the last frame, in seconds
     */
    private void updateBoss(double deltaSeconds) {
        if (bossFightActive && boss.update(deltaSeconds)) {
            damagePlanet(boss.getAttackDamage());
        }
    }

    /**
     * Types one letter. With no target, it locks onto the asteroid closest
     * to the planet whose word starts with the letter. Method generated by Claude.
     *
     * @param c the lower case letter typed
     * @return true if the letter was correct
     */
    private boolean typeLetter(char c) {
        if (target == null) {
            target = findTarget(c);
            if (target == null) {
                score.recordIncorrectKeystroke();
                return false;
            }
        }
        if (!target.typeCharacter(c)) {
            score.recordIncorrectKeystroke();
            return false;
        }
        score.recordCorrectKeystroke();
        if (target.isFullyTyped()) {
            if (grapeshotArmed) {
                fireGrapeshot(target);
            }
            if (bossFightActive) {
                // FR 14: during the boss fight, typed asteroids fly at the boss
                powerUps.collect(target.getPowerUp());
                target.redirectTo(boss.getX(), boss.getY());
                target = null;
            } else {
                destroy(target);
            }
        }
        return true;
    }

    /**
     * Finds the asteroid closest to the planet whose word starts with a letter. I really struggled understanding how to do this, so it was generated by Claude.
     *
     * @param c the lower case letter typed
     * @return the asteroid, or null if none matches
     */
    private Asteroid findTarget(char c) {
        Asteroid best = null;
        for (Asteroid asteroid : asteroids) {
            if (asteroid.isRedirected() || asteroid.getTypedCount() != 0) {
                continue;
            }
            if (Character.toLowerCase(asteroid.getWord().charAt(0)) != c) {
                continue;
            }
            if (best == null || asteroid.getY() > best.getY()) {
                best = asteroid;
            }
        }
        return best;
    }

    /**
     * Removes an asteroid, awards its points and collects any power-up it
     * carried, whether it was typed or caught by Mega Blast or Grapeshot.
     *
     * @param asteroid the asteroid to destroy
     */
    private void destroy(Asteroid asteroid) {
        asteroids.remove(asteroid);
        score.addDestroyedAsteroid(asteroid.getSize());
        powerUps.collect(asteroid.getPowerUp());
        if (asteroid == target) {
            target = null;
        }
    }

    /**
     * Grapeshot's blast: every asteroid within {@link PowerUp#GRAPESHOT_RADIUS}
     * of the typed asteroid is destroyed and scores points. During the boss
     * fight they fly at the boss instead, so they damage it. The typed
     * asteroid itself is handled by the caller as usual. Assisted by Claude in creation.
     *
     * @param center the asteroid the player just finished typing
     */
    private void fireGrapeshot(Asteroid center) {
        grapeshotArmed = false;
        grapeshotBlasts++;
        lastBlastX = center.getX();
        lastBlastY = center.getY();
        for (Asteroid asteroid : new ArrayList<>(asteroids)) {
            if (asteroid == center || asteroid.isRedirected()
                    || asteroid.distanceTo(lastBlastX, lastBlastY) > PowerUp.GRAPESHOT_RADIUS) {
                continue;
            }
            if (bossFightActive) {
                powerUps.collect(asteroid.getPowerUp());
                asteroid.resetTyping();
                asteroid.redirectTo(boss.getX(), boss.getY());
            } else {
                destroy(asteroid);
            }
        }
    }

    /**
     * Checks whether a power-up can be used or spawned right now. Every
     * power-up works on every level, including during the boss fight.
     *
     * @param powerUp the power-up to check
     * @return true if it is allowed now
     */
    public boolean canUsePowerUp(PowerUp powerUp) {
        if (powerUp == null || powerUp == PowerUp.NONE) {
            return false;
        }
        return powerUp.canSpawnOn(level.isBossLevel());
    }

    /**
     * Checks whether Grapeshot is armed and waiting for the next typed asteroid.
     *
     * @return true if armed
     */
    public boolean isGrapeshotArmed() {
        return grapeshotArmed;
    }

    /**
     * Returns how many Grapeshot blasts have gone off this attempt.
     *
     * @return the number of blasts
     */
    public int getGrapeshotBlasts() {
        return grapeshotBlasts;
    }

    /**
     * Returns the x position of the last Grapeshot blast.
     *
     * @return x in pixels
     */
    public double getLastBlastX() {
        return lastBlastX;
    }

    /**
     * Returns the y position of the last Grapeshot blast.
     *
     * @return y in pixels
     */
    public double getLastBlastY() {
        return lastBlastY;
    }

    /**
     * Removes shield bars, except in the tutorial, where the shield is
     * infinite (FR 51).
     *
     * @param damage the bars to remove
     */
    private void damagePlanet(int damage) {
        if (!level.isTutorial()) {
            planet.takeDamage(damage);
        }
    }

    /**
     * Returns how much health an asteroid takes off the boss. The wiki does
     * not say, so longer words hit harder: one point per letter.
     *
     * @param asteroid the asteroid that hit the boss
     * @return the damage dealt
     */
    private static int bossDamageFor(Asteroid asteroid) {
        return asteroid.getWord().length();
    }

    /**
     * Ends the level or starts the boss fight. Losing is checked first, so a
     * frame that does both is a loss (FR 13, 125). On a normal level, reaching
     * the threshold clears it (FR 8). On a boss level it starts the boss
     * fight, and beating the boss clears it (FR 119, 124).
     */
    private void checkWinOrLose() {
        if (state != GameState.PLAYING) {
            return;
        }
        if (planet.planetHealthZero()) {
            state = GameState.GAME_OVER;
            return;
        }
        boolean thresholdReached = score.getAsteroidsDestroyed() >= level.getRequiredAsteroids();
        if (boss == null) {
            if (thresholdReached) {
                state = GameState.LEVEL_CLEARED;
            }
        } else if (!bossFightActive) {
            if (thresholdReached) {
                bossFightActive = true;
                boss.reset();
            }
        } else if (boss.isDefeated()) {
            state = GameState.LEVEL_CLEARED;
        }
    }

    /**
     * Checks whether the boss fight has started.
     *
     * @return true on a boss level once the threshold is reached
     */
    public boolean isBossFightActive() {
        return bossFightActive;
    }

    /**
     * Checks whether the boss was beaten, for Statistics.recordBossDefeated.
     *
     * @return true if the boss fight ended with the boss defeated
     */
    public boolean isBossDefeated() {
        return bossFightActive && boss.isDefeated();
    }

    /**
     * Returns the boss, for drawing it and its health bar (FR 120).
     *
     * @return the boss, or null if this is not a boss level
     */
    public Boss getBoss() {
        return boss;
    }

    /**
     * Returns the asteroids on screen, for drawing.
     *
     * @return a read-only list of asteroids
     */
    public List<Asteroid> getAsteroids() {
        return Collections.unmodifiableList(asteroids);
    }

    /**
     * Returns the asteroid being typed, so the UI can highlight it.
     *
     * @return the target, or null if none is locked
     */
    public Asteroid getTarget() {
        return target;
    }

    /**
     * Returns the current phase of the level.
     *
     * @return PLAYING, PAUSED, GAME_OVER or LEVEL_CLEARED
     */
    public GameState getState() {
        return state;
    }

    /**
     * Returns the score for this attempt.
     *
     * @return the score
     */
    public Score getScore() {
        return score;
    }

    /**
     * Returns the planet being defended.
     *
     * @return the planet
     */
    public Planet getPlanet() {
        return planet;
    }

    /**
     * Returns the level being played.
     *
     * @return the level
     */
    public Level getLevel() {
        return level;
    }

    /**
     * Returns the fall speed of new asteroids, after difficulty but before the ramp.
     *
     * @return the speed in pixels per second
     */
    public double getAsteroidSpeed() {
        return asteroidSpeed;
    }

    /**
     * Returns the power-ups the player holds, for the HUD.
     *
     * @return the power-up inventory
     */
    public PowerUpInventory getPowerUps() {
        return powerUps;
    }

    /**
     * Returns how many power-ups were used, for Statistics.recordBoosterUsed.
     *
     * @return the number used this attempt
     */
    public int getPowerUpsUsed() {
        return powerUpsUsed;
    }

    /**
     * Builds the results for the end-of-level screen.
     *
     * @return the summary of this attempt
     */
    public LevelSummary createSummary() {
        return score.createSummary();
    }
}

