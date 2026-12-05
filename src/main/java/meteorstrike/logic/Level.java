package meteorstrike.logic;

/**
 * Holds settings for one level which are speed, spawn rate, asteroids to clear,
 * word tier and whether it has a boss. Level 0 will represent the tutorial.
 * Every other level ends in a titan fight (see {@link Boss}).
 *
 * @author Mayar Al Jawhary
 */
public class Level {
    /** The level number used for the tutorial. */
    public static final int TUTORIAL_LEVEL = 0;
    /** The last level. */
    public static final int MAX_LEVEL = 5;
    /** The only word that appears in the tutorial. */
    public static final String TUTORIAL_WORD = "asteroid";

    // Level settings for levels 0 to 5. Each index corresponds to a level number.
    // Tuned for a play field about 410 px tall. Spawn gaps grow with word length so the
    // typing speed needed stays reachable. Difficulty does not change fall speed; it keeps
    // more asteroids on screen at once and makes power-ups rarer (see the tables below).

    /** Fall speed in pixels per second on Easy (Difficulty.NORMAL), before difficulty and ramp. */
    private static final double[] SPEEDS = {25, 25, 30, 33, 36, 38};

    /** Seconds between new asteroids at the start of the level. */
    private static final double[] SPAWN_RATES = {4.0, 4.0, 4.2, 5.0, 6.5, 6.5};

    /** Most falling asteroids allowed on screen at once; new ones wait until there is room. */
    private static final int[] MAX_ON_SCREEN = {2, 3, 3, 4, 4, 4};

    /**
     * Fewest falling asteroids kept on screen on each difficulty (Easy, Normal,
     * Hardcore). When a fast typist clears the screen, new asteroids appear at
     * once instead of one at a time, so power-ups are not the only way to stay busy.
     */
    private static final int[] MIN_ON_SCREEN_BY_DIFFICULTY = {0, 2, 3};

    /** Chance (0 to 1) that a new asteroid carries a power-up on Easy, Normal and Hardcore. */
    private static final double[] POWER_UP_CHANCE_BY_DIFFICULTY = {0.10, 0.06, 0.04};

    /** Extra falling asteroids allowed on screen at once on Hardcore. */
    private static final int HARDCORE_EXTRA_ON_SCREEN = 1;

    /** Asteroids the player must destroy to clear each level. */
    private static final int[] REQUIRED_ASTEROIDS = {5, 10, 15, 20, 25, 30};
    /**
     * Typing speed (WPM) each level expects before its titan on Easy, by
     * level number. The titan needs {@link Boss#BOSS_WPM_BONUS} more.
     */
    private static final int[] EXPECTED_WPM_EASY = {0, 6, 9, 12, 14, 16};

    /** Typing speed (WPM) each level expects before its titan on Hardcore, by level number. */
    private static final int[] EXPECTED_WPM_HARDCORE = {0, 20, 29, 38, 47, 56};

    /** Word tier used for each level (0 is the tutorial word). */
    private static final int[] WORD_TIERS = {0, 1, 2, 3, 4, 4};

    /** This level's number, 0 (tutorial) to 5. */
    private final int levelNumber;
    /** Fall speed in pixels per second, before difficulty and ramp. */
    private final double baseSpeed;
    /** Seconds between new asteroids at the start of the level. */
    private final double spawnRate;
    /** Asteroids that must be destroyed to clear this level. */
    private final int requiredAsteroids;
    /** True if this level ends with a boss fight. */
    private final boolean hasBoss;
    /** The word tier new asteroids take their words from. */
    private final int wordTier;
    /** Most falling asteroids on screen at once, before difficulty. */
    private final int maxOnScreen;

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
        this.maxOnScreen = MAX_ON_SCREEN[num];
        this.hasBoss = num != TUTORIAL_LEVEL;
    }

    /**
     * Returns the speed multiplier for the given difficulty. Every difficulty
     * falls at the same speed: harder ones keep more asteroids on screen
     * instead, so the screen is busier without asking young players to type
     * much faster.
     *
     * @param difficulty the player's chosen difficulty
     * @return the multiplier to apply to asteroid speed
     */
    public double getDifficultyMultiplier(Difficulty difficulty) {
        switch (difficulty) {
            case NORMAL:
            case MEDIUM:
            case HARDCORE:
                return 1.0;
            default:
                throw new IllegalArgumentException("Unknown difficulty: " + difficulty);
        }
    }

    /**
     * Returns the most falling asteroids allowed on screen at once on the
     * given difficulty. Hardcore allows more so fast typists stay busy.
     *
     * @param difficulty the player's chosen difficulty
     * @return the on-screen cap for this level and difficulty
     */
    public int getMaxOnScreen(Difficulty difficulty) {
        requireDifficulty(difficulty);
        return difficulty == Difficulty.HARDCORE ? maxOnScreen + HARDCORE_EXTRA_ON_SCREEN : maxOnScreen;
    }

    /**
     * Returns the fewest falling asteroids kept on screen on the given
     * difficulty, never more than the on-screen cap. The tutorial keeps none.
     *
     * @param difficulty the player's chosen difficulty
     * @return the minimum number of falling asteroids
     */
    public int getMinOnScreen(Difficulty difficulty) {
        int cap = getMaxOnScreen(difficulty);
        if (isTutorial()) {
            return 0;
        }
        return Math.min(cap, MIN_ON_SCREEN_BY_DIFFICULTY[difficulty.ordinal()]);
    }

    /**
     * Returns the chance that a new asteroid carries a power-up on the given
     * difficulty. The tutorial uses the Easy chance.
     *
     * @param difficulty the player's chosen difficulty
     * @return a chance from 0 to 1
     */
    public double getPowerUpChance(Difficulty difficulty) {
        requireDifficulty(difficulty);
        return isTutorial() ? POWER_UP_CHANCE_BY_DIFFICULTY[0]
                : POWER_UP_CHANCE_BY_DIFFICULTY[difficulty.ordinal()];
    }

    /**
     * Returns the typing speed this level expects before its titan, in words
     * per minute. Normal is halfway between Easy and Hardcore, rounded down.
     * The tutorial expects no particular speed.
     *
     * @param difficulty the player's chosen difficulty
     * @return the expected WPM (0 for the tutorial)
     * @throws IllegalArgumentException if difficulty is null
     */
    public int getExpectedWpm(Difficulty difficulty) {
        requireDifficulty(difficulty);
        int easy = EXPECTED_WPM_EASY[levelNumber];
        int hardcore = EXPECTED_WPM_HARDCORE[levelNumber];
        switch (difficulty) {
            case NORMAL:
                return easy;
            case MEDIUM:
                return (easy + hardcore) / 2;
            default:
                return hardcore;
        }
    }

    /**
     * Returns whether a free Mega Blast is given when the screen is nearly
     * full. Hardcore gives none.
     *
     * @param difficulty the player's chosen difficulty
     * @return true unless the difficulty is Hardcore
     */
    public boolean givesPityMegaBlast(Difficulty difficulty) {
        requireDifficulty(difficulty);
        return difficulty != Difficulty.HARDCORE;
    }

    /**
     * Returns whether this level has a boss fight. Every level except the
     * tutorial ends with one.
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

    /**
     * Returns the most falling asteroids allowed on screen at once.
     *
     * @return the on-screen cap for this level
     */
    public int getMaxOnScreen() {
        return maxOnScreen;
    }

    /**
     * Rejects a missing difficulty.
     *
     * @param difficulty the player's chosen difficulty
     * @throws IllegalArgumentException if difficulty is null
     */
    private static void requireDifficulty(Difficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("Unknown difficulty: null");
        }
    }
}
