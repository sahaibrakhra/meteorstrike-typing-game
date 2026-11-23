package meteorstrike.logic;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for the JsonDataRepository class. Each test uses a new
 * temporary folder so real save data is never touched.
 *
 * issue #3
 * @author Rayan Ghazal
 */
public class JsonDataRepositoryTest {

    /** A temporary folder that JUnit creates and deletes for each test */
    @TempDir
    Path tempDir;

    /** The repository being tested */
    private JsonDataRepository repo;

    /**
     * Creates a new repository in the temporary folder before each test.
     */
    @BeforeEach
    public void setUp() {
        repo = new JsonDataRepository(tempDir.toString());
    }

    /**
     * Creates an account with some progress and statistics for testing.
     *
     * @param username the username for the account
     * @return the test account
     */
    private Account makeAccount(String username) {
        Credentials creds = new Credentials(username, "typing123");
        Progress progress = new Progress();
        progress.unlockNextLevel();
        progress.addHighScore(1, 1250);
        Statistics stats = new Statistics();
        stats.recordSession(1, 42.5, 94.0, 3, 60, 90);
        return new Account(creds, progress, stats);
    }

    /**
     * Checks that the constructor creates the players folder.
     */
    @Test
    public void constructorCreatesPlayersFolder() {
        assertTrue(Files.isDirectory(tempDir.resolve("players")));
    }

    /**
     * Checks that a saved account loads back with the same data.
     */
    @Test
    public void saveThenLoadAccount() {
        repo.saveAccount(makeAccount("turtle"));
        Account loaded = repo.loadAccount("turtle");
        assertNotNull(loaded);
        assertEquals("turtle", loaded.getCredentials().getUsername());
        assertTrue(loaded.getCredentials().verifyPassword("typing123"));
        assertEquals(2, loaded.getProgress().getCurrentLevel());
        assertEquals(1250, loaded.getProgress().getHighScore(1));
        assertEquals(42.5, loaded.getStatistics().getAverageWpm());
    }

    /**
     * Checks that saving creates the three files in the account's folder.
     */
    @Test
    public void saveCreatesThreeFiles() {
        repo.saveAccount(makeAccount("turtle"));
        Path folder = tempDir.resolve("players").resolve("turtle");
        assertTrue(Files.exists(folder.resolve("credentials.json")));
        assertTrue(Files.exists(folder.resolve("progress.json")));
        assertTrue(Files.exists(folder.resolve("statistics.json")));
    }

    /**
     * Checks that saving again replaces the old save.
     */
    @Test
    public void saveAgainOverwrites() {
        Account account = makeAccount("turtle");
        repo.saveAccount(account);
        account.getCredentials().setPassword("newpass");
        repo.saveAccount(account);
        assertTrue(repo.loadAccount("turtle").getCredentials().verifyPassword("newpass"));
    }

    /**
     * Checks that loading an account that does not exist returns null.
     */
    @Test
    public void loadMissingAccountReturnsNull() {
        assertNull(repo.loadAccount("nobody"));
    }

    /**
     * Checks that accountExists is only true after saving.
     */
    @Test
    public void accountExistsAfterSave() {
        assertFalse(repo.accountExists("turtle"));
        repo.saveAccount(makeAccount("turtle"));
        assertTrue(repo.accountExists("turtle"));
    }

    /**
     * Checks that every saved username is listed in order.
     */
    @Test
    public void getAllUsernamesListsSavedAccounts() {
        repo.saveAccount(makeAccount("zed"));
        repo.saveAccount(makeAccount("amy"));
        assertEquals(List.of("amy", "zed"), repo.getAllUsernames());
    }

    /**
     * Checks that two accounts are saved separately (NFR-24).
     */
    @Test
    public void accountsAreSeparate() {
        repo.saveAccount(makeAccount("amy"));
        Account zed = makeAccount("zed");
        zed.getProgress().addHighScore(1, 9999);
        repo.saveAccount(zed);
        assertEquals(1250, repo.loadAccount("amy").getProgress().getHighScore(1));
    }

    /**
     * Checks that unsafe usernames are rejected (NFR-14).
     */
    @Test
    public void unsafeUsernameRejected() {
        assertThrows(IllegalArgumentException.class, () -> repo.loadAccount("../hack"));
        assertThrows(IllegalArgumentException.class, () -> repo.accountExists("a/b"));
        assertThrows(IllegalArgumentException.class, () -> repo.loadAccount(""));
    }

    /**
     * Checks that loading high scores with no file gives an empty board.
     */
    @Test
    public void loadHighScoresWithNoFileIsEmpty() {
        assertTrue(repo.loadHighScores().getTopTen("1").isEmpty());
    }

    /**
     * Checks that saved high scores load back correctly.
     */
    @Test
    public void saveThenLoadHighScores() {
        HighScoreBoard board = new HighScoreBoard();
        board.addScore("1", new HighScoreEntry("turtle", 1250));
        board.addDefaultScore("1", new HighScoreEntry("dev", 1000));
        repo.saveHighScores(board);
        HighScoreBoard loaded = repo.loadHighScores();
        assertEquals("turtle", loaded.getTopTen("1").get(0).getUsername());
        loaded.resetToDefaults();
        assertEquals("dev", loaded.getTopTen("1").get(0).getUsername());
    }

    /**
     * Checks that loading settings with no file has no parental password.
     */
    @Test
    public void loadSettingsWithNoFileHasNoPassword() {
        assertFalse(repo.loadSettings().isParentalPasswordSet());
    }

    /**
     * Checks that saved settings load back correctly.
     */
    @Test
    public void saveThenLoadSettings() {
        GlobalSettings settings = new GlobalSettings();
        settings.updateParentalPassword("teacher123");
        repo.saveSettings(settings);
        assertTrue(repo.loadSettings().verifyParent("teacher123"));
    }
}