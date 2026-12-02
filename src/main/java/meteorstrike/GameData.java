package meteorstrike;

import javafx.scene.Node;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Effect;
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
 * <p>Parts of this file were generated with Claude (Anthropic).</p>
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

    private static JsonDataRepository repo;
    private static AccountManager accounts;
    private static LevelSaver saver;
    private static WordBank words;

    /** This login session's totals, for the SESSION tab on the Stats screen. */
    static final class Session {
        int points, errors, words, bosses, boosters;
        double seconds, bestWpm, wpmTime, accuracyTime;

        double averageWpm() { return seconds > 0 ? wpmTime / seconds : 0; }
        double accuracy()   { return seconds > 0 ? accuracyTime / seconds : 0; }
    }

    private static Session session = new Session();

    private GameData() {}

    /** Loads the repository and the word bank. Called once when the window opens. */
    static void init() {
        repo = new JsonDataRepository(DATA_FOLDER);
        accounts = new AccountManager(repo);
        saver = new LevelSaver(accounts, repo);
        words = new WordBank();
        words.loadBank(WORD_FILE);
    }

    static AccountManager accounts() { return accounts; }
    static JsonDataRepository repo()  { return repo; }
    static LevelSaver saver()         { return saver; }
    static WordBank words()           { return words; }
    static Session session()          { return session; }

    /** The logged-in player's account, or null. */
    static Account account() { return accounts.getCurrentAccount(); }

    static Progress progress() {
        Account a = account();
        return a == null ? null : a.getProgress();
    }

    static Statistics stats() {
        Account a = account();
        return a == null ? null : a.getStatistics();
    }

    /** Logs in and loads the player's saved difficulty and sound setting into the UI. */
    static boolean login(String user, String pass) {
        if (!accounts.login(user, pass)) return false;
        session = new Session();
        Progress p = progress();
        Main.user = account().getCredentials().getUsername();
        Main.difficulty = p.getDifficulty() == null ? 0 : p.getDifficulty().ordinal();
        Main.soundOn = p.getSettings() == null || p.getSettings().isSoundEnabled();
        return true;
    }

    static void logout() {
        save();
        accounts.logout();
        session = new Session();
    }

    /** Writes the player's progress, statistics and settings to their JSON files. */
    static boolean save() {
        try {
            accounts.saveCurrentProgress();
            return true;
        } catch (UncheckedIOException e) {
            return false;
        }
    }

    /** The difficulty enum matching the UI's difficulty index (Normal, Medium, Hardcore). */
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

    /** Highest level the player may start (1..5). */
    static int unlockedLevel() {
        Progress p = progress();
        if (p == null) return 1;
        return Math.max(1, Math.min(Level.MAX_LEVEL, p.getCurrentLevel()));
    }

    static boolean isCleared(int level) {
        Progress p = progress();
        return p != null && p.getCompletedLevels().contains(level);
    }

    static int clearedCount() {
        Progress p = progress();
        return p == null ? 0 : (int) p.getCompletedLevels().stream().filter(l -> l >= 1 && l <= Level.MAX_LEVEL).count();
    }

    /** Sum of the player's best score on every level. */
    static int totalBestPoints() {
        Progress p = progress();
        if (p == null) return 0;
        int total = 0;
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) total += p.getHighScore(lv);
        return total;
    }

    static String name(int level) {
        return NAMES[Math.max(0, Math.min(NAMES.length - 1, level))];
    }

    /** Which of the three drawn planets (1 Moon, 2 Mars, 3 Saturn) a level uses. */
    static int art(int level) {
        switch (level) {
            case 4: return 1;    // Neptune: icy Moon art, tinted blue
            case 5: return 2;    // Titan: Mars art, tinted purple
            default: return Math.max(1, Math.min(3, level));
        }
    }

    /** Colour shift that makes reused art look like a new planet, or null. */
    static ColorAdjust tint(int level) {
        switch (level) {
            case 4: return new ColorAdjust(-0.45, 0.35, 0, 0);
            case 5: return new ColorAdjust(0.75, 0.1, -0.1, 0);
            default: return null;
        }
    }

    /** Applies {@link #tint(int)} to a node, keeping any effect it already has underneath. */
    static <T extends Node> T tinted(T node, int level) {
        ColorAdjust t = tint(level);
        if (t != null) {
            Effect old = node.getEffect();
            if (old != null) t.setInput(old);
            node.setEffect(t);
        }
        return node;
    }

    // ---------- session stats ----------

    /** Adds one finished attempt to the session totals. */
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

    /** Formats seconds as "1h 05m". */
    static String time(double seconds) {
        long m = Math.round(seconds / 60.0);
        return (m / 60) + "h " + String.format("%02d", m % 60) + "m";
    }

    /** The global high-score board, or an empty one if it cannot be read. */
    static HighScoreBoard highScores() {
        try {
            HighScoreBoard b = repo.loadHighScores();
            return b == null ? new HighScoreBoard() : b;
        } catch (RuntimeException e) {
            return new HighScoreBoard();
        }
    }
}
