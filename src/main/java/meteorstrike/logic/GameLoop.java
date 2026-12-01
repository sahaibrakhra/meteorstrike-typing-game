package meteorstrike.logic;
 
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
 
/**
 * Runs one level of the game. Each frame the UI calls {@link #tick(double)},
 * which spawns new asteroids over time, moves every asteroid, applies damage
 * to the planet, and checks whether the level is won or lost. Every key the
 * player presses goes to {@link #handleKey(char)}: letters type the word on
 * the targeted asteroid, keys 1 to 3 use a power-up, and 0 pauses.
 *
 * <p>The player does not steer anything. They act by typing, so "moving" in
 * this game means locking onto an asteroid and typing its word before it
 * reaches the planet. Typing the first letter of a word locks onto the
 * asteroid closest to the planet that starts with that letter. The lock stays
 * until the word is finished or the asteroid hits the planet.</p>
 *
 * <p>Power-ups are earned by typing a coloured power-up asteroid (FR 10) and
 * are held in a {@link PowerUpInventory}. Keys: 1 = Slow Time (normal levels),
 * 2 = Grapeshot (boss level), 3 = Mega Blast.</p>
 *
 * <p>The level is won when enough asteroids are destroyed and lost when the
 * planet's shield reaches zero (FR 8, 13). Asteroids fall faster and spawn
 * more often as the player destroys more of them (FR 4). Key 0 pauses and
 * resumes (FR 23). The tutorial cannot be lost, because the planet takes no
 * damage there (FR 51).</p>
 *
 * <p>On a boss level, reaching the threshold starts a fight with a
 * {@link Boss} instead of ending the level (FR 8, 14, 119). From then on,
 * typed asteroids fly to the boss and damage it instead of exploding. The
 * boss attacks the planet on its own timer (FR 123), and the level is cleared
 * when the boss is defeated (FR 124).</p>
 *
 * <p>This class is the GameEngine from the class diagram: it has no JavaFX
 * dependencies, so the UI's AnimationTimer only needs to pass in the time
 * since the last frame.</p>
 *
 * <p>Parts of this file were generated with Claude (Anthropic).</p>
 *
 * @author Ettore Woods
 */
public class GameLoop {
 
    /** The chance (0 to 1) that a new asteroid carries a power-up. */
    public static final double POWER_UP_CHANCE = 0.1;
 
    /** Asteroids spawn at least this far from the left and right edges, in pixels. */
    public static final double SPAWN_MARGIN = 40.0;
 
    /** How much faster each destroyed asteroid makes the level, as a fraction (FR 4). */
    public static final double RAMP_PER_ASTEROID = 0.02;
 
    /** The most the level can speed up, as a fraction (0.5 means 50% faster). */
    public static final double MAX_RAMP = 0.5;
 
    /** Where the boss sits, in pixels from the top of the screen. */
    public static final double BOSS_Y = 120.0;
 
    /** The level being played. */
    private final Level level;
 
    /** The planet the player defends. */
    private final Planet planet;
 
    /** The word source for new asteroids. */
    private final WordBank wordBank;
 
    /** Random numbers for spawn position, size and power-ups. */
    private final Random random;
 
    /** The score, typing speed and errors for this attempt. */
    private final Score score;
 
    /** The width of the play area in pixels. */
    private final double screenWidth;
 
    /** The y position where the planet's surface begins. */
    private final double planetY;
 
    /** The fall speed of new asteroids after the difficulty multiplier. */
    private final double asteroidSpeed;
 
    /** The asteroids currently on screen. */
    private final List<Asteroid> asteroids = new ArrayList<>();
 
    /** The power-ups the player holds and Slow Time. */
    private final PowerUpInventory powerUps = new PowerUpInventory();
 
    /** The boss, or null if this is not a boss level. */
    private final Boss boss;
 
    /** The asteroid the player is typing, or null if none is locked. */
    private Asteroid target;
 
    /** The current phase of the level. */
    private GameState state;
 
    /** Seconds since the last asteroid spawned. */
    private double spawnTimer;
 
    /** How many power-ups the player used this attempt. */
    private int powerUpsUsed;
 
    /** True once the boss fight has started on a boss level. */
    private boolean bossFightActive;
 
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
     * Creates a game loop with a chosen random source, so tests can repeat a game.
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
        this.score = new Score();
        this.asteroidSpeed = level.getBaseSpeed() * level.getDifficultyMultiplier(difficulty);
        this.boss = level.isBossLevel() ? new Boss(difficulty, screenWidth / 2, BOSS_Y) : null;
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
        if (boss != null) {
            boss.reset();
        }
        // Start full so the first asteroid appears on the first frame
        spawnTimer = level.getSpawnRate();
        state = GameState.PLAYING;
    }
 
    /**
     * Runs one frame. Does nothing unless the level is being played.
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
        applySpeedMultiplier();
        moveAsteroids(deltaSeconds);
        updateBoss(deltaSeconds);
        checkWinOrLose();
    }
 
    /**
     * Handles one key press. Letters type the targeted word, keys 1 to 3
     * use a power-up, and 0 pauses or resumes (FR 23). Other keys are
     * ignored. Only 0 works while paused.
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
            return activatePowerUp(key - '0');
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
     * 3 Mega Blast). A power-up is not spent if it cannot be used on this
     * level (FR 14), or for Slow Time, while Slow Time is already running.
     *
     * @param key the number key pressed, 1 to 3
     * @return true if a power-up was used
     */
    public boolean activatePowerUp(int key) {
        PowerUp powerUp = PowerUpInventory.forKey(key);
        if (state != GameState.PLAYING || powerUp == PowerUp.NONE
                || !powerUp.canSpawnOn(level.isBossLevel())) {
            return false;
        }
        if (powerUp == PowerUp.SLOW_TIME && powerUps.isSlowTimeActive()) {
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
                fireGrapeshot();
                break;
            case MEGA_BLAST:
                for (Asteroid asteroid : new ArrayList<>(asteroids)) {
                    if (!asteroid.isRedirected()) {
                        destroy(asteroid, false);
                    }
                }
                break;
            default:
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
        if (level.isBossLevel()) {
            return true;
        }
        return score.getAsteroidsDestroyed() + asteroids.size() < level.getRequiredAsteroids();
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
     * Returns the fall speed a new asteroid would get now, after difficulty
     * and the ramp from destroyed asteroids.
     *
     * @return the speed in pixels per second
     */
    public double getCurrentAsteroidSpeed() {
        return asteroidSpeed * getRampMultiplier();
    }
 
    /**
     * Returns the time between spawns now, shorter as the level ramps up.
     *
     * @return seconds between spawns
     */
    public double getCurrentSpawnInterval() {
        return level.getSpawnRate() / getRampMultiplier();
    }
 
    /**
     * Creates one asteroid at the top of the screen with a random word,
     * size, x position and, sometimes, a power-up.
     */
    private void spawnAsteroid() {
        String word = level.isTutorial()
                ? Level.TUTORIAL_WORD
                : wordBank.getRandomWord(level.getWordTier());
        AsteroidSize[] sizes = AsteroidSize.values();
        AsteroidSize size = sizes[random.nextInt(sizes.length)];
        double usableWidth = Math.max(0, screenWidth - 2 * SPAWN_MARGIN);
        double x = usableWidth > 0 ? SPAWN_MARGIN + random.nextDouble() * usableWidth : screenWidth / 2;
        Asteroid asteroid = new Asteroid(word, size, x, getCurrentAsteroidSpeed(), choosePowerUp());
        asteroid.setSpeedMultiplier(powerUps.getSpeedMultiplier());
        asteroids.add(asteroid);
    }
 
    /**
     * Picks a power-up for a new asteroid (FR 10, 14).
     *
     * @return a power-up allowed on this level, or NONE
     */
    private PowerUp choosePowerUp() {
        if (random.nextDouble() >= POWER_UP_CHANCE) {
            return PowerUp.NONE;
        }
        List<PowerUp> allowed = new ArrayList<>();
        for (PowerUp powerUp : PowerUp.values()) {
            if (powerUp != PowerUp.NONE && powerUp.canSpawnOn(level.isBossLevel())) {
                allowed.add(powerUp);
            }
        }
        return allowed.get(random.nextInt(allowed.size()));
    }
 
    /**
     * Sets every asteroid's speed to match Slow Time, so it starts and ends
     * for all of them at once.
     */
    private void applySpeedMultiplier() {
        double multiplier = powerUps.getSpeedMultiplier();
        for (Asteroid asteroid : asteroids) {
            asteroid.setSpeedMultiplier(multiplier);
        }
    }
 
    /**
     * Moves every asteroid. Ones that reach the planet damage its shield and
     * are removed (FR 3). Redirected ones that reach the boss count as
     * destroyed and, during the boss fight, damage the boss.
     *
     * @param deltaSeconds the time since the last frame, in seconds
     */
    private void moveAsteroids(double deltaSeconds) {
        Iterator<Asteroid> it = asteroids.iterator();
        while (it.hasNext()) {
            Asteroid asteroid = it.next();
            asteroid.update(deltaSeconds);
            if (asteroid.hasReachedPlanet(planetY)) {
                damagePlanet(asteroid.getSize().getDamage());
                it.remove();
                if (asteroid == target) {
                    target = null;
                }
            } else if (asteroid.hasReachedTarget()) {
                it.remove();
                score.addDestroyedAsteroid(asteroid.getSize());
                if (bossFightActive) {
                    boss.takeDamage(bossDamageFor(asteroid));
                }
                if (asteroid == target) {
                    target = null;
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
     * to the planet whose word starts with the letter.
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
            if (bossFightActive) {
                // FR 14: during the boss fight, typed asteroids fly at the boss
                powerUps.collect(target.getPowerUp());
                target.redirectTo(boss.getX(), boss.getY());
                target = null;
            } else {
                destroy(target, true);
            }
        }
        return true;
    }
 
    /**
     * Finds the asteroid closest to the planet whose word starts with a letter.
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
     * Removes an asteroid and awards its points.
     *
     * @param asteroid     the asteroid to destroy
     * @param grantPowerUp true to collect its power-up (only when typed)
     */
    private void destroy(Asteroid asteroid, boolean grantPowerUp) {
        asteroids.remove(asteroid);
        score.addDestroyedAsteroid(asteroid.getSize());
        if (grantPowerUp) {
            powerUps.collect(asteroid.getPowerUp());
        }
        if (asteroid == target) {
            target = null;
        }
    }
 
    /**
     * Sends every asteroid within Grapeshot's radius of the planet toward
     * the boss, so the ones about to hit are saved first (FR 14).
     */
    private void fireGrapeshot() {
        double radius = PowerUp.GRAPESHOT.getRadius();
        for (Asteroid asteroid : asteroids) {
            if (!asteroid.isRedirected()
                    && asteroid.distanceTo(screenWidth / 2, planetY) <= radius) {
                asteroid.resetTyping();
                asteroid.redirectTo(boss.getX(), boss.getY());
                if (asteroid == target) {
                    target = null;
                }
            }
        }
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
 