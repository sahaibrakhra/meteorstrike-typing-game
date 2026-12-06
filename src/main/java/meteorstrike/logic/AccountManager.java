package meteorstrike.logic;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The class manages player accounts: logging in, creating accounts,
 * saving progress, and changing login details. It also handles the
 * parent-only actions, which only work after the parental password has
 * been entered. Once a parental password exists, a parent can see and
 * manage every account on this computer, and only a parent can create new
 * accounts. Players still only need a parent to change their own login
 * details if their account has parental controls ticked.
 *
 * issue #5
 * @author Rayan Ghazal
 */
public class AccountManager {
    /** The fewest characters a password can have */
    private static final int MIN_PASSWORD_LENGTH = 6;

    /** The fewest special characters a password needs */
    private static final int MIN_SPECIAL_CHARACTERS = 2;

    /** The account that is logged in, or null if nobody is */
    private Account currentAccount;

    /** Where accounts, high scores, and settings are saved */
    private final DataRepository dataRepo;

    /** The game-wide settings, including the parental password */
    private final GlobalSettings settings;

    /** Whether a parent has entered the parental password */
    private boolean parentLoggedIn;

    /** What happened when a player tried to change their own password. */
    public enum PasswordChange {
        /** The password was changed and saved. */
        CHANGED,
        /** Nobody is logged in. */
        NOT_LOGGED_IN,
        /** The current password typed was wrong. */
        WRONG_PASSWORD,
        /** The account has parental controls and the parental password typed was wrong. */
        WRONG_PARENT_PASSWORD,
        /** The new password does not follow the password rules. */
        INVALID_NEW_PASSWORD
    }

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
     * Checks if a password follows the password rules: at least 6
     * characters, at least 2 special characters, and at least 1 number.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param pass the password to check
     * @return true if the password follows the rules
     */
    public static boolean isValidPassword(String pass) {
        if (pass == null || pass.length() < MIN_PASSWORD_LENGTH) {
            return false;
        }
        int digits = 0;
        int specials = 0;
        for (char c : pass.toCharArray()) {
            if (Character.isDigit(c)) {
                digits++;
            } else if (!Character.isLetter(c) && !Character.isWhitespace(c)) {
                specials++;
            }
        }
        return digits >= 1 && specials >= MIN_SPECIAL_CHARACTERS;
    }

    /**
     * Logs a player in. The parental password also works as an override
     * for any account. Logging in always locks the parent-only actions.
     *
     * @param user the username
     * @param pass the account's password or the parental password
     * @return true if the login worked
     */
    public boolean login(String user, String pass) {
        parentLoggedIn = false;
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
     * Leaves parent or teacher mode but keeps the player logged in, so a
     * child cannot use the parent menu after the parent steps away.
     */
    public void logoutParent() {
        parentLoggedIn = false;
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
     * Creates and saves a new account without parental controls.
     *
     * @param user the new username
     * @param pass the new password
     * @return true if the account was created
     */
    public boolean createAccount(String user, String pass) {
        return createAccount(user, pass, false);
    }

    /**
     * Creates and saves a new account. Once a parental password exists,
     * only a parent can create accounts. Parental controls can only be
     * turned on after a parental password has been set.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param user the new username
     * @param pass the new password
     * @param parentalControls true to turn on parental controls
     * @return true if the account was created, false if the username is
     *         taken or invalid, the password breaks the rules, or a parent
     *         or parental password is needed
     */
    public boolean createAccount(String user, String pass, boolean parentalControls) {
        if (settings.isParentalPasswordSet() && !parentLoggedIn) {
            return false;
        }
        if (parentalControls && !settings.isParentalPasswordSet()) {
            return false;
        }
        if (!isValidPassword(pass)) {
            return false;
        }
        try {
            if (dataRepo.accountExists(user)) {
                return false;
            }
        } catch (IllegalArgumentException e) {
            return false;
        }
        Credentials credentials = new Credentials(user, pass);
        credentials.setParentalControls(parentalControls);
        dataRepo.saveAccount(new Account(credentials, new Progress(), new Statistics()));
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
     * Changes the current player's password. Players with parental
     * controls need a parent to do this.
     *
     * @param currentPass the player's current password, as a check
     * @param newPass the new password
     * @return true if the password was changed
     */
    public boolean changePassword(String currentPass, String newPass) {
        return changeOwnPassword(currentPass, newPass, null) == PasswordChange.CHANGED;
    }

    /**
     * Changes the current player's password from the Stats and Settings
     * screen. The current password must be right. A player with parental
     * controls also needs the parental password, unless a parent is already
     * logged in; checking it does not unlock the parent-only actions.
     *
     * @param currentPass the player's current password, as a check
     * @param newPass the new password, which must follow the password rules
     * @param parentPass the parental password, or null if the account has
     *        no parental controls
     * @return what happened; the password is only saved for
     *         {@link PasswordChange#CHANGED}
     */
    public PasswordChange changeOwnPassword(String currentPass, String newPass, String parentPass) {
        if (currentAccount == null) {
            return PasswordChange.NOT_LOGGED_IN;
        }
        if (!currentAccount.getCredentials().verifyPassword(currentPass)) {
            return PasswordChange.WRONG_PASSWORD;
        }
        if (isParentNeededForOwnChanges() && !settings.verifyParent(parentPass)) {
            return PasswordChange.WRONG_PARENT_PASSWORD;
        }
        if (!isValidPassword(newPass)) {
            return PasswordChange.INVALID_NEW_PASSWORD;
        }
        currentAccount.getCredentials().setPassword(newPass);
        dataRepo.saveAccount(currentAccount);
        return PasswordChange.CHANGED;
    }

    /**
     * Checks if the current player needs the parental password to change
     * their own login details: their account has parental controls ticked
     * and no parent is logged in.
     *
     * @return true if the parental password is needed
     */
    public boolean isParentNeededForOwnChanges() {
        return currentAccount != null && currentAccount.getCredentials().isParentalEnabled() && !parentLoggedIn;
    }

    /**
     * Changes the current player's username. The old username stops
     * working and the player's high scores move to the new name. Players
     * with parental controls need a parent to do this.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param currentPass the player's current password, as a check
     * @param newUsername the new username
     * @return true if the username was changed
     */
    public boolean changeUsername(String currentPass, String newUsername) {
        if (!canChangeOwnCredentials(currentPass)) {
            return false;
        }
        String oldUsername = currentAccount.getCredentials().getUsername();
        try {
            dataRepo.saveAccount(currentAccount);
            dataRepo.renameAccount(oldUsername, newUsername);
        } catch (IllegalArgumentException e) {
            return false;
        }
        HighScoreBoard board = dataRepo.loadHighScores();
        board.renamePlayer(oldUsername, newUsername);
        dataRepo.saveHighScores(board);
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
     * Sets a new password for an account with parental controls.
     * Parent only.
     *
     * @param username the account to change
     * @param newPass the new password
     * @return true if the password was changed, false if it breaks the rules
     * @throws IllegalStateException if a parent is not logged in
     * @throws IllegalArgumentException if the account does not exist or
     *         does not have parental controls
     */
    public boolean resetPassword(String username, String newPass) {
        requireParent();
        if (!isValidPassword(newPass)) {
            return false;
        }
        Account account = controlledAccount(username);
        account.getCredentials().setPassword(newPass);
        dataRepo.saveAccount(account);
        return true;
    }

    /**
     * Resets all statistics for an account with parental controls, including
     * the player's best score on each level. Level progress is kept.
     * Parent only.
     *
     * @param username the account to reset
     * @throws IllegalStateException if a parent is not logged in
     * @throws IllegalArgumentException if the account does not exist or
     *         does not have parental controls
     */
    public void resetStatistics(String username) {
        requireParent();
        Account account = controlledAccount(username);
        account.getStatistics().reset();
        account.getProgress().clearHighScores();
        dataRepo.saveAccount(account);
    }

    /**
     * Sets a daily or weekly play time limit for an account with parental
     * controls. Parent only.
     *
     * @param username the account to change
     * @param minutes the limit in minutes, or 0 to turn the limit off
     * @param period whether the limit is daily or weekly
     * @throws IllegalStateException if a parent is not logged in
     * @throws IllegalArgumentException if the account does not exist, does
     *         not have parental controls, or minutes is negative
     */
    public void setPlayTimeLimit(String username, int minutes, Credentials.LimitPeriod period) {
        requireParent();
        Account account = controlledAccount(username);
        account.getCredentials().setPlayTimeLimit(minutes);
        account.getCredentials().setPlayTimeLimited(minutes > 0);
        account.getCredentials().setPlayTimeLimitPeriod(period);
        dataRepo.saveAccount(account);
    }

    /**
     * Sets the hours of the day an account may play, checked against the
     * computer's local time. Parent only.
     *
     * @param username the account to change
     * @param window the allowed hours, or null to allow play at any time
     * @throws IllegalStateException if a parent is not logged in
     * @throws IllegalArgumentException if the account does not exist or
     *         does not have parental controls
     */
    public void setPlayWindow(String username, PlayWindow window) {
        requireParent();
        Account account = controlledAccount(username);
        account.getCredentials().setPlayWindow(window);
        dataRepo.saveAccount(account);
    }

    /**
     * Gets every account on this computer. Once parental controls are on,
     * they cover all accounts, so a parent sees every one. Parent only.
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
     * Adds time played to the current player's daily or weekly total and
     * saves it.
     *
     * @param seconds the seconds played
     */
    public void addPlayTime(int seconds) {
        addPlayTime(seconds, LocalDate.now());
    }

    /**
     * Adds time played to the current player's daily or weekly total and
     * saves it.
     *
     * @param seconds the seconds played
     * @param today today's date
     */
    public void addPlayTime(int seconds, LocalDate today) {
        if (currentAccount == null) {
            return;
        }
        currentAccount.getCredentials().addPlayTime(seconds, today);
        dataRepo.saveAccount(currentAccount);
    }

    /**
     * Checks if the current player has reached their play time limit for
     * today or this week.
     *
     * @return true if a limit is on and the player has reached it
     */
    public boolean isOverPlayTimeLimit() {
        return isOverPlayTimeLimit(LocalDate.now());
    }

    /**
     * Checks if the current player has reached their play time limit for
     * the day or week containing the given date.
     *
     * @param today today's date
     * @return true if a limit is on and the player has reached it
     */
    public boolean isOverPlayTimeLimit(LocalDate today) {
        if (currentAccount == null || !currentAccount.getCredentials().isPlayTimeLimited()) {
            return false;
        }
        Credentials credentials = currentAccount.getCredentials();
        return credentials.getPlayTimeUsed(today) >= credentials.getPlayTimeLimit() * 60;
    }

    /**
     * Checks if the current player is outside the hours a parent allows
     * right now, by the computer's local time.
     *
     * @return true if a window is set and the time now is outside it
     */
    public boolean isOutsidePlayWindow() {
        return isOutsidePlayWindow(LocalTime.now());
    }

    /**
     * Checks if the current player is outside the hours a parent allows at
     * the given time of day.
     *
     * @param now the local time to check
     * @return true if a window is set and now is outside it
     */
    public boolean isOutsidePlayWindow(LocalTime now) {
        return currentAccount != null && !currentAccount.getCredentials().isPlayAllowedAt(now);
    }

    /**
     * Checks if the current player is allowed to change their own login
     * details. The current password must be right, and players with
     * parental controls need a parent logged in.
     *
     * @param currentPass the player's current password
     * @return true if the change is allowed
     */
    private boolean canChangeOwnCredentials(String currentPass) {
        if (currentAccount == null || !currentAccount.getCredentials().verifyPassword(currentPass)) {
            return false;
        }
        return !isParentNeededForOwnChanges();
    }

    /**
     * Checks if parental controls cover an account. Once a parental
     * password has been set, they cover every account on this computer.
     * Before that, only an account with its own parental controls ticked
     * counts.
     *
     * @param account the account to check
     * @return true if parental controls apply to the account
     */
    private boolean isControlled(Account account) {
        return settings.isParentalPasswordSet() || account.getCredentials().isParentalEnabled();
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
     * Gets an account with parental controls for a parent to change. If it
     * is the account that is logged in, the logged in copy is used so
     * unsaved progress is not lost.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param username the account to get
     * @return the account
     * @throws IllegalArgumentException if the account does not exist or
     *         does not have parental controls
     */
    private Account controlledAccount(String username) {
        Account account;
        if (currentAccount != null
                && currentAccount.getCredentials().getUsername().equalsIgnoreCase(username)) {
            account = currentAccount;
        } else {
            account = loadAccountSafely(username);
        }
        if (account == null) {
            throw new IllegalArgumentException("No account named " + username);
        }
        if (!isControlled(account)) {
            throw new IllegalArgumentException(username + " does not have parental controls on");
        }
        return account;
    }
}
