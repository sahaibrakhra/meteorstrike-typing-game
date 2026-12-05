package meteorstrike.logic;

/**
 * The difficulty settings a player can choose.
 * 
 * issue #2
 *
 * @author Rayan Ghazal
 */
public enum Difficulty {
    /** The easiest setting, shown to players as "Easy". Scores 0.75x points. */
    NORMAL(0.75),
    /** The middle setting, shown to players as "Normal". Scores 1.0x points. */
    MEDIUM(1.0),
    /** The hardest setting. Scores 1.5x points. */
    HARDCORE(1.5);

    /** What asteroid points are multiplied by on this setting. */
    private final double pointMultiplier;

    /**
     * Creates a difficulty setting.
     *
     * @param pointMultiplier what asteroid points are multiplied by
     */
    Difficulty(double pointMultiplier) {
        this.pointMultiplier = pointMultiplier;
    }

    /**
     * Returns what asteroid points are multiplied by on this setting.
     *
     * @return 0.75 on Easy, 1.0 on Normal, 1.5 on Hardcore
     */
    public double getPointMultiplier() {
        return pointMultiplier;
    }
}
