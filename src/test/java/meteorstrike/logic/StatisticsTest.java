package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the Statistics class.
 *
 * issue #2
 * @author Rayan Ghazal
 */
public class StatisticsTest {

    /**
     * Checks that new statistics start at zero.
     */
    @Test
    public void newStatisticsAreZero() {
        Statistics stats = new Statistics();
        assertEquals(0.0, stats.getAverageWpm());
        assertEquals(0, stats.getWordsTyped());
        assertEquals(0, stats.getTimePlayed());
        assertTrue(stats.getLevelPeakWpm().isEmpty());
    }

    /**
     * Checks that one session sets the totals and averages.
     */
    @Test
    public void firstSessionSetsValues() {
        Statistics stats = new Statistics();
        stats.recordSession(1, 40.0, 90.0, 5, 50, 60);
        assertEquals(40.0, stats.getAverageWpm());
        assertEquals(90.0, stats.getAccuracy());
        assertEquals(5, stats.getErrorCount());
        assertEquals(50, stats.getWordsTyped());
        assertEquals(60, stats.getTimePlayed());
        assertEquals(1, stats.getHighestLevel());
    }

    /**
     * Checks that the average WPM is weighted by time played.
     * 40 WPM for 60s and 60 WPM for 180s should average 55 WPM.
     */
    @Test
    public void averageWpmIsWeightedByTime() {
        Statistics stats = new Statistics();
        stats.recordSession(1, 40.0, 90.0, 0, 0, 60);
        stats.recordSession(2, 60.0, 90.0, 0, 0, 180);
        assertEquals(55.0, stats.getAverageWpm(), 0.001);
    }

    /**
     * Checks that peak WPM and per-level peak only go up.
     */
    @Test
    public void peakWpmKeepsHighest() {
        Statistics stats = new Statistics();
        stats.recordSession(1, 50.0, 90.0, 0, 0, 60);
        stats.recordSession(1, 30.0, 90.0, 0, 0, 60);
        assertEquals(50.0, stats.getPeakWpm());
        assertEquals(50.0, stats.getLevelPeakWpm().get("1"));
    }

    /**
     * Checks that a session with zero time does not break the averages.
     */
    @Test
    public void zeroTimeSessionDoesNotDivideByZero() {
        Statistics stats = new Statistics();
        stats.recordSession(1, 30.0, 90.0, 0, 0, 0);
        assertEquals(0.0, stats.getAverageWpm());
    }

    /**
     * Checks the boss and booster counters.
     */
    @Test
    public void bossAndBoosterCountersGoUp() {
        Statistics stats = new Statistics();
        stats.recordBossDefeated();
        stats.recordBoosterUsed();
        stats.recordBoosterUsed();
        assertEquals(1, stats.getBossesDefeated());
        assertEquals(2, stats.getBoostersUsed());
    }

    /**
     * Checks that reset clears everything.
     */
    @Test
    public void resetClearsEverything() {
        Statistics stats = new Statistics();
        stats.recordSession(3, 45.0, 95.0, 4, 80, 120);
        stats.recordBossDefeated();
        stats.reset();
        assertEquals(0.0, stats.getAverageWpm());
        assertEquals(0, stats.getHighestLevel());
        assertEquals(0, stats.getBossesDefeated());
        assertTrue(stats.getLevelPeakWpm().isEmpty());
    }
}