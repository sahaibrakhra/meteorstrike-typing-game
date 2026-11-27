package meteorstrike.logic;

/**
 * The power-ups a player can use. Keys: 1 = SLOW_TIME, 2 = GRAPESHOT, 3 = MEGA_BLAST.
 *
 * @author Mayar Al Jawhary
 * @author Ettore 
 */

public enum PowerUp {
    /** A generic asteroid that grants nothing. */
    NONE("None", "#BDBDBD", 0.0, 0.0, 1.0, true, true),

    /** Slows every asteroid for 5 seconds (FR 9). Normal levels only (FR 14). */
    SLOW_TIME("Slow Time", "#3FA9F5", 5.0, 0.0, 0.4, true, false),

    /** Destroys every asteroid on screen (FR 9), so its radius is unlimited. */
    MEGA_BLAST("Mega Blast", "#FFC107", 0.0, Double.POSITIVE_INFINITY, 1.0, true, true),

    /** Redirects nearby asteroids to the boss (FR 14). Boss levels only. */
    GRAPESHOT("Grapeshot", "#B24BF3", 0.0, 250.0, 1.0, false, true);

    /** The name shown to the player. */
    private final String displayName;

    /** The asteroid's colour as a hex string, such as "#FFC107". */
    private final String colorHex;

    /** How long the effect lasts in seconds, or 0 if it is instant. */
    private final double durationSeconds;

    /** The area of effect in pixels, or 0 if it has none. */
    private final double radius;

    /** The multiplier applied to asteroid speed while active (1.0 means no change). */
    private final double speedFactor;

    /** Whether this can appear on normal levels. */
    private final boolean normalLevels;

    /** Whether this can appear during boss levels. */
    private final boolean bossLevels;

    /**
     * Creates a powerup constant.
     *
     * @param displayName      the name shown to the player
     * @param colorHex         the asteroid colour as a hex string
     * @param durationSeconds  the effect length in seconds, or 0 if instant
     * @param radius           the area of effect in pixels, or 0 if none
     * @param speedFactor      the speed multiplier while active
     * @param normalLevels     true if it can spawn on normal levels
     * @param bossLevels       true if it can spawn on boss levels
     */
    PowerUp(String displayName, String colorHex, double durationSeconds, double radius,
            double speedFactor, boolean normalLevels, boolean bossLevels) {
        this.displayName = displayName;
        this.colorHex = colorHex;
        this.durationSeconds = durationSeconds;
        this.radius = radius;
        this.speedFactor = speedFactor;
        this.normalLevels = normalLevels;
        this.bossLevels = bossLevels;
    }

    /**
     * Returns the name shown to the player.
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the asteroid colour.
     *
     * @return a hex colour string
     */
    public String getColorHex() {
        return colorHex;
    }

    /**
     * Returns how long the effect lasts.
     *
     * @return seconds, or 0 if the effect is instant
     */
    public double getDurationSeconds() {
        return durationSeconds;
    }

    /**
     * Returns the area of effect.
     *
     * @return the radius in pixels, 0 for none, or infinity for the whole screen
     */
    public double getRadius() {
        return radius;
    }

    /**
     * Returns the speed multiplier applied while active.
     *
     * @return 1.0 for no change, below 1.0 for slower
     */
    public double getSpeedFactor() {
        return speedFactor;
    }

    /**
     * Checks whether this effect lasts for a period of time.
     *
     * @return true if the duration is greater than zero
     */
    public boolean isTimed() {
        return durationSeconds > 0;
    }

    /**
     * Checks whether this effect reaches every asteroid on screen.
     *
     * @return true if the radius is unlimited
     */
    public boolean affectsWholeScreen() {
        return Double.isInfinite(radius);
    }

    /**
     * Checks whether this asteroid type may spawn on a given kind of level.
     *
     * @param bossLevel true for a boss level, false for a normal level
     * @return true if it is allowed to spawn there
     */
    public boolean canSpawnOn(boolean bossLevel) {
        return bossLevel ? bossLevels : normalLevels;
    }
}
