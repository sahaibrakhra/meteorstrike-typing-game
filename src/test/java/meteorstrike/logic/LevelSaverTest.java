package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for LevelSaver.java. Each test saves into a new temporary
 * folder so real save data is never touched.
 *
 * <p>Some of these tests were suggested, but not implemented, by Claude.</p>
 *
 * @author Ettore Woods
 */
public class LevelSaverTest {

    /** The test player's username. */
    private static final String USER = "pilot";
    /** The test player's password, which follows the password rules. */
    private static final String PASS = "typ!ng#1";

    /** A temporary folder that JUnit creates and deletes for each test. */
    @TempDir
    Path tempDir;

    /** The repository the saver writes to. */
    private JsonDataRepository repo;
    /** The account manager holding the logged in test player. */
    private AccountManager manager;
    /** The saver under test. */
    private LevelSaver saver;

    /** Creates and logs in a test player in a fresh folder before each test. */
    @BeforeEach
    public void setUp() {
        repo = new JsonDataRepository(tempDir.toString());
        manager = new AccountManager(repo);
        assertTrue(manager.createAccount(USER, PASS));
        assertTrue(manager.login(USER, PASS));
        saver = new LevelSaver(manager, repo);
    }

    /**
     * A summary with the given score and 60 seconds of play.
     *
     * @param score the score
     * @return the summary
     */
    private LevelSummary summary(int score) {
        return new LevelSummary(score, 10, 2, 40.0, 90.0, 60.0);
    }

    /** Clearing the current level unlocks the next one and saves it to disk. */
    @Test
    public void clearingLevelUnlocksNextAndSaves() {
        assertTrue(saver.saveLevelResult(1, summary(500), true, 0, false));
        Progress saved = repo.loadAccount(USER).getProgress();
        assertEquals(2, saved.getCurrentLevel());
        assertTrue(saved.getCompletedLevels().contains(1));
        assertEquals(500, saved.getHighScore(1));
    }

    /** Losing a level saves stats and best score but does not unlock anything. */
    @Test
    public void losingLevelDoesNotUnlock() {
        assertTrue(saver.saveLevelResult(1, summary(300), false, 0, false));
        Account saved = repo.loadAccount(USER);
        assertEquals(1, saved.getProgress().getCurrentLevel());
        assertTrue(saved.getProgress().getCompletedLevels().isEmpty());
        assertEquals(300, saved.getProgress().getHighScore(1));
        assertEquals(60, saved.getStatistics().getTimePlayed());
    }

    /** Replaying an earlier level does not move the player's current level. */
    @Test
    public void replayingEarlierLevelKeepsCurrentLevel() {
        saver.saveLevelResult(1, summary(100), true, 0, false);
        saver.saveLevelResult(2, summary(100), true, 0, false);
        saver.saveLevelResult(1, summary(200), true, 0, false);
        assertEquals(3, repo.loadAccount(USER).getProgress().getCurrentLevel());
    }

    /** Clearing the last level marks it complete without going past it. */
    @Test
    public void lastLevelDoesNotGoPastMax() {
        Progress progress = manager.getCurrentAccount().getProgress();
        while (progress.getCurrentLevel() < Level.MAX_LEVEL) {
            progress.unlockNextLevel();
        }
        saver.saveLevelResult(Level.MAX_LEVEL, summary(900), true, 0, true);
        Progress saved = repo.loadAccount(USER).getProgress();
        assertEquals(Level.MAX_LEVEL, saved.getCurrentLevel());
        assertTrue(saved.getCompletedLevels().contains(Level.MAX_LEVEL));
    }

    /** Statistics get the session, power-ups and boss win. */
    @Test
    public void statisticsAreUpdated() {
        saver.saveLevelResult(5, summary(900), true, 3, true);
        Statistics stats = repo.loadAccount(USER).getStatistics();
        assertEquals(40.0, stats.getPeakWpm(), 0.001);
        assertEquals(2, stats.getErrorCount());
        assertEquals(10, stats.getWordsTyped());
        assertEquals(3, stats.getBoostersUsed());
        assertEquals(1, stats.getBossesDefeated());
        assertEquals(5, stats.getHighestLevel());
    }

    /** A new personal best goes on the high score table; a worse score does not. */
    @Test
    public void onlyPersonalBestsGoOnHighScoreTable() {
        saver.saveLevelResult(1, summary(500), true, 0, false);
        saver.saveLevelResult(1, summary(200), true, 0, false);
        List<HighScoreEntry> top = repo.loadHighScores().getTopTen("1");
        assertEquals(1, top.size());
        assertEquals(USER, top.get(0).getUsername());
        assertEquals(500, top.get(0).getScore());
        saver.saveLevelResult(1, summary(700), true, 0, false);
        assertEquals(700, repo.loadHighScores().getTopTen("1").get(0).getScore());
    }

    /**
     * Regression: after a parent resets the high scores, a new score must
     * show up on the table even if it is lower than the player's old
     * personal best (the old best is no longer on the table).
     */
    @Test
    public void scoreShowsAfterParentResetsHighScores() {
        saver.saveLevelResult(1, summary(500), true, 0, false);
        manager.setupParentalPassword("teacher123");
        assertTrue(manager.loginParent("teacher123"));
        manager.resetGlobalHighScores();
        manager.logoutParent();
        assertTrue(repo.loadHighScores().getTopTen("1").isEmpty());

        assertTrue(saver.saveLevelResult(1, summary(200), true, 0, false));
        List<HighScoreEntry> top = repo.loadHighScores().getTopTen("1");
        assertEquals(1, top.size());
        assertEquals(USER, top.get(0).getUsername());
        assertEquals(200, top.get(0).getScore());
        // the personal best on the level select screen is kept
        assertEquals(500, repo.loadAccount(USER).getProgress().getHighScore(1));
    }

    /** The tutorial saves nothing. */
    @Test
    public void tutorialSavesNothing() {
        assertFalse(saver.saveLevelResult(Level.TUTORIAL_LEVEL, summary(500), true, 0, false));
        assertEquals(0, repo.loadAccount(USER).getStatistics().getTimePlayed());
        assertTrue(repo.loadHighScores().getTopTen("0").isEmpty());
    }

    /** Saving with nobody logged in is an error. */
    @Test
    public void needsLoggedInPlayer() {
        manager.logout();
        assertThrows(IllegalStateException.class,
                () -> saver.saveLevelResult(1, summary(100), true, 0, false));
    }

    /** A level that is still running cannot be saved. */
    @Test
    public void runningLevelCannotBeSaved() {
        WordBank bank = new WordBank();
        bank.loadBank("/words/test_words.txt");
        GameLoop loop = new GameLoop(new Level(1), Difficulty.NORMAL, bank, new Planet(3),
                800, 500, new Random(1));
        assertThrows(IllegalStateException.class, () -> saver.saveLevelResult(loop));
    }

    /** A real game loop that ends in Game Over saves its results. */
    @Test
    public void savesFromGameLoop() {
        WordBank bank = new WordBank();
        bank.loadBank("/words/test_words.txt");
        GameLoop loop = new GameLoop(new Level(1), Difficulty.NORMAL, bank, new Planet(1),
                800, 500, new Random(1));
        for (int i = 0; i < 1000 && loop.getState() == GameState.PLAYING; i++) {
            loop.tick(0.1);
        }
        assertEquals(GameState.GAME_OVER, loop.getState());
        assertTrue(saver.saveLevelResult(loop));
        assertTrue(repo.loadAccount(USER).getStatistics().getTimePlayed() > 0);
    }
}
