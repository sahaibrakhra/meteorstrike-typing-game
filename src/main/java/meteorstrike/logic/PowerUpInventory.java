package meteorstrike.logic;

import java.util.EnumMap;
import java.util.Map;

/**
 * Tracks the power-ups the player holds (up to 3 of each) and which effects
 * are active. GameLoop.java uses it to apply Slow Time, Grapeshot and Mega Blast.
 *
 * @author Mayar Al Jawhary
 */
public class PowerUpInventory {
    /** The most charges of one power-up the player can hold. */
    public static final int MAX_CHARGES = 3;

    /** Charges held for each power-up; a missing entry means none. */
    private final Map<PowerUp, Integer> charges = new EnumMap<>(PowerUp.class);
    /** Seconds of Slow Time left, or 0 when it is not active. */
    private double slowTimeRemaining;

    /** Creates an empty inventory with no charges and nothing active. */
    public PowerUpInventory() {}

    /**
     * Adds one charge of a power-up, up to the maximum.
     *
     * @param powerUp the power-up collected
     * @return true if a charge was added
     */
    public boolean collect(PowerUp powerUp) {
        // Ignore NONE and null power-ups
        if (powerUp == null || powerUp == PowerUp.NONE) {
            return false;
        }

        // Add a charge for the given power-up, up to MAX_CHARGES
        int currentCount = getCount(powerUp);
        if (currentCount < MAX_CHARGES) {
            charges.put(powerUp, currentCount + 1);
            return true;
        }
        return false;
    }

    /**
     * Spends one charge of a power-up and starts its effect.
     *
     * @param powerUp the power-up to use
     * @return true if a charge was used, false if there were none
     */
    public boolean use(PowerUp powerUp) {
        // Check if the power-up is valid
        if (powerUp == null || powerUp == PowerUp.NONE) {
            return false;
        }

        // Check if there are charges available
        int currentCount = getCount(powerUp);
        if (currentCount <= 0) {
            return false;
        }

        // Spend a charge and start the effect
        charges.put(powerUp, currentCount - 1);

        // If the power-up is Slow Time, start its effect
        if (powerUp.isTimed()) {
            slowTimeRemaining = powerUp.getDurationSeconds();
        }

        return true;
    }

    /**
     * Returns how many charges of a power-up the player holds.
     *
     * @param powerUp the power-up to check
     * @return the number of charges (0 to 3)
     */
    public int getCount(PowerUp powerUp) {
        // Return the number of charges for the given power-up, defaulting to 0 if not present
        return charges.getOrDefault(powerUp, 0);
    }

    /**
     * Counts down active timed effects.
     *
     * @param deltaSeconds time since the last update, in seconds
     */
    public void update(double deltaSeconds) {
        // Decrease the remaining time for Slow Time, if active
        if (slowTimeRemaining > 0) {
            slowTimeRemaining -= deltaSeconds;
            if (slowTimeRemaining < 0) {
                slowTimeRemaining = 0;
            }
        }
    }

    /**
     * Returns how long Slow Time has left, for the HUD timer.
     *
     * @return seconds left, or 0 if Slow Time is not active
     */
    public double getSlowTimeRemaining() {
        return slowTimeRemaining;
    }

    /**
     * Returns whether Slow Time is currently active.
     *
     * @return true while Slow Time is running
     */
    public boolean isSlowTimeActive() {
        return slowTimeRemaining > 0;
    }

    /**
     * Returns the speed multiplier to apply to asteroids.
     *
     * @return the Slow Time factor while active, otherwise 1.0
     */
    public double getSpeedMultiplier() {
        return isSlowTimeActive() ? PowerUp.SLOW_TIME.getSpeedFactor() : 1.0;
    }

    /**
     * Maps a number key to its power-up.
     *
     * @param key the number key pressed (1, 2 or 3)
     * @return the matching power-up, or NONE for any other key
     */
    public static PowerUp forKey(int key) {
        switch (key) {
            case 1:
                return PowerUp.SLOW_TIME;
            case 2:
                return PowerUp.GRAPESHOT;
            case 3:
                return PowerUp.MEGA_BLAST;
            default:
                return PowerUp.NONE;
        }
    }

    /**
     * Ends Slow Time early. Charges are kept.
     */
    public void cancelSlowTime() {
        slowTimeRemaining = 0;
    }

    /**
     * Clears all charges and active effects, for restarting a level.
     */
    public void reset() {
        charges.clear();
        slowTimeRemaining = 0;
    }
}