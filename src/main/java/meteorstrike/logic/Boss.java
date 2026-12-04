package meteorstrike.logic;

// Import map for HEALTH_BY_DIFFICULTY
import java.util.Map;

/**
 * Represents the end-of-level boss (issue #12). A boss spawns on boss level (level 5)
 * after the player destroys the required threshold of asteroids, attacks the
 * planet on a fixed cooldown, and takes damage from redirected asteroids.
 *
 * <p>Screen coordinates follow the JavaFX convention: x grows to the right and
 * y grows downward. This class has no JavaFX dependencies.</p>
 *
 * @author Mayar Al Jawhary
 */
public class Boss {

    /** Default name of the Level 5 boss. */
    public static final String DEFAULT_NAME = "Mars Titan";

    /** Starting health points mapped by game difficulty. */
    public static final Map<Difficulty, Integer> HEALTH_BY_DIFFICULTY = Map.of(
            Difficulty.NORMAL, 40,
            Difficulty.MEDIUM, 55,
            Difficulty.HARDCORE, 70
    );

    /** Time in seconds between boss attacks on the planet. Tuned so the fight can be won at about 30 WPM. */
    public static final double DEFAULT_ATTACK_INTERVAL_SECONDS = 12.0;

    /** Default damage dealt to the planet per boss attack (one shield bar, like a big asteroid). */
    public static final int DEFAULT_ATTACK_DAMAGE = 1;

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
     * Creates a boss scaled to the given difficulty at the specified position.
     *
     * @param difficulty the active game difficulty
     * @param x          horizontal center position in pixels
     * @param y          vertical center position in pixels
     * @throws IllegalArgumentException if difficulty is null
     */
    public Boss(Difficulty difficulty, double x, double y) {
        this(DEFAULT_NAME, getStartingHealthFor(difficulty),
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
     * Returns the starting health defined for a given difficulty.
     *
     * @param difficulty the chosen difficulty
     * @return starting health points (40 Normal, 55 Medium, 70 Hardcore)
     * @throws IllegalArgumentException if difficulty is null or unmapped
     */
    public static int getStartingHealthFor(Difficulty difficulty) {
        if (difficulty == null || !HEALTH_BY_DIFFICULTY.containsKey(difficulty)) {
            throw new IllegalArgumentException("Unknown or null difficulty: " + difficulty);
        }
        return HEALTH_BY_DIFFICULTY.get(difficulty);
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

    /** @return the boss's display name */
    public String getName() {
        return name;
    }

    /** @return current health points remaining */
    public int getCurrentHealth() {
        return currentHealth;
    }

    /** @return maximum starting health points */
    public int getMaxHealth() {
        return maxHealth;
    }

    /** @return shield damage dealt per boss attack */
    public int getAttackDamage() {
        return attackDamage;
    }

    /** @return seconds remaining until the next attack */
    public double getAttackCooldownRemaining() {
        return attackCooldownRemaining;
    }

    /** @return horizontal center position in pixels */
    public double getX() {
        return xPos;
    }

    /** @return vertical center position in pixels */
    public double getY() {
        return yPos;
    }
}
