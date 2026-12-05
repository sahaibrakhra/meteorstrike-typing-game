package meteorstrike.logic;

/**
 * The size categories of an asteroid. Each size is worth a different number
 * of points (FR 80-82) and removes a different number of shield bars when it
 * hits the planet. An asteroid's size comes from its word's length, so
 * longer words are drawn bigger and score more: up to
 * {@value #SMALL_MAX_LETTERS} letters is small, up to
 * {@value #MEDIUM_MAX_LETTERS} is medium, and longer is big.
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

    /** The longest word, in letters, that a small asteroid carries. */
    public static final int SMALL_MAX_LETTERS = 5;

    /** The longest word, in letters, that a medium asteroid carries. */
    public static final int MEDIUM_MAX_LETTERS = 8;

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
     * Picks the size for an asteroid carrying a word: 1 to 5 letters is
     * small, 6 to 8 medium, and 9 or more big.
     *
     * @param word the asteroid's word
     * @return the matching size
     * @throws IllegalArgumentException if word is null
     */
    public static AsteroidSize forWord(String word) {
        if (word == null) {
            throw new IllegalArgumentException("word must not be null");
        }
        if (word.length() <= SMALL_MAX_LETTERS) {
            return SMALL;
        }
        return word.length() <= MEDIUM_MAX_LETTERS ? MEDIUM : BIG;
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