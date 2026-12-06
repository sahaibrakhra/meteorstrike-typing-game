package meteorstrike.logic;

import java.util.HashMap;
import java.util.Map;

/**
 * The class stores a player's overall typing statistics. It is saved to
 * data/players/USERNAME/statistics.json
 *
 * issue #2
 * @author Rayan Ghazal
 */
public class Statistics {
    /** Average words per minute */
    private double averageWpm;

    /** Highest words per minute reached */
    private double peakWpm;

    /** Percentage of correct keystrokes */
    private double accuracy;

    /** Total incorrect keystrokes */
    private int errorCount;

    /** Total words typed */
    private int wordsTyped;

    /** Total time played, in seconds */
    private int timePlayed;

    /** Highest level reached */
    private int highestLevel;

    /** Number of bosses defeated */
    private int bossesDefeated;

    /** Number of asteroid boosters used */
    private int boostersUsed;

    /** Highest words per minute reached on each level (level number to WPM) */
    private Map<String, Double> levelPeakWpm;

    /**
     * Creates empty statistics for a new player.
     */
    public Statistics() {
        this.levelPeakWpm = new HashMap<>();
    }

    /**
     * Adds the results of one finished level to the player's statistics.
     * Average WPM and accuracy are weighted by time played, so longer
     * sessions count more.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param level the level that was played
     * @param wpm the words per minute for this session
     * @param sessionAccuracy the accuracy for this session, from 0 to 100
     * @param errors the incorrect keystrokes in this session
     * @param words the words typed in this session
     * @param time the length of this session, in seconds
     */
    public void recordSession(int level, double wpm, double sessionAccuracy,
                              int errors, int words, int time) {
        int newTotalTime = timePlayed + time;
        if (newTotalTime > 0) {
            averageWpm = (averageWpm * timePlayed + wpm * time) / newTotalTime;
            accuracy = (accuracy * timePlayed + sessionAccuracy * time) / newTotalTime;
        }
        timePlayed = newTotalTime;
        errorCount += errors;
        wordsTyped += words;

        if (wpm > peakWpm) {
            peakWpm = wpm;
        }
        if (level > highestLevel) {
            highestLevel = level;
        }

        String key = String.valueOf(level);
        double levelBest = levelPeakWpm.getOrDefault(key, 0.0);
        if (wpm > levelBest) {
            levelPeakWpm.put(key, wpm);
        }
    }

    /**
     * Adds one to the number of bosses defeated.
     */
    public void recordBossDefeated() {
        bossesDefeated++;
    }

    /**
     * Adds one to the number of boosters used.
     */
    public void recordBoosterUsed() {
        boostersUsed++;
    }

    /**
     * Resets all statistics back to zero.
     */
    public void reset() {
        averageWpm = 0;
        peakWpm = 0;
        accuracy = 0;
        errorCount = 0;
        wordsTyped = 0;
        timePlayed = 0;
        highestLevel = 0;
        bossesDefeated = 0;
        boostersUsed = 0;
        levelPeakWpm.clear();
    }

    /**
     * Gets the average words per minute.
     *
     * @return the average WPM
     */
    public double getAverageWpm() {
        return averageWpm;
    }

    /**
     * Gets the highest words per minute reached.
     *
     * @return the peak WPM
     */
    public double getPeakWpm() {
        return peakWpm;
    }

    /**
     * Gets the percentage of correct keystrokes.
     *
     * @return the accuracy, from 0 to 100
     */
    public double getAccuracy() {
        return accuracy;
    }

    /**
     * Gets the total incorrect keystrokes.
     *
     * @return the error count
     */
    public int getErrorCount() {
        return errorCount;
    }

    /**
     * Gets the total words typed.
     *
     * @return the words typed
     */
    public int getWordsTyped() {
        return wordsTyped;
    }

    /**
     * Gets the total time played.
     *
     * @return the time played, in seconds
     */
    public int getTimePlayed() {
        return timePlayed;
    }

    /**
     * Gets the highest level reached.
     *
     * @return the highest level
     */
    public int getHighestLevel() {
        return highestLevel;
    }

    /**
     * Gets the number of bosses defeated.
     *
     * @return the bosses defeated
     */
    public int getBossesDefeated() {
        return bossesDefeated;
    }

    /**
     * Gets the number of boosters used.
     *
     * @return the boosters used
     */
    public int getBoostersUsed() {
        return boostersUsed;
    }

    /**
     * Gets the highest words per minute reached on each level.
     *
     * @return a map of level number to peak WPM
     */
    public Map<String, Double> getLevelPeakWpm() {
        return levelPeakWpm;
    }
}