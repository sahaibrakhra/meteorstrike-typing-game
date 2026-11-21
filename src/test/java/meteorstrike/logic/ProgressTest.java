package meteorstrike.logic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

/**
 * Unit tests for the Progress class.
 *
 * issue #2
 * @author Rayan Ghazal
 */
public class ProgressTest {

    /**
     * Checks the starting values for a new player.
     */
    @Test
    public void newProgressHasDefaults() {
        Progress progress = new Progress();
        assertEquals(Difficulty.NORMAL, progress.getDifficulty());
        assertEquals(1, progress.getCurrentLevel());
        assertTrue(progress.getCompletedLevels().isEmpty());
        assertTrue(progress.getSettings().isSoundEnabled());
        assertTrue(progress.getSettings().isMusicEnabled());
    }

    /**
     * Checks that unlocking marks the level complete and moves to the next.
     */
    @Test
    public void unlockNextLevelMovesForward() {
        Progress progress = new Progress();
        progress.unlockNextLevel();
        assertEquals(2, progress.getCurrentLevel());
        assertEquals(List.of(1), progress.getCompletedLevels());
    }

    /**
     * Checks that a higher score replaces the old best.
     */
    @Test
    public void addHighScoreKeepsHigherScore() {
        Progress progress = new Progress();
        progress.addHighScore(1, 500);
        progress.addHighScore(1, 800);
        assertEquals(800, progress.getHighScore(1));
    }

    /**
     * Checks that a lower score does not replace the old best.
     */
    @Test
    public void addHighScoreIgnoresLowerScore() {
        Progress progress = new Progress();
        progress.addHighScore(1, 800);
        progress.addHighScore(1, 500);
        assertEquals(800, progress.getHighScore(1));
    }

    /**
     * Checks that a level with no score returns 0.
     */
    @Test
    public void getHighScoreIsZeroForUnplayedLevel() {
        Progress progress = new Progress();
        assertEquals(0, progress.getHighScore(5));
    }

    /**
     * Checks that the difficulty can be changed.
     */
    @Test
    public void setDifficultyChangesDifficulty() {
        Progress progress = new Progress();
        progress.setDifficulty(Difficulty.HARDCORE);
        assertEquals(Difficulty.HARDCORE, progress.getDifficulty());
    }

    /**
     * Checks that the example progress.json from the design doc loads
     * correctly.
     */
    @Test
    public void loadsExampleJsonFromDesignDoc() {
        String json = """
            {
              "difficulty": "NORMAL",
              "currentLevel": 4,
              "completedLevels": [1, 2, 3],
              "levelHighScores": { "1": 1250, "2": 1580, "3": 990 },
              "settings": { "soundEnabled": true, "musicEnabled": false }
            }
            """;
        Progress progress = new Gson().fromJson(json, Progress.class);
        assertEquals(Difficulty.NORMAL, progress.getDifficulty());
        assertEquals(4, progress.getCurrentLevel());
        assertEquals(List.of(1, 2, 3), progress.getCompletedLevels());
        assertEquals(1580, progress.getHighScore(2));
        assertFalse(progress.getSettings().isMusicEnabled());
    }
}