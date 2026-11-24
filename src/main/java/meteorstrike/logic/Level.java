package meteorstrike.logic;


/**
 * Holds settings for one level which are speed, spawn rate, asteroids to clear,
 * word tier and whether it has a boss. Level 0 will represent the tutorial.
 *
 * @author Mayar Al Jawhary
 */
public class Level {
    public static final int TUTORIAL_LEVEL = 0;
    public static final int MAX_LEVEL = 5;
    public static final String TUTORIAL_WORD = "asteroid";

    // Level settings for levels 0 to 5. Each index corresponds to a level number. (still placeholders and need testing)
    private static final double[] SPEEDS = {30, 40, 50, 60, 70, 80};
    private static final double[] SPAWN_RATES = {1.5, 1.2, 1.0, 0.8, 0.6, 0.5};
    private static final int[] REQUIRED_ASTEROIDS = {5, 10, 15, 20, 25, 30};
    private static final int[] WORD_TIERS = {0, 1, 2, 3, 4, 4};

    private int levelNumber;
    private double baseSpeed;
    private double spawnRate;
    private int requiredAsteroids;
    private boolean hasBoss;
    private int wordTier;

    /**
     * Creates a level with the settings for the given level number.
     *
     * @param num the level number (0 to 5)
     * @throws IllegalArgumentException if the number is outside 0 to 5
     */
    public Level(int num) {
        if (num < TUTORIAL_LEVEL || num > MAX_LEVEL) {
            throw new IllegalArgumentException("Level number must be between 0 and 5");
        }
        this.levelNumber = num;
        this.baseSpeed = SPEEDS[num];
        this.spawnRate = SPAWN_RATES[num];
        this.requiredAsteroids = REQUIRED_ASTEROIDS[num];
        this.wordTier = WORD_TIERS[num];
        this.hasBoss = num == MAX_LEVEL;
    }

    /**
     * Returns the speed multiplier for the given difficulty.
     *
     * @param difficulty the player's chosen difficulty
     * @return the multiplier to apply to asteroid speed
     */
    public double getDifficultyMultiplier(Difficulty difficulty) {
        switch (difficulty) {
            case NORMAL:
                return 1.0;
            case MEDIUM:
                return 1.25;
            case HARDCORE:
                return 1.5;
            default:
                throw new IllegalArgumentException("Unknown difficulty: " + difficulty);
        }
    }

    /**
     * Returns whether this level has a boss fight.
     *
     * @return true if this level has a boss
     */
    public boolean isBossLevel() {
        return hasBoss;
    }

    /**
     * Returns whether this level is the tutorial.
     *
     * @return true if this is level 0
     */
    public boolean isTutorial() {
        return levelNumber == TUTORIAL_LEVEL;
    }

    /**
     * Returns the level number.
     *
     * @return the level number
     */
    public int getLevelNumber() {
        return levelNumber;
    }

    /**
     * Returns the base falling speed of asteroids.
     *
     * @return the base speed
     */
    public double getBaseSpeed() {
        return baseSpeed;
    }

    /**
     * Returns the time between asteroid spawns.
     *
     * @return seconds between spawns
     */
    public double getSpawnRate() {
        return spawnRate;
    }

    /**
     * Returns how many asteroids must be destroyed to clear the level.
     *
     * @return the number of asteroids required
     */
    public int getRequiredAsteroids() {
        return requiredAsteroids;
    }

    /**
     * Returns the word tier used for this level.
     *
     * @return the word tier (0 for the tutorial)
     */
    public int getWordTier() {
        return wordTier;
    }
}