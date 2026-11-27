package meteorstrike.logic;

/**
 * The size categories of an asteroid. Each size is worth a different number
 * of points (FR 80-82) and removes a different number of shield bars when it
 * hits the planet.
 *
 * <p>Parts of this file were generated with Claude (Anthropic).</p>
 *
 * @author Ettore Woods
 */
public enum AsteroidSize {
    /** A small asteroid worth 10 points. */
    SMALL(10, 1),
    /** A medium asteroid worth 50 points. */
    MEDIUM(50, 1),
    /** A big asteroid worth 100 points. */
    BIG(100, 1);

    /** Points awarded for destroying this size. */
    private final int points;

    /** Shield bars removed when this size hits the planet. */
    private final int damage;

    /**
     * Creates a size constant.
     *
     * @param points the points awarded for destroying it
     * @param damage the shield bars removed if it hits the planet
     */
    AsteroidSize(int points, int damage) {
        this.points = points;
        this.damage = damage;
    }

    /**
     * Returns the points awarded for destroying this size.
     *
     * @return the point value
     */
    public int getPoints() {
        return points;
    }

    /**
     * Returns the shield damage this size deals to the planet.
     *
     * @return the number of shield bars removed
     */
    public int getDamage() {
        return damage;
    }
}