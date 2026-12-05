package meteorstrike.logic;

/**
 * Represents the titan that ends every level (issue #12). A titan spawns
 * after the player destroys the level's required threshold of asteroids,
 * attacks the planet on a fixed cooldown, and takes damage from redirected
 * asteroids (one point per letter).
 *
 * <p>Each level's titan is tuned to a target typing speed for the boss phase.
 * The titan breaks a full {@value #FIGHT_ATTACKS}-bar shield in
 * {@value #FIGHT_ATTACKS} attacks, so the player has
 * {@code FIGHT_ATTACKS * attackInterval} seconds to deal its health in
 * letters. Its health is the number of letters a player typing at the target
 * WPM (five letters per word) types in that time. The target is the
 * level's own expected WPM ({@link Level#getExpectedWpm(Difficulty)}) plus
 * {@value #BOSS_WPM_BONUS}, on every difficulty:</p>
 *
 * <pre>
 * Level  Titan          Easy  Normal  Hardcore   (WPM needed in the boss phase)
 *   1    Moon Titan      18     25       32
 *   2    Mars Titan      21     31       41
 *   3    Saturn Titan    24     37       50
 *   4    Neptune Titan   26     42       59
 *   5    Titan King      28     48       68
 * </pre>
 *
 * <p>Screen coordinates follow the JavaFX convention: x grows to the right and
 * y grows downward. This class has no JavaFX dependencies.</p>
 *
 * @author Mayar Al Jawhary
 */
public class Boss {

    /** Display name of each level's titan, indexed by level number (0, the tutorial, has none). */
    private static final String[] NAMES = {
        null, "Moon Titan", "Mars Titan", "Saturn Titan", "Neptune Titan", "Titan King"
    };

    /** How much faster than the rest of its level a titan needs the player to type, in WPM. */
    public static final int BOSS_WPM_BONUS = 12;

    /** Time in seconds between titan attacks on the planet. */
    public static final double DEFAULT_ATTACK_INTERVAL_SECONDS = 10.0;

    /** Default damage dealt to the planet per titan attack (one shield bar, like a big asteroid). */
    public static final int DEFAULT_ATTACK_DAMAGE = 1;

    /** Attacks a titan needs to break a full planet shield; sets the length of the fight. */
    public static final int FIGHT_ATTACKS = 5;

    /** Letters in one typed word, the usual WPM convention (matches Score). */
    private static final double LETTERS_PER_WORD = 5.0;

    // Instance fields
    /** The boss's display name. */
    private final String name;
    /** Starting and maximum health points. */
    private final int maxHealth;
    /** Health points left. */
    private int currentHealth;
    /** Seconds between attacks on the planet. */
    private final double attackIntervalSeconds;
    /** Seconds until the next attack. */
    private double attackCooldownRemaining;
    /** Shield bars removed per attack. */
    private final int attackDamage;
    /** Horizontal centre position in pixels. */
    private double xPos;
    /** Vertical centre position in pixels. */
    private double yPos;

    /**
     * Creates the titan for a level, scaled to the given difficulty, at the
     * specified position.
     *
     * @param levelNumber the level being played (1 to {@link Level#MAX_LEVEL})
     * @param difficulty  the active game difficulty
     * @param x           horizontal center position in pixels
     * @param y           vertical center position in pixels
     * @throws IllegalArgumentException if the level has no titan or difficulty is null
     */
    public Boss(int levelNumber, Difficulty difficulty, double x, double y) {
        this(nameFor(levelNumber), getStartingHealthFor(levelNumber, difficulty),
                DEFAULT_ATTACK_INTERVAL_SECONDS, DEFAULT_ATTACK_DAMAGE, x, y);
    }

    /**
     * Creates a modular boss instance.
     *
     * @param name                  display name of the boss
     * @param maxHealth             starting and maximum health points (at least 1)
     * @param attackIntervalSeconds seconds between attacks (must be positive)
     * @param attackDamage          shield bars removed per attack (at least 1)
     * @param x                     horizontal center position in pixels
     * @param y                     vertical center position in pixels
     * @throws IllegalArgumentException if any argument is invalid
     */
    public Boss(String name, int maxHealth, double attackIntervalSeconds,
                int attackDamage, double x, double y) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (maxHealth < 1) {
            throw new IllegalArgumentException("maxHealth must be at least 1");
        }
        if (attackIntervalSeconds <= 0) {
            throw new IllegalArgumentException("attackIntervalSeconds must be positive");
        }
        if (attackDamage < 1) {
            throw new IllegalArgumentException("attackDamage must be at least 1");
        }
        this.name = name;
        this.maxHealth = maxHealth;
        this.currentHealth = maxHealth;
        this.attackIntervalSeconds = attackIntervalSeconds;
        this.attackCooldownRemaining = attackIntervalSeconds;
        this.attackDamage = attackDamage;
        this.xPos = x;
        this.yPos = y;
    }

    /**
     * Returns the name of a level's titan.
     *
     * @param levelNumber the level (1 to {@link Level#MAX_LEVEL})
     * @return the titan's display name, such as "Moon Titan"
     * @throws IllegalArgumentException if the level has no titan
     */
    public static String nameFor(int levelNumber) {
        requireTitanLevel(levelNumber);
        return NAMES[levelNumber];
    }

    /**
     * Returns the typing speed a player needs during the boss phase to beat
     * a level's titan before it breaks a full shield: the level's expected
     * WPM on that difficulty plus {@value #BOSS_WPM_BONUS}.
     *
     * @param levelNumber the level (1 to {@link Level#MAX_LEVEL})
     * @param difficulty  the chosen difficulty
     * @return the target speed in words per minute
     * @throws IllegalArgumentException if the level has no titan or difficulty is null
     */
    public static int getRequiredWpm(int levelNumber, Difficulty difficulty) {
        requireTitanLevel(levelNumber);
        return new Level(levelNumber).getExpectedWpm(difficulty) + BOSS_WPM_BONUS;
    }

    /**
     * Returns a titan's starting health: the letters a player typing at the
     * required WPM types before the titan's attacks break a full shield.
     *
     * @param levelNumber the level (1 to {@link Level#MAX_LEVEL})
     * @param difficulty  the chosen difficulty
     * @return starting health points
     * @throws IllegalArgumentException if the level has no titan or difficulty is null
     */
    public static int getStartingHealthFor(int levelNumber, Difficulty difficulty) {
        double fightMinutes = FIGHT_ATTACKS * DEFAULT_ATTACK_INTERVAL_SECONDS / 60.0;
        return (int) Math.round(getRequiredWpm(levelNumber, difficulty) * LETTERS_PER_WORD * fightMinutes);
    }

    /**
     * Rejects a level with no titan (the tutorial or a number out of range).
     *
     * @param levelNumber the level number to check
     * @throws IllegalArgumentException if the level has no titan
     */
    private static void requireTitanLevel(int levelNumber) {
        if (levelNumber <= Level.TUTORIAL_LEVEL || levelNumber > Level.MAX_LEVEL) {
            throw new IllegalArgumentException("Level " + levelNumber + " has no titan");
        }
    }

    /**
     * Advances the boss's attack timer by one tick. When the cooldown expires,
     * the timer resets and this method signals that an attack should occur.
     *
     * @param deltaSeconds time elapsed since the last update, in seconds
     * @return true if the boss attacks on this update, false otherwise
     */
    public boolean update(double deltaSeconds) {
        if (deltaSeconds <= 0 || isDefeated()) {
            return false;
        }
        attackCooldownRemaining -= deltaSeconds;
        if (attackCooldownRemaining <= 0) {
            attackCooldownRemaining = attackIntervalSeconds;
            return true;
        }
        return false;
    }

    /**
     * Applies damage to the boss when a redirected asteroid hits it.
     * Health never drops below zero.
     *
     * @param damage amount of damage to subtract (must be non-negative)
     * @throws IllegalArgumentException if damage is negative
     */
    public void takeDamage(int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("damage must not be negative");
        }
        // Clamp to 0 so no negative hp
        currentHealth = Math.max(0, currentHealth - damage);
    }

    /**
     * Checks whether the boss's health has reached zero.
     *
     * @return true if defeated
     */
    public boolean isDefeated() {
        return currentHealth == 0;
    }

    /**
     * Returns the remaining health as a fraction from 0.0 to 1.0 for the UI health bar.
     *
     * @return current health divided by maximum health
     */
    public double getHealthFraction() {
        return (double) currentHealth / maxHealth;
    }

    /**
     * Resets the boss back to full health and a fresh attack cooldown.
     */
    public void reset() {
        currentHealth = maxHealth;
        attackCooldownRemaining = attackIntervalSeconds;
    }

    /**
     * Updates the boss's screen coordinates.
     *
     * @param x horizontal position in pixels
     * @param y vertical position in pixels
     */
    public void setPosition(double x, double y) {
        this.xPos = x;
        this.yPos = y;
    }

    /**
     * Returns the titan's display name.
     *
     * @return the titan's display name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the health the titan has left.
     *
     * @return current health points remaining
     */
    public int getCurrentHealth() {
        return currentHealth;
    }

    /**
     * Returns the health the titan started with.
     *
     * @return maximum starting health points
     */
    public int getMaxHealth() {
        return maxHealth;
    }

    /**
     * Returns how much shield one attack takes.
     *
     * @return shield damage dealt per titan attack
     */
    public int getAttackDamage() {
        return attackDamage;
    }

    /**
     * Returns the time until the titan attacks again.
     *
     * @return seconds remaining until the next attack
     */
    public double getAttackCooldownRemaining() {
        return attackCooldownRemaining;
    }

    /**
     * Returns the titan's horizontal position.
     *
     * @return horizontal center position in pixels
     */
    public double getX() {
        return xPos;
    }

    /**
     * Returns the titan's vertical position.
     *
     * @return vertical center position in pixels
     */
    public double getY() {
        return yPos;
    }
}
