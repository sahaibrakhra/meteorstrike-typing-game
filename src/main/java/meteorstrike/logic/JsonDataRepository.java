package meteorstrike.logic;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

/**
 * The class saves and loads game data as JSON files using Gson. It follows
 * the file layout in the design doc:
 * data/players/USERNAME/credentials.json, progress.json, statistics.json,
 * data/highscores.json, and data/settings.json
 *
 * issue #3
 * @author Rayan Ghazal
 */
public class JsonDataRepository implements DataRepository {
    /** Folder that holds one folder per account */
    private static final String PLAYERS_FOLDER = "players";

    /** File name for an account's login info */
    private static final String CREDENTIALS_FILE = "credentials.json";

    /** File name for an account's progress */
    private static final String PROGRESS_FILE = "progress.json";

    /** File name for an account's statistics */
    private static final String STATISTICS_FILE = "statistics.json";

    /** File name for the high score board */
    private static final String HIGHSCORES_FILE = "highscores.json";

    /** File name for the game-wide settings */
    private static final String SETTINGS_FILE = "settings.json";

    /** Characters that Windows does not allow in folder names */
    private static final String INVALID_CHARACTERS = "/\\:*?\"<>|";

    /** Converts objects to and from JSON */
    private final Gson gson;

    /** The data folder that all files are saved in */
    private final Path basePath;

    /**
     * Creates a repository that saves inside the given data folder. The
     * folders are created if they do not exist yet.
     *
     * @param basePath the data folder, for example "data"
     */
    public JsonDataRepository(String basePath) {
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.basePath = Paths.get(basePath);
        ensureDirectoriesExist();
    }

    /**
     * Loads an account from its three files. If progress or statistics are
     * missing or corrupt, new empty ones are used.
     *
     * @param username the account's username
     * @return the account, or null if no account has that username or its
     *         credentials file is corrupt
     */
    @Override
    public Account loadAccount(String username) {
        Path folder = playerFolder(username);
        Credentials credentials = readJson(folder.resolve(CREDENTIALS_FILE), Credentials.class);
        if (credentials == null) {
            return null;
        }
        Progress progress = readJson(folder.resolve(PROGRESS_FILE), Progress.class);
        if (progress == null) {
            progress = new Progress();
        }
        Statistics statistics = readJson(folder.resolve(STATISTICS_FILE), Statistics.class);
        if (statistics == null) {
            statistics = new Statistics();
        }
        return new Account(credentials, progress, statistics);
    }

    /**
     * Saves an account into its own folder as three files.
     *
     * @param account the account to save
     */
    @Override
    public void saveAccount(Account account) {
        Path folder = playerFolder(account.getCredentials().getUsername());
        createFolder(folder);
        writeJson(folder.resolve(CREDENTIALS_FILE), account.getCredentials());
        writeJson(folder.resolve(PROGRESS_FILE), account.getProgress());
        writeJson(folder.resolve(STATISTICS_FILE), account.getStatistics());
    }

    /**
     * Checks if an account exists. Upper and lower case are treated the
     * same, because Windows folder names ignore case.
     *
     * @param username the username to check
     * @return true if an account with this name exists
     * @throws IllegalArgumentException if the username is empty or unsafe
     */
    @Override
    public boolean accountExists(String username) {
        playerFolder(username);
        for (String existing : getAllUsernames()) {
            if (existing.equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gets the usernames of every saved account by looking at the
     * players folder.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @return the usernames in alphabetical order
     */
    @Override
    public List<String> getAllUsernames() {
        List<String> usernames = new ArrayList<>();
        try (Stream<Path> folders = Files.list(basePath.resolve(PLAYERS_FOLDER))) {
            folders.filter(folder -> Files.exists(folder.resolve(CREDENTIALS_FILE)))
                   .forEach(folder -> usernames.add(folder.getFileName().toString()));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the players folder", e);
        }
        Collections.sort(usernames);
        return usernames;
    }

    /**
     * Renames an account by renaming its folder and updating the username
     * in its credentials file, so the old username no longer works.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param oldUsername the current username
     * @param newUsername the new username
     * @throws IllegalArgumentException if the old account does not exist,
     *         the new username is taken, or either username is unsafe
     */
    @Override
    public void renameAccount(String oldUsername, String newUsername) {
        Path oldFolder = playerFolder(oldUsername);
        Path newFolder = playerFolder(newUsername);
        if (!accountExists(oldUsername)) {
            throw new IllegalArgumentException("No account named " + oldUsername);
        }
        if (!oldUsername.equalsIgnoreCase(newUsername) && accountExists(newUsername)) {
            throw new IllegalArgumentException("Username already taken: " + newUsername);
        }
        try {
            Files.move(oldFolder, newFolder);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not rename " + oldUsername, e);
        }
        Credentials credentials = readJson(newFolder.resolve(CREDENTIALS_FILE), Credentials.class);
        if (credentials == null) {
            throw new IllegalStateException("Credentials file is missing or corrupt for " + newUsername);
        }
        credentials.setUsername(newUsername);
        writeJson(newFolder.resolve(CREDENTIALS_FILE), credentials);
    }

    /**
     * Loads the high score board from highscores.json.
     *
     * @return the saved board, or an empty board if none is saved yet or
     *         the file is corrupt
     */
    @Override
    public HighScoreBoard loadHighScores() {
        HighScoreBoard board = readJson(basePath.resolve(HIGHSCORES_FILE), HighScoreBoard.class);
        if (board == null) {
            return new HighScoreBoard();
        }
        return board;
    }

    /**
     * Saves the high score board to highscores.json.
     *
     * @param board the board to save
     */
    @Override
    public void saveHighScores(HighScoreBoard board) {
        writeJson(basePath.resolve(HIGHSCORES_FILE), board);
    }

    /**
     * Loads the game-wide settings from settings.json.
     *
     * @return the saved settings, or new settings if none are saved yet or
     *         the file is corrupt
     */
    @Override
    public GlobalSettings loadSettings() {
        GlobalSettings settings = readJson(basePath.resolve(SETTINGS_FILE), GlobalSettings.class);
        if (settings == null) {
            return new GlobalSettings();
        }
        return settings;
    }

    /**
     * Saves the game-wide settings to settings.json.
     *
     * @param settings the settings to save
     */
    @Override
    public void saveSettings(GlobalSettings settings) {
        writeJson(basePath.resolve(SETTINGS_FILE), settings);
    }

    /**
     * Creates the data and players folders if they do not exist.
     */
    private void ensureDirectoriesExist() {
        createFolder(basePath.resolve(PLAYERS_FOLDER));
    }

    /**
     * Gets the folder for one account. Usernames that Windows cannot use as
     * a folder name, or that could point outside the data folder, are
     * rejected (NFR-14).
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param username the account's username
     * @return the account's folder
     * @throws IllegalArgumentException if the username is empty or unsafe
     */
    private Path playerFolder(String username) {
        if (username == null || username.isBlank() || username.contains("..")) {
            throw new IllegalArgumentException("Invalid username: " + username);
        }
        for (char c : username.toCharArray()) {
            if (INVALID_CHARACTERS.indexOf(c) >= 0) {
                throw new IllegalArgumentException("Invalid username: " + username);
            }
        }
        return basePath.resolve(PLAYERS_FOLDER).resolve(username);
    }

    /**
     * Creates a folder and any missing parent folders.
     *
     * @param folder the folder to create
     */
    private void createFolder(Path folder) {
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create folder " + folder, e);
        }
    }

    /**
     * Reads a JSON file into an object. A corrupt file is treated the same
     * as a missing one so the game does not crash (NFR-26).
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param <T> the type of object to read
     * @param file the file to read
     * @param type the class of the object
     * @return the object, or null if the file is missing or corrupt
     */
    private <T> T readJson(Path file, Class<T> type) {
        if (!Files.exists(file)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, type);
        } catch (JsonParseException e) {
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    /**
     * Writes an object to a JSON file, replacing the file if it exists.
     *
     * @param file the file to write
     * @param data the object to save
     */
    private void writeJson(Path file, Object data) {
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            gson.toJson(data, writer);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }
}