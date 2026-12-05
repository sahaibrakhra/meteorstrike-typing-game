package meteorstrike.logic;

/**
 * Tracks the score, typing speed and errors for one level attempt (issue #8).
 * The game engine feeds it events (asteroid destroyed, correct or incorrect
 * keystroke, time passing) and reads back the live values for the status bar.
 * When the level ends, {@link #createSummary()} produces the final results.
 *
 * <p>This class has no JavaFX dependencies. Lifetime statistics are handled
 * separately by {@code Statistics}.</p>
 *
 * <p>Some functionality in this file were suggested by Claude but NOT implemented by Claude.</p>
 *
 * @author Ettore Woods
 */
public class Score {

    /** Points lost for each incorrect keystroke (FR 12). */
    public static final int INCORRECT_KEYSTROKE_PENALTY = 5;

    /** The standard typing convention: one "word" is five characters. */
    private static final double CHARACTERS_PER_WORD = 5.0;

    /** WPM is reported as 0 until this many seconds pass, to avoid huge early spikes. */
    private static final double MIN_SECONDS_FOR_WPM = 1.0;

    /** What asteroid points are multiplied by, from the difficulty. */
    private final double pointMultiplier;

    /** The current score. Never negative. */
    private int currentScore;

    /** The number of asteroids destroyed this attempt. */
    private int asteroidsDestroyed;

    /** The number of correct keystrokes this attempt. */
    private int correctKeystrokes;

    /** The number of incorrect keystrokes this attempt. */
    private int incorrectKeystrokes;

    /** The time spent actively playing, in seconds. */
    private double elapsedSeconds;

    /**
     * Creates a score that awards each asteroid's full points.
     */
    public Score() {
        this(1.0);
    }

    /**
     * Creates a score whose asteroid points are multiplied by the given
     * amount, such as a difficulty's point multiplier. The wrong-key penalty
     * is not multiplied.
     *
     * @param pointMultiplier what asteroid points are multiplied by
     * @throws IllegalArgumentException if pointMultiplier is not positive
     */
    public Score(double pointMultiplier) {
        if (!(pointMultiplier > 0)) {
            throw new IllegalArgumentException("pointMultiplier must be positive");
        }
        this.pointMultiplier = pointMultiplier;
    }

    /**
     * Returns the points a destroyed asteroid of this size is worth here,
     * after the multiplier, rounded to the nearest whole point.
     *
     * @param size the asteroid's size
     * @return the points awarded
     * @throws IllegalArgumentException if size is null
     */
    public int pointsFor(AsteroidSize size) {
        if (size == null) {
            throw new IllegalArgumentException("size must not be null");
        }
        return (int) Math.round(size.getPoints() * pointMultiplier);
    }

    /**
     * Awards points for a destroyed asteroid based on its size (FR 80-82),
     * times the point multiplier.
     *
     * @param size the size of the destroyed asteroid
     * @throws IllegalArgumentException if size is null
     */
    public void addDestroyedAsteroid(AsteroidSize size) {
        if (size == null) {
            throw new IllegalArgumentException("size must not be null");
        }
        currentScore += pointsFor(size);
        asteroidsDestroyed++;
    }

    /**
     * Records one correct keystroke.
     */
    public void recordCorrectKeystroke() {
        correctKeystrokes++;
    }

    /**
     * Records one incorrect keystroke and deducts the penalty from the score.
     * The score will not go below zero.
     */
    public void recordIncorrectKeystroke() {
        incorrectKeystrokes++;
        currentScore = Math.max(0, currentScore - INCORRECT_KEYSTROKE_PENALTY);
    }

    /**
     * Adds elapsed play time. The engine should call this only while the game
     * is in the PLAYING state, so paused time is not counted.
     *
     * @param deltaSeconds the time since the last tick, in seconds
     * @throws IllegalArgumentException if deltaSeconds is negative
     */
    public void update(double deltaSeconds) {
        if (deltaSeconds < 0) {
            throw new IllegalArgumentException("deltaSeconds must not be negative");
        }
        elapsedSeconds += deltaSeconds;
    }

    /**
     * Calculates live words per minute. Every five correct characters count
     * as one word.
     *
     * @return the current WPM, or 0 if less than one second has passed
     */
    public double getWpm() {
        if (elapsedSeconds < MIN_SECONDS_FOR_WPM) {
            return 0.0;
        }
        double minutes = elapsedSeconds / 60.0;
        return (correctKeystrokes / CHARACTERS_PER_WORD) / minutes;
    }

    /**
     * Calculates accuracy as correct keystrokes divided by total keystrokes
     * (FR 108).
     *
     * @return a percentage from 0 to 100, or 100 if nothing has been typed yet
     */
    public double getAccuracy() {
        int total = correctKeystrokes + incorrectKeystrokes;
        if (total == 0) {
            return 100.0;
        }
        return (double) correctKeystrokes / total * 100.0;
    }

    /**
     * Returns the current score.
     *
     * @return the score
     */
    public int getCurrentScore() {
        return currentScore;
    }

    /**
     * Returns the number of asteroids destroyed.
     *
     * @return the count
     */
    public int getAsteroidsDestroyed() {
        return asteroidsDestroyed;
    }

    /**
     * Returns the number of incorrect keystrokes (FR 106).
     *
     * @return the error count
     */
    public int getErrorCount() {
        return incorrectKeystrokes;
    }

    /**
     * Returns the time spent playing.
     *
     * @return the elapsed time in seconds
     */
    public double getElapsedSeconds() {
        return elapsedSeconds;
    }

    /**
     * Builds an immutable summary of this attempt for the end-of-level screen.
     *
     * @return the summary of the current values
     */
    public LevelSummary createSummary() {
        return new LevelSummary(currentScore, asteroidsDestroyed, incorrectKeystrokes,
                getWpm(), getAccuracy(), elapsedSeconds);
    }

    /**
     * Clears everything, for restarting a level.
     */
    public void reset() {
        currentScore = 0;
        asteroidsDestroyed = 0;
        correctKeystrokes = 0;
        incorrectKeystrokes = 0;
        elapsedSeconds = 0;
    }
}