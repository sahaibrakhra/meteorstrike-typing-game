package meteorstrike.logic;

import java.nio.file.Path;
import java.time.LocalDate;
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

    /** A password that follows the password rules */
    private static final String PASS = "typ!ng#1";

    /** A second password that follows the password rules */
    private static final String NEW_PASS = "n3w!pa$s";

    /** A fixed day used for play time limit tests */
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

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
        assertTrue(manager.createAccount("turtle", PASS));
        assertTrue(manager.login("turtle", PASS));
        assertEquals("turtle", manager.getCurrentAccount().getCredentials().getUsername());
    }

    /**
     * Checks that a taken username cannot be used again, in any case.
     */
    @Test
    public void createDuplicateUsernameFails() {
        manager.createAccount("turtle", PASS);
        assertFalse(manager.createAccount("turtle", NEW_PASS));
        assertFalse(manager.createAccount("Turtle", NEW_PASS));
    }

    /**
     * Checks that invalid usernames are rejected without crashing.
     */
    @Test
    public void createInvalidUsernameFails() {
        assertFalse(manager.createAccount("a:b", PASS));
        assertFalse(manager.createAccount("", PASS));
    }

    /**
     * Checks the password rules: 6+ characters, 2 special characters,
     * and a number.
     */
    @Test
    public void passwordRulesEnforced() {
        assertFalse(AccountManager.isValidPassword("a!#1"));
        assertFalse(AccountManager.isValidPassword("abcdef!1"));
        assertFalse(AccountManager.isValidPassword("abc!#def"));
        assertTrue(AccountManager.isValidPassword(PASS));
        assertFalse(manager.createAccount("turtle", "password"));
    }

    /**
     * Checks that a wrong password does not log in.
     */
    @Test
    public void loginWrongPasswordFails() {
        manager.createAccount("turtle", PASS);
        assertFalse(manager.login("turtle", "wrong"));
        assertNull(manager.getCurrentAccount());
    }

    /**
     * Checks that missing or invalid usernames do not log in or crash.
     */
    @Test
    public void loginMissingAccountFails() {
        assertFalse(manager.login("nobody", PASS));
        assertFalse(manager.login("a:b", PASS));
    }

    /**
     * Checks that the parental password works as a login override.
     */
    @Test
    public void parentalPasswordLogsIntoAnyAccount() {
        manager.createAccount("turtle", PASS);
        manager.setupParentalPassword("teacher123");
        assertTrue(manager.login("turtle", "teacher123"));
    }

    /**
     * Checks that a player logging in does not keep the parent's access.
     */
    @Test
    public void loginClearsParentAccess() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.login("turtle", PASS);
        assertFalse(manager.isParent());
        assertThrows(IllegalStateException.class, () -> manager.resetGlobalHighScores());
    }

    /**
     * Checks that once a parental password exists, only a parent can
     * create accounts.
     */
    @Test
    public void createNeedsParentOnceParentalPasswordSet() {
        manager.setupParentalPassword("teacher123");
        assertFalse(manager.createAccount("amy", PASS));
        manager.loginParent("teacher123");
        assertTrue(manager.createAccount("amy", PASS));
    }

    /**
     * Checks that parental controls cannot be turned on before a parental
     * password exists.
     */
    @Test
    public void parentalControlsNeedParentalPassword() {
        assertFalse(manager.createAccount("turtle", PASS, true));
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
        manager.createAccount("turtle", PASS);
        manager.login("turtle", PASS);
        manager.getCurrentAccount().getProgress().addHighScore(1, 500);
        manager.saveCurrentProgress();

        AccountManager fresh = new AccountManager(repo);
        fresh.login("turtle", PASS);
        assertEquals(500, fresh.getCurrentAccount().getProgress().getHighScore(1));
    }

    /**
     * Checks that a player can change their password, and that the new
     * password must follow the rules.
     */
    @Test
    public void changePasswordWorks() {
        manager.createAccount("turtle", PASS);
        manager.login("turtle", PASS);
        assertFalse(manager.changePassword("wrong", NEW_PASS));
        assertFalse(manager.changePassword(PASS, "weak"));
        assertTrue(manager.changePassword(PASS, NEW_PASS));
        assertTrue(new AccountManager(repo).login("turtle", NEW_PASS));
    }

    /**
     * Checks that a player with parental controls needs a parent to change
     * their login details.
     */
    @Test
    public void controlledPlayerNeedsParentToChangeCredentials() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.login("turtle", PASS);
        assertFalse(manager.changePassword(PASS, NEW_PASS));
        assertFalse(manager.changeUsername(PASS, "rabbit"));
        manager.loginParent("teacher123");
        assertTrue(manager.changePassword(PASS, NEW_PASS));
    }

    /**
     * Checks that a player changing their own password is told what went
     * wrong, and that only a successful change is saved.
     */
    @Test
    public void changeOwnPasswordReportsEachProblem() {
        assertEquals(AccountManager.PasswordChange.NOT_LOGGED_IN, manager.changeOwnPassword(PASS, NEW_PASS, null));
        manager.createAccount("turtle", PASS);
        manager.login("turtle", PASS);
        assertFalse(manager.isParentNeededForOwnChanges());
        assertEquals(AccountManager.PasswordChange.WRONG_PASSWORD, manager.changeOwnPassword("wrong", NEW_PASS, null));
        assertEquals(AccountManager.PasswordChange.INVALID_NEW_PASSWORD, manager.changeOwnPassword(PASS, "weak", null));
        assertTrue(new AccountManager(repo).login("turtle", PASS));

        assertEquals(AccountManager.PasswordChange.CHANGED, manager.changeOwnPassword(PASS, NEW_PASS, null));
        AccountManager fresh = new AccountManager(repo);
        assertFalse(fresh.login("turtle", PASS));
        assertTrue(fresh.login("turtle", NEW_PASS));
    }

    /**
     * Checks that a player with parental controls can change their own
     * password with the parental password, and that typing it does not
     * unlock the parent-only actions.
     */
    @Test
    public void controlledPlayerChangesOwnPasswordWithParentPassword() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.login("turtle", PASS);
        assertTrue(manager.isParentNeededForOwnChanges());
        assertEquals(AccountManager.PasswordChange.WRONG_PARENT_PASSWORD, manager.changeOwnPassword(PASS, NEW_PASS, null));
        assertEquals(AccountManager.PasswordChange.WRONG_PARENT_PASSWORD, manager.changeOwnPassword(PASS, NEW_PASS, "nope"));
        assertEquals(AccountManager.PasswordChange.WRONG_PASSWORD,
                manager.changeOwnPassword("wrong", NEW_PASS, "teacher123"));

        assertEquals(AccountManager.PasswordChange.CHANGED, manager.changeOwnPassword(PASS, NEW_PASS, "teacher123"));
        assertFalse(manager.isParent());
        assertTrue(new AccountManager(repo).login("turtle", NEW_PASS));
    }

    /**
     * Checks that once a parental password exists, a player without
     * parental controls ticked still changes their password on their own.
     */
    @Test
    public void uncontrolledPlayerChangesOwnPasswordWithoutParent() {
        becomeParent();
        manager.createAccount("amy", PASS, false);
        manager.login("amy", PASS);
        assertFalse(manager.isParentNeededForOwnChanges());
        assertEquals(AccountManager.PasswordChange.CHANGED, manager.changeOwnPassword(PASS, NEW_PASS, null));
    }

    /**
     * Checks that after a username change, only the new name works.
     */
    @Test
    public void changeUsernameOldNameStopsWorking() {
        manager.createAccount("turtle", PASS);
        manager.login("turtle", PASS);
        assertTrue(manager.changeUsername(PASS, "rabbit"));
        assertEquals("rabbit", manager.getCurrentAccount().getCredentials().getUsername());

        AccountManager fresh = new AccountManager(repo);
        assertFalse(fresh.login("turtle", PASS));
        assertTrue(fresh.login("rabbit", PASS));
    }

    /**
     * Checks that a username change also renames the player's high scores.
     */
    @Test
    public void changeUsernameUpdatesHighScores() {
        HighScoreBoard board = new HighScoreBoard();
        board.addScore("1", new HighScoreEntry("turtle", 1500));
        repo.saveHighScores(board);

        manager.createAccount("turtle", PASS);
        manager.login("turtle", PASS);
        manager.changeUsername(PASS, "rabbit");
        assertEquals("rabbit", repo.loadHighScores().getTopTen("1").get(0).getUsername());
    }

    /**
     * Checks that a username cannot be changed to one that is taken.
     */
    @Test
    public void changeUsernameToTakenFails() {
        manager.createAccount("turtle", PASS);
        manager.createAccount("rabbit", PASS);
        manager.login("turtle", PASS);
        assertFalse(manager.changeUsername(PASS, "rabbit"));
    }

    /**
     * Checks that players cannot use parent-only actions.
     */
    @Test
    public void parentOnlyActionsBlockedForPlayers() {
        manager.createAccount("turtle", PASS);
        assertThrows(IllegalStateException.class, () -> manager.resetGlobalHighScores());
        assertThrows(IllegalStateException.class, () -> manager.resetPassword("turtle", NEW_PASS));
        assertThrows(IllegalStateException.class, () -> manager.resetStatistics("turtle"));
        assertThrows(IllegalStateException.class,
                () -> manager.setPlayTimeLimit("turtle", 30, Credentials.LimitPeriod.DAILY));
        assertThrows(IllegalStateException.class, () -> manager.getAllAccounts());
    }

    /**
     * Checks that a parent can reset a controlled player's password, and
     * that the new password must follow the rules.
     */
    @Test
    public void parentCanResetPassword() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        assertFalse(manager.resetPassword("turtle", "weak"));
        assertTrue(manager.resetPassword("turtle", NEW_PASS));
        assertTrue(new AccountManager(repo).login("turtle", NEW_PASS));
    }

    /**
     * Checks that once a parental password exists, a parent can change an
     * account that was made without parental controls ticked, but still
     * not one that does not exist.
     */
    @Test
    public void parentCanEditAccountWithoutOwnParentalControls() {
        manager.createAccount("amy", PASS);
        becomeParent();
        assertTrue(manager.resetPassword("amy", NEW_PASS));
        manager.setPlayTimeLimit("amy", 30, Credentials.LimitPeriod.DAILY);
        assertTrue(repo.loadAccount("amy").getCredentials().isPlayTimeLimited());
        assertThrows(IllegalArgumentException.class, () -> manager.resetStatistics("nobody"));
    }

    /**
     * Checks that once a parental password exists, only a parent can
     * create accounts, but a player without parental controls ticked can
     * still change their own login details.
     */
    @Test
    public void parentalPasswordNeededToCreateButNotForUntickedPlayer() {
        manager.createAccount("amy", PASS);
        manager.setupParentalPassword("teacher123");
        assertFalse(manager.createAccount("bob", PASS));
        manager.login("amy", PASS);
        assertTrue(manager.changePassword(PASS, NEW_PASS));
    }

    /**
     * Checks that a parent resetting statistics does not lose the logged
     * in player's unsaved level progress.
     */
    @Test
    public void parentEditKeepsUnsavedProgress() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.login("turtle", PASS);
        manager.getCurrentAccount().getStatistics().recordSession(1, 40.0, 90.0, 2, 30, 60);
        manager.getCurrentAccount().getProgress().unlockNextLevel();

        manager.loginParent("teacher123");
        manager.resetStatistics("turtle");

        Account saved = repo.loadAccount("turtle");
        assertEquals(2, saved.getProgress().getCurrentLevel());
        assertEquals(0, saved.getStatistics().getWordsTyped());
        assertEquals(0, manager.getCurrentAccount().getStatistics().getWordsTyped());
    }

    /**
     * Checks that resetting statistics also clears the player's best score
     * on each level, so their total points go back to 0, while completed
     * levels are kept.
     */
    @Test
    public void resetStatisticsClearsLevelBestScores() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        Account account = repo.loadAccount("turtle");
        account.getProgress().addHighScore(1, 700);
        account.getProgress().addHighScore(2, 450);
        account.getProgress().unlockNextLevel();
        repo.saveAccount(account);

        manager.resetStatistics("turtle");

        Account saved = repo.loadAccount("turtle");
        assertEquals(0, saved.getProgress().getHighScore(1));
        assertEquals(0, saved.getProgress().getHighScore(2));
        assertTrue(saved.getProgress().getCompletedLevels().contains(1));
        assertEquals(2, saved.getProgress().getCurrentLevel());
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
     * Checks that a parent sees every account on the computer, including
     * ones made without parental controls ticked.
     */
    @Test
    public void parentSeesEveryAccount() {
        manager.createAccount("amy", PASS);
        becomeParent();
        manager.createAccount("zed", PASS, true);
        manager.createAccount("bob", PASS, false);
        List<Account> accounts = manager.getAllAccounts();
        assertEquals(3, accounts.size());
        assertEquals("amy", accounts.get(0).getCredentials().getUsername());
        assertEquals("bob", accounts.get(1).getCredentials().getUsername());
        assertEquals("zed", accounts.get(2).getCredentials().getUsername());
    }

    /**
     * Checks that a daily limit is reached and starts over the next day.
     */
    @Test
    public void dailyPlayTimeLimit() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.setPlayTimeLimit("turtle", 30, Credentials.LimitPeriod.DAILY);
        manager.login("turtle", PASS);
        manager.addPlayTime(29 * 60, DAY);
        assertFalse(manager.isOverPlayTimeLimit(DAY));
        manager.addPlayTime(60, DAY);
        assertTrue(manager.isOverPlayTimeLimit(DAY));
        assertFalse(manager.isOverPlayTimeLimit(DAY.plusDays(1)));
    }

    /**
     * Checks that a weekly limit lasts the whole week.
     */
    @Test
    public void weeklyPlayTimeLimit() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.setPlayTimeLimit("turtle", 30, Credentials.LimitPeriod.WEEKLY);
        manager.login("turtle", PASS);
        manager.addPlayTime(30 * 60, DAY);
        assertTrue(manager.isOverPlayTimeLimit(DAY.plusDays(6)));
        assertFalse(manager.isOverPlayTimeLimit(DAY.plusDays(7)));
    }

    /**
     * Checks that time played is saved between logins on the same day.
     */
    @Test
    public void playTimeIsSavedBetweenLogins() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.setPlayTimeLimit("turtle", 30, Credentials.LimitPeriod.DAILY);
        manager.login("turtle", PASS);
        manager.addPlayTime(20 * 60, DAY);

        AccountManager fresh = new AccountManager(repo);
        fresh.login("turtle", PASS);
        fresh.addPlayTime(10 * 60, DAY);
        assertTrue(fresh.isOverPlayTimeLimit(DAY));
    }

    /**
     * Checks that setting the limit to 0 turns it off.
     */
    @Test
    public void playTimeLimitCanBeTurnedOff() {
        becomeParent();
        manager.createAccount("turtle", PASS, true);
        manager.setPlayTimeLimit("turtle", 30, Credentials.LimitPeriod.DAILY);
        manager.setPlayTimeLimit("turtle", 0, Credentials.LimitPeriod.DAILY);
        manager.login("turtle", PASS);
        manager.addPlayTime(999 * 60, DAY);
        assertFalse(manager.isOverPlayTimeLimit(DAY));
    }

    /**
     * Checks that logging out clears the player and parent access.
     */
    @Test
    public void logoutClearsEverything() {
        becomeParent();
        manager.createAccount("turtle", PASS);
        manager.login("turtle", PASS);
        manager.logout();
        assertNull(manager.getCurrentAccount());
        assertFalse(manager.isParent());
    }

    /**
     * Checks that leaving parent mode locks the parent-only actions but
     * keeps the player logged in.
     */
    @Test
    public void logoutParentKeepsPlayerLoggedIn() {
        becomeParent();
        manager.createAccount("turtle", PASS);
        manager.login("turtle", PASS);
        manager.loginParent("teacher123");
        assertTrue(manager.isParent());
        manager.logoutParent();
        assertFalse(manager.isParent());
        assertEquals("turtle", manager.getCurrentAccount().getCredentials().getUsername());
        assertThrows(IllegalStateException.class, () -> manager.getAllAccounts());
    }
}
