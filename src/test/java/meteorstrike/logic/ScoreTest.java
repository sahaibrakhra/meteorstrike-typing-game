package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Score}.
 *
 * <p>Some of these tests were suggested, but not implemented, by Claude.</p>
 *
 * @author Ettore Woods
 */
public class ScoreTest {

    /** A new score starts at zero with perfect accuracy. */
    @Test
    void startsEmpty() {
        Score s = new Score();
        assertEquals(0, s.getCurrentScore());
        assertEquals(0, s.getAsteroidsDestroyed());
        assertEquals(0, s.getErrorCount());
        assertEquals(0.0, s.getWpm(), 0.0001);
        assertEquals(100.0, s.getAccuracy(), 0.0001);
    }

    /** Points depend on asteroid size. */
    @Test
    void destroyingAsteroidsAwardsPoints() {
        Score s = new Score();
        s.addDestroyedAsteroid(AsteroidSize.SMALL);
        s.addDestroyedAsteroid(AsteroidSize.MEDIUM);
        s.addDestroyedAsteroid(AsteroidSize.BIG);
        assertEquals(160, s.getCurrentScore());
        assertEquals(3, s.getAsteroidsDestroyed());
    }

    /** A null size is rejected. */
    @Test
    void nullSizeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new Score().addDestroyedAsteroid(null));
    }

    /** Each incorrect keystroke costs 5 points and counts as an error. */
    @Test
    void incorrectKeystrokeDeductsPoints() {
        Score s = new Score();
        s.addDestroyedAsteroid(AsteroidSize.BIG);
        s.recordIncorrectKeystroke();
        s.recordIncorrectKeystroke();
        assertEquals(90, s.getCurrentScore());
        assertEquals(2, s.getErrorCount());
    }

    /** The score never goes below zero. */
    @Test
    void scoreDoesNotGoNegative() {
        Score s = new Score();
        s.recordIncorrectKeystroke();
        assertEquals(0, s.getCurrentScore());
        assertEquals(1, s.getErrorCount());
    }

    /** 50 correct characters in one minute is 10 words per minute. */
    @Test
    void wpmUsesFiveCharactersPerWord() {
        Score s = new Score();
        for (int i = 0; i < 50; i++) {
            s.recordCorrectKeystroke();
        }
        s.update(60.0);
        assertEquals(10.0, s.getWpm(), 0.0001);
    }

    /** WPM is 0 in the first moments to avoid absurd spikes. */
    @Test
    void wpmIsZeroBeforeOneSecond() {
        Score s = new Score();
        s.recordCorrectKeystroke();
        s.update(0.5);
        assertEquals(0.0, s.getWpm(), 0.0001);
    }

    /** Accuracy is correct divided by total. */
    @Test
    void accuracyIsPercentCorrect() {
        Score s = new Score();
        s.recordCorrectKeystroke();
        s.recordCorrectKeystroke();
        s.recordCorrectKeystroke();
        s.recordIncorrectKeystroke();
        assertEquals(75.0, s.getAccuracy(), 0.0001);
    }

    /** Negative time is rejected. */
    @Test
    void negativeTimeThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Score().update(-1));
    }

    /** The summary matches the live values. */
    @Test
    void summaryContainsFinalValues() {
        Score s = new Score();
        s.addDestroyedAsteroid(AsteroidSize.MEDIUM);
        for (int i = 0; i < 10; i++) {
            s.recordCorrectKeystroke();
        }
        s.recordIncorrectKeystroke();
        s.update(30.0);

        LevelSummary summary = s.createSummary();
        assertEquals(45, summary.score());
        assertEquals(1, summary.asteroidsDestroyed());
        assertEquals(1, summary.errorCount());
        assertEquals(4.0, summary.wpm(), 0.0001);
        assertEquals(30.0, summary.secondsPlayed(), 0.0001);
    }

    /** Reset returns everything to the starting state. */
    @Test
    void resetClearsEverything() {
        Score s = new Score();
        s.addDestroyedAsteroid(AsteroidSize.BIG);
        s.recordIncorrectKeystroke();
        s.update(10.0);
        s.reset();
        assertEquals(0, s.getCurrentScore());
        assertEquals(0, s.getErrorCount());
        assertEquals(0.0, s.getElapsedSeconds(), 0.0001);
    }
}