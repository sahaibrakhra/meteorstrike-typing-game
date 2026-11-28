package meteorstrike.logic;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for the AccountManager class. Each test saves into a new
 * temporary folder so real save data is never touched.
 *
 * issue #5
 * @author Rayan Ghazal
 */
public class AccountManagerTest {

    /** A temporary folder that JUnit creates and deletes for each test */
    @TempDir
    Path tempDir;

    /** The repository the manager saves to */
    private JsonDataRepository repo;

    /** The account manager being tested */
    private AccountManager manager;

    /**
     * Creates a new repository and manager before each test.
     */
    @BeforeEach
    public void setUp() {
        repo = new JsonDataRepository(tempDir.toString());
        manager = new AccountManager(repo);
    }

    /**
     * Sets a parental password and logs in as a parent.
     */
    private void becomeParent() {
        manager.setupParentalPassword("teacher123");
        manager.loginParent("teacher123");
    }

    /**
     * Checks that a new account can log in.
     */
    @Test
    public void createAccountThenLogin() {
        assertTrue(manager.createAccount("turtle", "typing123"));
        assertTrue(manager.login("turtle", "typing123"));
        assertEquals("turtle", manager.getCurrentAccount().getCredentials().getUsername());
    }

    /**
     * Checks that a taken username cannot be used again, in any case.
     */
    @Test
    public void createDuplicateUsernameFails() {
        manager.createAccount("turtle", "typing123");
        assertFalse(manager.createAccount("turtle", "other"));
        assertFalse(manager.createAccount("Turtle", "other"));
    }

    /**
     * Checks that invalid usernames are rejected without crashing.
     */
    @Test
    public void createInvalidUsernameFails() {
        assertFalse(manager.createAccount("a:b", "typing123"));
        assertFalse(manager.createAccount("", "typing123"));
    }

    /**
     * Checks that an empty password is rejected.
     */
    @Test
    public void createEmptyPasswordFails() {
        assertFalse(manager.createAccount("turtle", ""));
    }

    /**
     * Checks that a wrong password does not log in.
     */
    @Test
    public void loginWrongPasswordFails() {
        manager.createAccount("turtle", "typing123");
        assertFalse(manager.login("turtle", "wrong"));
        assertNull(manager.getCurrentAccount());
    }

    /**
     * Checks that missing or invalid usernames do not log in or crash.
     */
    @Test
    public void loginMissingAccountFails() {
        assertFalse(manager.login("nobody", "typing123"));
        assertFalse(manager.login("a:b", "typing123"));
    }

    /**
     * Checks that the parental password works as a login override.
     */
    @Test
    public void parentalPasswordLogsIntoAnyAccount() {
        manager.createAccount("turtle", "typing123");
        manager.setupParentalPassword("teacher123");
        assertTrue(manager.login("turtle", "teacher123"));
    }

    /**
     * Checks that once a parental password exists, only a parent can
     * create accounts.
     */
    @Test
    public void createNeedsParentOnceParentalPasswordSet() {
        manager.setupParentalPassword("teacher123");
        assertFalse(manager.createAccount("amy", "pass"));
        manager.loginParent("teacher123");
        assertTrue(manager.createAccount("amy", "pass"));
    }

    /**
     * Checks that the parental password cannot be changed by a player.
     */
    @Test
    public void parentalPasswordOnlyChangedByParent() {
        assertTrue(manager.setupParentalPassword("first"));
        assertFalse(manager.setupParentalPassword("second"));
        assertFalse(manager.loginParent("second"));
        assertTrue(manager.loginParent("first"));
    }

    /**
     * Checks that saved progress is still there after loading again.
     */
    @Test
    public void saveCurrentProgressPersists() {
        manager.createAccount("turtle", "typing123");
        manager.login("turtle", "typing123");
        manager.getCurrentAccount().getProgress().addHighScore(1, 500);
        manager.saveCurrentProgress();

        AccountManager fresh = new AccountManager(repo);
        fresh.login("turtle", "typing123");
        assertEquals(500, fresh.getCurrentAccount().getProgress().getHighScore(1));
    }

    /**
     * Checks that a player can change their password.
     */
    @Test
    public void changePasswordWorks() {
        manager.createAccount("turtle", "typing123");
        manager.login("turtle", "typing123");
        assertFalse(manager.changePassword("wrong", "newpass"));
        assertTrue(manager.changePassword("typing123", "newpass"));
        assertTrue(new AccountManager(repo).login("turtle", "newpass"));
    }

    /**
     * Checks that after a username change, only the new name works.
     */
    @Test
    public void changeUsernameOldNameStopsWorking() {
        manager.createAccount("turtle", "typing123");
        manager.login("turtle", "typing123");
        assertTrue(manager.changeUsername("typing123", "rabbit"));
        assertEquals("rabbit", manager.getCurrentAccount().getCredentials().getUsername());

        AccountManager fresh = new AccountManager(repo);
        assertFalse(fresh.login("turtle", "typing123"));
        assertTrue(fresh.login("rabbit", "typing123"));
    }

    /**
     * Checks that a username cannot be changed to one that is taken.
     */
    @Test
    public void changeUsernameToTakenFails() {
        manager.createAccount("turtle", "typing123");
        manager.createAccount("rabbit", "typing123");
        manager.login("turtle", "typing123");
        assertFalse(manager.changeUsername("typing123", "rabbit"));
    }

    /**
     * Checks that players cannot use parent-only actions.
     */
    @Test
    public void parentOnlyActionsBlockedForPlayers() {
        manager.createAccount("turtle", "typing123");
        assertThrows(IllegalStateException.class, () -> manager.resetGlobalHighScores());
        assertThrows(IllegalStateException.class, () -> manager.resetPassword("turtle", "x"));
        assertThrows(IllegalStateException.class, () -> manager.resetStatistics("turtle"));
        assertThrows(IllegalStateException.class, () -> manager.setPlayTimeLimit("turtle", 30));
        assertThrows(IllegalStateException.class, () -> manager.getAllAccounts());
    }

    /**
     * Checks that a parent can reset a player's password.
     */
    @Test
    public void parentCanResetPassword() {
        becomeParent();
        manager.createAccount("turtle", "typing123");
        manager.resetPassword("turtle", "newpass");
        assertTrue(new AccountManager(repo).login("turtle", "newpass"));
    }

    /**
     * Checks that a parent can reset a player's statistics, including the
     * copy that is logged in.
     */
    @Test
    public void parentCanResetStatistics() {
        becomeParent();
        manager.createAccount("turtle", "typing123");
        manager.login("turtle", "typing123");
        manager.getCurrentAccount().getStatistics().recordSession(1, 40.0, 90.0, 2, 30, 60);
        manager.saveCurrentProgress();

        manager.resetStatistics("turtle");
        assertEquals(0, manager.getCurrentAccount().getStatistics().getWordsTyped());
        assertEquals(0, repo.loadAccount("turtle").getStatistics().getWordsTyped());
    }

    /**
     * Checks that a parent can reset high scores to the defaults.
     */
    @Test
    public void parentCanResetGlobalHighScores() {
        HighScoreBoard board = new HighScoreBoard();
        board.addDefaultScore("1", new HighScoreEntry("dev", 1000));
        board.addScore("1", new HighScoreEntry("turtle", 1500));
        repo.saveHighScores(board);

        becomeParent();
        manager.resetGlobalHighScores();
        assertEquals("dev", repo.loadHighScores().getTopTen("1").get(0).getUsername());
    }

    /**
     * Checks that a parent can see every account.
     */
    @Test
    public void parentCanGetAllAccounts() {
        becomeParent();
        manager.createAccount("zed", "pass");
        manager.createAccount("amy", "pass");
        List<Account> accounts = manager.getAllAccounts();
        assertEquals(2, accounts.size());
        assertEquals("amy", accounts.get(0).getCredentials().getUsername());
    }

    /**
     * Checks that the play time limit is enforced and can be turned off.
     */
    @Test
    public void playTimeLimitWorks() {
        becomeParent();
        manager.createAccount("turtle", "typing123");
        manager.setPlayTimeLimit("turtle", 30);
        manager.login("turtle", "typing123");
        assertFalse(manager.isOverPlayTimeLimit(29 * 60));
        assertTrue(manager.isOverPlayTimeLimit(30 * 60));

        manager.setPlayTimeLimit("turtle", 0);
        assertFalse(manager.isOverPlayTimeLimit(999 * 60));
    }

    /**
     * Checks that logging out clears the player and parent access.
     */
    @Test
    public void logoutClearsEverything() {
        becomeParent();
        manager.createAccount("turtle", "typing123");
        manager.login("turtle", "typing123");
        manager.logout();
        assertNull(manager.getCurrentAccount());
        assertFalse(manager.isParent());
    }
}