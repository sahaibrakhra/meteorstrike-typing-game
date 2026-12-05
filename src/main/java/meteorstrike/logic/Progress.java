package meteorstrike.logic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The class stores a player's difficulty, level progress, best score on each
 * level, and personal settings. It is saved to
 * data/players/USERNAME/progress.json
 *
 * issue #2
 * @author Rayan Ghazal
 */
public class Progress {
    /** The player's chosen difficulty */
    private Difficulty difficulty;

    /** The level the player is currently on */
    private int currentLevel;

    /** The levels the player has completed */
    private List<Integer> completedLevels;

    /** The player's best score on each level (level number to score) */
    private Map<String, Integer> levelHighScores;

    /** The player's personal sound and music settings */
    private Settings settings;

    /**
     * Creates progress for a new player. Starts on NORMAL difficulty and
     * level 1, with no completed levels or high scores.
     */
    public Progress() {
        this.difficulty = Difficulty.NORMAL;
        this.currentLevel = 1;
        this.completedLevels = new ArrayList<>();
        this.levelHighScores = new HashMap<>();
        this.settings = new Settings();
    }

    /**
     * Marks the current level as completed and moves the player to the
     * next level.
     */
    public void unlockNextLevel() {
        if (!completedLevels.contains(currentLevel)) {
            completedLevels.add(currentLevel);
        }
        currentLevel++;
    }

    /**
     * Saves a score for a level if it is higher than the player's
     * current best on that level.
     *
     * @param level the level number
     * @param score the score earned
     */
    public void addHighScore(int level, int score) {
        String key = String.valueOf(level);
        int best = levelHighScores.getOrDefault(key, 0);
        if (score > best) {
            levelHighScores.put(key, score);
        }
    }

    /**
     * Gets the player's best score on a level.
     *
     * @param level the level number
     * @return the best score, or 0 if the level has no score yet
     */
    public int getHighScore(int level) {
        return levelHighScores.getOrDefault(String.valueOf(level), 0);
    }

    /**
     * Clears the player's best score on every level. Level progress,
     * difficulty, and settings are kept.
     */
    public void clearHighScores() {
        levelHighScores.clear();
    }

    /**
     * Gets the player's difficulty.
     *
     * @return the difficulty
     */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /**
     * Changes the player's difficulty.
     *
     * @param newDifficulty the new difficulty
     */
    public void setDifficulty(Difficulty newDifficulty) {
        this.difficulty = newDifficulty;
    }

    /**
     * Gets the level the player is currently on.
     *
     * @return the current level
     */
    public int getCurrentLevel() {
        return currentLevel;
    }

    /**
     * Gets the levels the player has completed.
     *
     * @return the list of completed level numbers
     */
    public List<Integer> getCompletedLevels() {
        return completedLevels;
    }

    /**
     * Gets the player's personal settings.
     *
     * @return the settings
     */
    public Settings getSettings() {
        return settings;
    }

    /**
     * The player's personal sound and music settings, saved inside
     * progress.json under "settings".
     */
    public static class Settings {
        /** Whether sound effects are on */
        private boolean soundEnabled = true;

        /** Whether background music is on */
        private boolean musicEnabled = true;

        /** Creates settings with sound effects and music on. */
        public Settings() {}

        /**
         * Checks if sound effects are on.
         *
         * @return true if sound effects are on
         */
        public boolean isSoundEnabled() {
            return soundEnabled;
        }

        /**
         * Turns sound effects on or off.
         *
         * @param enabled true to turn them on
         */
        public void setSoundEnabled(boolean enabled) {
            this.soundEnabled = enabled;
        }

        /**
         * Checks if background music is on.
         *
         * @return true if music is on
         */
        public boolean isMusicEnabled() {
            return musicEnabled;
        }

        /**
         * Turns background music on or off.
         *
         * @param enabled true to turn it on
         */
        public void setMusicEnabled(boolean enabled) {
            this.musicEnabled = enabled;
        }
    }
}