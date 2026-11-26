package meteorstrike.logic;

/**
 *  issue #8.
 *
 * @author Ettore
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
}