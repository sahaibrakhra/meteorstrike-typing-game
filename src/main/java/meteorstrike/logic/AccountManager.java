package meteorstrike.logic;

import java.util.ArrayList;
import java.util.List;

/**
 * The class manages player accounts: logging in, creating accounts,
 * saving progress, and changing login details. It also handles the
 * parent-only actions, which only work after the parental password has
 * been entered.
 *
 * issue #5
 * @author Rayan Ghazal
 */
public class AccountManager {
    /** The account that is logged in, or null if nobody is */
    private Account currentAccount;

    /** Where accounts, high scores, and settings are saved */
    private final DataRepository dataRepo;

    /** The game-wide settings, including the parental password */
    private final GlobalSettings settings;

    /** Whether a parent has entered the parental password */
    private boolean parentLoggedIn;

    /**
     * Creates an account manager that saves and loads through the given
     * repository.
     *
     * @param repo where data is saved and loaded
     */
    public AccountManager(DataRepository repo) {
        this.dataRepo = repo;
        this.settings = repo.loadSettings();
    }

    /**
     * Logs a player in. The parental password also works as an override
     * for any account.
     *
     * @param user the username
     * @param pass the account's password or the parental password
     * @return true if the login worked
     */
    public boolean login(String user, String pass) {
        Account account = loadAccountSafely(user);
        if (account == null) {
            return false;
        }
        if (account.getCredentials().verifyPassword(pass) || settings.verifyParent(pass)) {
            currentAccount = account;
            return true;
        }
        return false;
    }

    /**
     * Unlocks the parent-only actions if the parental password is correct.
     *
     * @param pass the parental password
     * @return true if the password was correct
     */
    public boolean loginParent(String pass) {
        if (settings.verifyParent(pass)) {
            parentLoggedIn = true;
            return true;
        }
        return false;
    }

    /**
     * Logs out the current player and locks the parent-only actions.
     */
    public void logout() {
        currentAccount = null;
        parentLoggedIn = false;
    }

    /**
     * Gets the account that is logged in.
     *
     * @return the current account, or null if nobody is logged in
     */
    public Account getCurrentAccount() {
        return currentAccount;
    }

    /**
     * Checks if a parent has entered the parental password.
     *
     * @return true if parent-only actions are unlocked
     */
    public boolean isParent() {
        return parentLoggedIn;
    }

    /**
     * Creates and saves a new account. Once a parental password exists,
     * only a parent can create accounts.
     *
     * @param user the new username
     * @param pass the new password
     * @return true if the account was created, false if the username is
     *         taken or invalid, the password is empty, or a parent is needed
     */
    public boolean createAccount(String user, String pass) {
        if (settings.isParentalPasswordSet() && !parentLoggedIn) {
            return false;
        }
        if (pass == null || pass.isBlank()) {
            return false;
        }
        try {
            if (dataRepo.accountExists(user)) {
                return false;
            }
        } catch (IllegalArgumentException e) {
            return false;
        }
        Account account = new Account(new Credentials(user, pass), new Progress(), new Statistics());
        dataRepo.saveAccount(account);
        return true;
    }

    /**
     * Sets the parental password. The first time it can be set by anyone.
     * After that, only a parent can change it.
     *
     * @param newPass the new parental password
     * @return true if the password was saved
     */
    public boolean setupParentalPassword(String newPass) {
        if (newPass == null || newPass.isBlank()) {
            return false;
        }
        if (settings.isParentalPasswordSet() && !parentLoggedIn) {
            return false;
        }
        settings.updateParentalPassword(newPass);
        dataRepo.saveSettings(settings);
        return true;
    }

    /**
     * Saves the current player's progress, statistics, and login info.
     * Does nothing if nobody is logged in.
     */
    public void saveCurrentProgress() {
        if (currentAccount != null) {
            dataRepo.saveAccount(currentAccount);
        }
    }

    /**
     * Changes the current player's password.
     *
     * @param currentPass the player's current password, as a check
     * @param newPass the new password
     * @return true if the password was changed
     */
    public boolean changePassword(String currentPass, String newPass) {
        if (currentAccount == null || !currentAccount.getCredentials().verifyPassword(currentPass)) {
            return false;
        }
        if (newPass == null || newPass.isBlank()) {
            return false;
        }
        currentAccount.getCredentials().setPassword(newPass);
        dataRepo.saveAccount(currentAccount);
        return true;
    }

    /**
     * Changes the current player's username. The old username stops
     * working after this.
     *
     * @param currentPass the player's current password, as a check
     * @param newUsername the new username
     * @return true if the username was changed, false if the password is
     *         wrong or the new username is taken or invalid
     */
    public boolean changeUsername(String currentPass, String newUsername) {
        if (currentAccount == null || !currentAccount.getCredentials().verifyPassword(currentPass)) {
            return false;
        }
        String oldUsername = currentAccount.getCredentials().getUsername();
        try {
            dataRepo.saveAccount(currentAccount);
            dataRepo.renameAccount(oldUsername, newUsername);
        } catch (IllegalArgumentException e) {
            return false;
        }
        currentAccount = dataRepo.loadAccount(newUsername);
        return true;
    }

    /**
     * Resets every level's high scores back to the default developer
     * scores. Parent only.
     *
     * @throws IllegalStateException if a parent is not logged in
     */
    public void resetGlobalHighScores() {
        requireParent();
        HighScoreBoard board = dataRepo.loadHighScores();
        board.resetToDefaults();
        dataRepo.saveHighScores(board);
    }

    /**
     * Sets a new password for any account. Parent only.
     *
     * @param username the account to change
     * @param newPass the new password
     * @throws IllegalStateException if a parent is not logged in
     * @throws IllegalArgumentException if the account does not exist
     */
    public void resetPassword(String username, String newPass) {
        requireParent();
        Account account = requireAccount(username);
        account.getCredentials().setPassword(newPass);
        saveAndRefresh(account);
    }

    /**
     * Resets all statistics for an account back to zero. Parent only.
     *
     * @param username the account to reset
     * @throws IllegalStateException if a parent is not logged in
     * @throws IllegalArgumentException if the account does not exist
     */
    public void resetStatistics(String username) {
        requireParent();
        Account account = requireAccount(username);
        account.getStatistics().reset();
        saveAndRefresh(account);
    }

    /**
     * Sets a play time limit for an account. Parent only.
     *
     * @param username the account to change
     * @param minutes the limit in minutes, or 0 to turn the limit off
     * @throws IllegalStateException if a parent is not logged in
     * @throws IllegalArgumentException if the account does not exist or
     *         minutes is negative
     */
    public void setPlayTimeLimit(String username, int minutes) {
        requireParent();
        Account account = requireAccount(username);
        account.getCredentials().setPlayTimeLimit(minutes);
        account.getCredentials().setPlayTimeLimited(minutes > 0);
        saveAndRefresh(account);
    }

    /**
     * Gets every saved account. Parent only.
     *
     * @return all accounts, in alphabetical order by username
     * @throws IllegalStateException if a parent is not logged in
     */
    public List<Account> getAllAccounts() {
        requireParent();
        List<Account> accounts = new ArrayList<>();
        for (String username : dataRepo.getAllUsernames()) {
            Account account = loadAccountSafely(username);
            if (account != null) {
                accounts.add(account);
            }
        }
        return accounts;
    }

    /**
     * Checks if the current player has gone over their play time limit.
     *
     * @param secondsPlayed how long the player has played this session
     * @return true if a limit is on and the player has reached it
     */
    public boolean isOverPlayTimeLimit(int secondsPlayed) {
        if (currentAccount == null || !currentAccount.getCredentials().isPlayTimeLimited()) {
            return false;
        }
        return secondsPlayed >= currentAccount.getCredentials().getPlayTimeLimit() * 60;
    }

    /**
     * Stops a parent-only action if a parent is not logged in.
     *
     * @throws IllegalStateException if a parent is not logged in
     */
    private void requireParent() {
        if (!parentLoggedIn) {
            throw new IllegalStateException("Only a parent or teacher can do this.");
        }
    }

    /**
     * Loads an account, treating an invalid username as a missing account.
     *
     * @param username the username to load
     * @return the account, or null if it does not exist or the name is invalid
     */
    private Account loadAccountSafely(String username) {
        try {
            return dataRepo.loadAccount(username);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Loads an account that must exist.
     *
     * @param username the username to load
     * @return the account
     * @throws IllegalArgumentException if the account does not exist
     */
    private Account requireAccount(String username) {
        Account account = loadAccountSafely(username);
        if (account == null) {
            throw new IllegalArgumentException("No account named " + username);
        }
        return account;
    }

    /**
     * Saves an account changed by a parent. If it is the account that is
     * logged in, the logged in copy is replaced so old data is not saved
     * over the change later.
     *
     * @param account the changed account
     */
    private void saveAndRefresh(Account account) {
        dataRepo.saveAccount(account);
        if (currentAccount != null && currentAccount.getCredentials().getUsername()
                .equals(account.getCredentials().getUsername())) {
            currentAccount = account;
        }
    }
}