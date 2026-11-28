package meteorstrike.logic;

import java.util.List;

/**
 * The interface lists every way the game can save and load data. The game
 * only talks to this interface, so it does not need to know how or where
 * the data is stored.
 *
 * issue #3
 * @author Rayan Ghazal
 */
public interface DataRepository {

    /**
     * Loads an account from storage.
     *
     * @param username the account's username
     * @return the account, or null if no account has that username
     */
    Account loadAccount(String username);

    /**
     * Saves an account to storage, replacing any older save.
     *
     * @param account the account to save
     */
    void saveAccount(Account account);

    /**
     * Checks if an account with this username has been saved.
     *
     * @param username the username to check
     * @return true if the account exists
     */
    boolean accountExists(String username);

    /**
     * Gets the usernames of every saved account.
     *
     * @return the usernames in alphabetical order
     */
    List<String> getAllUsernames();

    /**
     * Renames an account. Its folder is renamed and the username saved
     * inside it is updated, so the old username no longer works.
     *
     * @param oldUsername the current username
     * @param newUsername the new username
     * @throws IllegalArgumentException if the old account does not exist
     *         or the new username is already taken
     */
    void renameAccount(String oldUsername, String newUsername);

    /**
     * Loads the high score board.
     *
     * @return the saved board, or an empty board if none is saved yet
     */
    HighScoreBoard loadHighScores();

    /**
     * Saves the high score board.
     *
     * @param board the board to save
     */
    void saveHighScores(HighScoreBoard board);

    /**
     * Loads the game-wide settings.
     *
     * @return the saved settings, or new settings if none are saved yet
     */
    GlobalSettings loadSettings();

    /**
     * Saves the game-wide settings.
     *
     * @param settings the settings to save
     */
    void saveSettings(GlobalSettings settings);
}