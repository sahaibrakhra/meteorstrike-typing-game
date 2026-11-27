package meteorstrike.logic;

/**
 * An immutable snapshot of how a level attempt went, shown on the Game Over
 * and level complete screens.
 *
 * <p>Parts of this file were generated with Claude (Anthropic).</p>
 *
 * @param score              the final score
 * @param asteroidsDestroyed the number of asteroids destroyed
 * @param errorCount         the number of incorrect keystrokes
 * @param wpm                the words per minute over the attempt
 * @param accuracy           the percentage of keystrokes that were correct, 0 to 100
 * @param secondsPlayed      the time spent in the level, in seconds
 * @author Ettore Woods
 */
public record LevelSummary(int score, int asteroidsDestroyed, int errorCount,
    double wpm, double accuracy, double secondsPlayed) {

}