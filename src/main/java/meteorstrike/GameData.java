package meteorstrike;

import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Effect;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import meteorstrike.logic.Account;
import meteorstrike.logic.AccountManager;
import meteorstrike.logic.Difficulty;
import meteorstrike.logic.HighScoreBoard;
import meteorstrike.logic.JsonDataRepository;
import meteorstrike.logic.Level;
import meteorstrike.logic.LevelSaver;
import meteorstrike.logic.LevelSummary;
import meteorstrike.logic.Progress;
import meteorstrike.logic.Statistics;
import meteorstrike.logic.WordBank;

import java.io.UncheckedIOException;

/**
 * The bridge between the JavaFX screens and the back end in {@code meteorstrike.logic}. It owns the one
 * JSON repository, the account manager, the level saver and the word bank, and holds the numbers for the
 * current session so the Stats screen can show them.
 *
 * <p>It also knows the planet name and artwork for each level. The sprite team drew three planets
 * (Moon, Mars, Saturn), while the back end has five levels plus a tutorial, so levels 4 and 5 reuse a
 * planet's art with a colour shift. Rename or retint them in {@link #NAMES} and {@link #tint(int)}.</p>
 *
 * @author Lance Zou
 * @author Sahaib Rakhra
 */
final class GameData {
    /** Folder where accounts, high scores and settings are saved, relative to where the game is started. */
    static final String DATA_FOLDER = "data";

    /** The word list on the classpath (src/main/resources). */
    static final String WORD_FILE = "/words/words.txt";

    /** Shield bars the planet starts with. The status bar draws one segment per bar. */
    static final int PLANET_SHIELD = 5;

    /** Planet name for each level, indexed by level number (0 is the tutorial). */
    static final String[] NAMES = {"Training", "Moon", "Mars", "Saturn", "Neptune", "Titan"};

    /** Reads and writes the JSON save files. */
    private static JsonDataRepository repo;
    /** Logs players in and saves their accounts. */
    private static AccountManager accounts;
    /** Saves each finished level. */
    private static LevelSaver saver;
    /** The word list for new asteroids. */
    private static WordBank words;

    /** This login session's totals, for the SESSION tab on the Stats screen. */
    static final class Session {
        /** Totals for points, errors, words typed, bosses defeated and boosters used. */
        int points, errors, words, bosses, boosters;
        /** Seconds played, best WPM, and WPM and accuracy weighted by time (for the averages). */
        double seconds, bestWpm, wpmTime, accuracyTime;

        /** Starts a session with every total at zero. */
        Session() {}

        /**
         * Average typing speed this session, weighted by time played.
         *
         * @return words per minute, or 0 before anything is played
         */
        double averageWpm() { return seconds > 0 ? wpmTime / seconds : 0; }
        /**
         * Average accuracy this session, weighted by time played.
         *
         * @return a percentage, or 0 before anything is played
         */
        double accuracy()   { return seconds > 0 ? accuracyTime / seconds : 0; }
    }

    /** The current login session's totals. */
    private static Session session = new Session();

    /** Holds static data only, so it is never created. */
    private GameData() {}

    /** Loads the repository and the word bank. Called once when the window opens. */
    static void init() {
        repo = new JsonDataRepository(DATA_FOLDER);
        accounts = new AccountManager(repo);
        saver = new LevelSaver(accounts, repo);
        words = new WordBank();
        words.loadBank(WORD_FILE);
    }

    /**
     * Returns the account manager.
     *
     * @return the account manager
     */
    static AccountManager accounts() { return accounts; }
    /**
     * Returns the JSON repository.
     *
     * @return the repository
     */
    static JsonDataRepository repo()  { return repo; }
    /**
     * Returns the level saver.
     *
     * @return the level saver
     */
    static LevelSaver saver()         { return saver; }
    /**
     * Returns the loaded word bank.
     *
     * @return the word bank
     */
    static WordBank words()           { return words; }
    /**
     * Returns this login session's totals.
     *
     * @return the session totals
     */
    static Session session()          { return session; }

    /**
     * The logged-in player's account, or null.
     *
     * @return the account, or null
     */
    static Account account() { return accounts.getCurrentAccount(); }

    /**
     * Returns the logged-in player's progress.
     *
     * @return the progress, or null if nobody is logged in
     */
    static Progress progress() {
        Account a = account();
        return a == null ? null : a.getProgress();
    }

    /**
     * Returns the logged-in player's statistics.
     *
     * @return the statistics, or null if nobody is logged in
     */
    static Statistics stats() {
        Account a = account();
        return a == null ? null : a.getStatistics();
    }

    /**
     * Logs in and loads the player's saved difficulty and sound setting into the UI.
     *
     * @param user the username
     * @param pass the password
     * @return true if the login worked
     */
    static boolean login(String user, String pass) {
        if (!accounts.login(user, pass)) return false;
        session = new Session();
        Progress p = progress();
        Main.user = account().getCredentials().getUsername();
        Main.difficulty = p.getDifficulty() == null ? 0 : p.getDifficulty().ordinal();
        Main.soundOn = p.getSettings() == null || p.getSettings().isSoundEnabled();
        return true;
    }

    /** Saves the player's progress, logs them out and starts a new session. */
    static void logout() {
        save();
        accounts.logout();
        session = new Session();
    }

    /**
     * Writes the player's progress, statistics and settings to their JSON files.
     *
     * @return true if the files were written
     */
    static boolean save() {
        try {
            accounts.saveCurrentProgress();
            return true;
        } catch (UncheckedIOException e) {
            return false;
        }
    }

    /**
     * The difficulty enum matching the UI's difficulty index (Normal, Medium, Hardcore).
     *
     * @param index the UI difficulty index
     * @return the difficulty
     */
    static Difficulty difficulty(int index) {
        Difficulty[] all = Difficulty.values();
        return all[Math.max(0, Math.min(all.length - 1, index))];
    }

    /** Saves the UI difficulty and sound choices into the player's progress. */
    static void saveSettings() {
        Progress p = progress();
        if (p == null) return;
        p.setDifficulty(difficulty(Main.difficulty));
        if (p.getSettings() != null) p.getSettings().setSoundEnabled(Main.soundOn);
        save();
    }

    // ---------- levels ----------

    /**
     * Highest level the player may start (1..5).
     *
     * @return the level number
     */
    static int unlockedLevel() {
        Progress p = progress();
        if (p == null) return 1;
        return Math.max(1, Math.min(Level.MAX_LEVEL, p.getCurrentLevel()));
    }

    /**
     * Checks whether the player has cleared a level.
     *
     * @param level the level number
     * @return true if it is cleared
     */
    static boolean isCleared(int level) {
        Progress p = progress();
        return p != null && p.getCompletedLevels().contains(level);
    }

    /**
     * Counts how many of levels 1 to 5 the player has cleared.
     *
     * @return the number cleared
     */
    static int clearedCount() {
        Progress p = progress();
        return p == null ? 0 : (int) p.getCompletedLevels().stream().filter(l -> l >= 1 && l <= Level.MAX_LEVEL).count();
    }

    /**
     * Sum of the player's best score on every level.
     *
     * @return the total
     */
    static int totalBestPoints() {
        return totalBestPoints(progress());
    }

    /**
     * Sum of the best score on every level in any player's progress, used when a parent views an account.
     *
     * @param p the progress to add up, may be null
     * @return the total, or 0 if there is no progress
     */
    static int totalBestPoints(Progress p) {
        if (p == null) return 0;
        int total = 0;
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) total += p.getHighScore(lv);
        return total;
    }

    /**
     * Returns a level's planet name.
     *
     * @param level the level number
     * @return the name, such as "Moon"
     */
    static String name(int level) {
        return NAMES[Math.max(0, Math.min(NAMES.length - 1, level))];
    }

    /**
     * Which of the three drawn planets (1 Moon, 2 Mars, 3 Saturn) a level uses.
     *
     * @param level the level number
     * @return 1, 2 or 3
     */
    static int art(int level) {
        switch (level) {
            case 4: return 1;    // Neptune: icy Moon art, tinted blue
            case 5: return 2;    // Titan: Mars art, tinted purple
            default: return Math.max(1, Math.min(3, level));
        }
    }

    /**
     * Colour shift that makes reused art look like a new planet, or null.
     *
     * @param level the level number
     * @return the colour shift, or null if the level uses its art as drawn
     */
    static ColorAdjust tint(int level) {
        switch (level) {
            case 4: return new ColorAdjust(-0.45, 0.35, 0, 0);
            case 5: return new ColorAdjust(0.75, 0.1, -0.1, 0);
            default: return null;
        }
    }

    /**
     * Applies {@link #tint(int)} to a node, keeping any effect it already has underneath.
     *
     * <p>A Canvas (the sky and the ground) gets the tint painted into its pixels once, instead of keeping a
     * live colour effect. A live effect on a full-screen picture is re-run every frame that anything moves
     * in front of it, which was part of the lag on levels 4 and 5. It looks the same either way.</p>
     *
     * @param <T>   the node type
     * @param node  the node to tint
     * @param level the level number
     * @return the same node
     */
    static <T extends Node> T tinted(T node, int level) {
        ColorAdjust t = tint(level);
        if (t != null) {
            Effect old = node.getEffect();
            if (old != null) t.setInput(old);
            node.setEffect(t);
            if (node instanceof Canvas c) bake(c);
        }
        return node;
    }

    /**
     * Replaces a canvas's effect with its result: draws the canvas (with the effect) back into itself.
     *
     * @param c the canvas
     */
    private static void bake(Canvas c) {
        SnapshotParameters p = new SnapshotParameters();
        p.setFill(Color.TRANSPARENT);
        WritableImage img = c.snapshot(p, null);
        c.setEffect(null);
        GraphicsContext g = c.getGraphicsContext2D();
        g.clearRect(0, 0, c.getWidth(), c.getHeight());
        g.drawImage(img, 0, 0, c.getWidth(), c.getHeight());
    }

    // ---------- session stats ----------

    /**
     * Adds one finished attempt to the session totals.
     *
     * @param s            the attempt's results
     * @param powerUpsUsed how many power-ups were used
     * @param bossDefeated true if the boss was beaten
     */
    static void recordSession(LevelSummary s, int powerUpsUsed, boolean bossDefeated) {
        session.points += s.score();
        session.errors += s.errorCount();
        session.words += s.asteroidsDestroyed();
        session.seconds += s.secondsPlayed();
        session.wpmTime += s.wpm() * s.secondsPlayed();
        session.accuracyTime += s.accuracy() * s.secondsPlayed();
        session.bestWpm = Math.max(session.bestWpm, s.wpm());
        session.boosters += powerUpsUsed;
        if (bossDefeated) session.bosses++;
    }

    /**
     * Formats seconds as "1h 05m".
     *
     * @param seconds the time in seconds
     * @return the formatted time
     */
    static String time(double seconds) {
        long m = Math.round(seconds / 60.0);
        return (m / 60) + "h " + String.format("%02d", m % 60) + "m";
    }

    /**
     * The global high-score board, or an empty one if it cannot be read.
     *
     * @return the board
     */
    static HighScoreBoard highScores() {
        try {
            HighScoreBoard b = repo.loadHighScores();
            return b == null ? new HighScoreBoard() : b;
        } catch (RuntimeException e) {
            return new HighScoreBoard();
        }
    }
}
