package meteorstrike.logic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

/**
 * Unit tests for the HighScoreBoard class.
 *
 * issue #4
 * @author Rayan Ghazal
 */
public class HighScoreBoardTest {

    /**
     * Checks that a level with no scores returns an empty list.
     */
    @Test
    public void emptyLevelReturnsEmptyList() {
        HighScoreBoard board = new HighScoreBoard();
        assertTrue(board.getTopTen("1").isEmpty());
    }

    /**
     * Checks that scores are sorted from highest to lowest.
     */
    @Test
    public void addScoreSortsHighestFirst() {
        HighScoreBoard board = new HighScoreBoard();
        board.addScore("1", new HighScoreEntry("a", 500));
        board.addScore("1", new HighScoreEntry("b", 900));
        board.addScore("1", new HighScoreEntry("c", 700));
        List<HighScoreEntry> top = board.getTopTen("1");
        assertEquals(900, top.get(0).getScore());
        assertEquals(700, top.get(1).getScore());
        assertEquals(500, top.get(2).getScore());
    }

    /**
     * Checks that only the top 10 scores are kept.
     */
    @Test
    public void keepsOnlyTopTen() {
        HighScoreBoard board = new HighScoreBoard();
        for (int i = 1; i <= 12; i++) {
            board.addScore("1", new HighScoreEntry("p" + i, i * 100));
        }
        List<HighScoreEntry> top = board.getTopTen("1");
        assertEquals(10, top.size());
        assertEquals(1200, top.get(0).getScore());
        assertEquals(300, top.get(9).getScore());
    }

    /**
     * Checks that scores on one level do not affect another level.
     */
    @Test
    public void levelsAreSeparate() {
        HighScoreBoard board = new HighScoreBoard();
        board.addScore("1", new HighScoreEntry("a", 500));
        assertTrue(board.getTopTen("2").isEmpty());
    }

    /**
     * Checks that reset replaces all scores with the defaults.
     */
    @Test
    public void resetToDefaultsReplacesScores() {
        HighScoreBoard board = new HighScoreBoard();
        board.addDefaultScore("1", new HighScoreEntry("dev", 1000));
        board.addScore("1", new HighScoreEntry("turtle", 1500));
        board.resetToDefaults();
        List<HighScoreEntry> top = board.getTopTen("1");
        assertEquals(1, top.size());
        assertEquals("dev", top.get(0).getUsername());
    }

    /**
     * Checks that new scores after a reset do not change the defaults.
     */
    @Test
    public void resetKeepsDefaultsUnchanged() {
        HighScoreBoard board = new HighScoreBoard();
        board.addDefaultScore("1", new HighScoreEntry("dev", 1000));
        board.resetToDefaults();
        board.addScore("1", new HighScoreEntry("turtle", 1500));
        board.resetToDefaults();
        assertEquals(1, board.getTopTen("1").size());
    }

    /**
     * Checks that changing the returned list does not change the board.
     */
    @Test
    public void getTopTenReturnsCopy() {
        HighScoreBoard board = new HighScoreBoard();
        board.addScore("1", new HighScoreEntry("a", 500));
        board.getTopTen("1").clear();
        assertEquals(1, board.getTopTen("1").size());
    }

    /**
     * Checks that the example highscores.json from the design doc loads
     * correctly.
     */
    @Test
    public void loadsExampleJsonFromDesignDoc() {
        String json = """
            {
              "levels": {
                "1": [
                  { "username": "turtle", "score": 1250 },
                  { "username": "dev", "score": 1000 }
                ]
              },
              "defaults": {
                "1": [
                  { "username": "dev", "score": 1000 }
                ]
              }
            }
            """;
        HighScoreBoard board = new Gson().fromJson(json, HighScoreBoard.class);
        assertEquals(2, board.getTopTen("1").size());
        assertEquals("turtle", board.getTopTen("1").get(0).getUsername());
        board.resetToDefaults();
        assertEquals(1, board.getTopTen("1").size());
    }

    /**
     * Checks that renaming a player changes their scores but not the
     * default scores.
     */
    @Test
    public void renamePlayerUpdatesScores() {
        HighScoreBoard board = new HighScoreBoard();
        board.addDefaultScore("1", new HighScoreEntry("turtle", 100));
        board.addScore("1", new HighScoreEntry("turtle", 1500));
        board.addScore("2", new HighScoreEntry("turtle", 800));
        board.renamePlayer("turtle", "rabbit");
        assertEquals("rabbit", board.getTopTen("1").get(0).getUsername());
        assertEquals("rabbit", board.getTopTen("2").get(0).getUsername());
        board.resetToDefaults();
        assertEquals("turtle", board.getTopTen("1").get(0).getUsername());
    }

    /**
     * Checks that a player's best on the table is found, and that it
     * goes back to 0 once a reset removes their scores.
     */
    @Test
    public void bestScoreComesFromTheTable() {
        HighScoreBoard board = new HighScoreBoard();
        board.addDefaultScore("1", new HighScoreEntry("dev", 1000));
        board.addScore("1", new HighScoreEntry("turtle", 300));
        board.addScore("1", new HighScoreEntry("turtle", 700));
        assertEquals(700, board.getBestScore("1", "turtle"));
        assertEquals(0, board.getBestScore("2", "turtle"));
        board.resetToDefaults();
        assertEquals(0, board.getBestScore("1", "turtle"));
        assertEquals(1000, board.getBestScore("1", "dev"));
    }
}
