package meteorstrike.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The class stores the top 10 scores for each level, plus the default
 * developer scores that are restored when a parent resets the table.
 * It is saved to data/highscores.json
 *
 * issue #4
 * @author Rayan Ghazal
 */
public class HighScoreBoard {
    /** The most scores kept for each level */
    private static final int MAX_ENTRIES = 10;

    /** The top scores for each level (level number to list of entries) */
    private Map<String, List<HighScoreEntry>> levels;

    /** The default developer scores, in the same format as levels */
    private Map<String, List<HighScoreEntry>> defaults;

    /**
     * Creates an empty high score board.
     */
    public HighScoreBoard() {
        this.levels = new HashMap<>();
        this.defaults = new HashMap<>();
    }

    /**
     * Adds a score to a level. The list is kept sorted from highest to
     * lowest and only the top 10 are kept.
     *
     * @param level the level number
     * @param entry the score to add
     */
    public void addScore(String level, HighScoreEntry entry) {
        List<HighScoreEntry> levelList = levels.computeIfAbsent(level, k -> new ArrayList<>());
        levelList.add(entry);
        sortAndTrim(levelList);
    }

    /**
     * Adds a default developer score to a level.
     *
     * @param level the level number
     * @param entry the default score to add
     */
    public void addDefaultScore(String level, HighScoreEntry entry) {
        List<HighScoreEntry> defaultList = defaults.computeIfAbsent(level, k -> new ArrayList<>());
        defaultList.add(entry);
        sortAndTrim(defaultList);
    }

    /**
     * Gets the top scores for a level, from highest to lowest.
     *
     * @param level the level number
     * @return up to 10 entries, or an empty list if the level has no scores
     */
    public List<HighScoreEntry> getTopTen(String level) {
        return new ArrayList<>(levels.getOrDefault(level, new ArrayList<>()));
    }

    /**
     * Gets a player's best score that is currently on a level's table.
     *
     * @param level    the level number
     * @param username the player's username
     * @return the player's best score on the table, or 0 if they are not on it
     */
    public int getBestScore(String level, String username) {
        int best = 0;
        for (HighScoreEntry entry : levels.getOrDefault(level, new ArrayList<>())) {
            if (entry.getUsername().equals(username)) {
                best = Math.max(best, entry.getScore());
            }
        }
        return best;
    }

    /**
     * Replaces all scores with the default developer scores.
     */
    public void resetToDefaults() {
        levels.clear();
        for (Map.Entry<String, List<HighScoreEntry>> pair : defaults.entrySet()) {
            levels.put(pair.getKey(), new ArrayList<>(pair.getValue()));
        }
    }


    /**
     * Changes a player's name on every level's scores, used when a player
     * changes their username. Default scores are not changed.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param oldName the old username
     * @param newName the new username
     */
    public void renamePlayer(String oldName, String newName) {
        for (List<HighScoreEntry> levelList : levels.values()) {
            for (int i = 0; i < levelList.size(); i++) {
                HighScoreEntry entry = levelList.get(i);
                if (entry.getUsername().equals(oldName)) {
                    levelList.set(i, new HighScoreEntry(newName, entry.getScore()));
                }
            }
        }
    }

    /**
     * Sorts a list from highest to lowest score and removes anything
     * past the top 10.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param levelList the list to sort and trim
     */
    private void sortAndTrim(List<HighScoreEntry> levelList) {
        levelList.sort(Comparator.comparingInt(HighScoreEntry::getScore).reversed());
        while (levelList.size() > MAX_ENTRIES) {
            levelList.remove(levelList.size() - 1);
        }
    }
}
