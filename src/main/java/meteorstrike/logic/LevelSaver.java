package meteorstrike.logic;
 
import java.io.UncheckedIOException;
 
/**
 * Saves the results of a level when it ends (issue: save progress after a
 * level). It updates the logged in player's statistics, progress and best
 * scores, adds the score to the high score table, and then autosaves.
 *
 * <p>The UI calls {@link #saveLevelResult(GameLoop)} once the game loop
 * reaches GAME_OVER or LEVEL_CLEARED. While it runs the UI can show
 * "saving...", and when it returns true, "Game successfully saved." (FR 77).
 * If it returns false the data could not be written, and the UI can show an
 * error instead of crashing (NFR 26).</p>
 *
 * <p>What gets saved (FR 76, 78, 83, 84, 102-108):</p>
 * <ul>
 *   <li>Statistics: WPM, accuracy, errors, asteroids destroyed as words
 *       typed, time played, power-ups used and bosses defeated.</li>
 *   <li>Progress: the player's best score on the level, and the next level
 *       is unlocked if this one was cleared.</li>
 *   <li>High scores: the score goes on the level's table when it beats the
 *       player's own best on that level.</li>
 *   <li>Play time, for the parental play time limit.</li>
 * </ul>
 *
 * <p>The tutorial is practice and saves nothing.</p>
 *
 * <p>Parts of this file were generated with Claude.</p>
 *
 * @author Ettore Woods
 */
public class LevelSaver {
 
    /** Gives the logged in account and saves it. */
    private final AccountManager accountManager;
 
    /** Loads and saves the high score table. */
    private final DataRepository dataRepo;
 
    /**
     * Creates a saver that uses the same repository as the account manager.
     *
     * @param accountManager the manager holding the logged in account
     * @param dataRepo       where the high score table is saved
     * @throws IllegalArgumentException if either is null
     */
    public LevelSaver(AccountManager accountManager, DataRepository dataRepo) {
        if (accountManager == null || dataRepo == null) {
            throw new IllegalArgumentException("accountManager and dataRepo must not be null");
        }
        this.accountManager = accountManager;
        this.dataRepo = dataRepo;
    }
 
    /**
     * Records and saves the results of a finished level.
     *
     * @param loop the game loop of the level that just ended
     * @return true if everything was saved, false if nothing needed saving
     *         (tutorial) or a file could not be written
     * @throws IllegalArgumentException if loop is null
     * @throws IllegalStateException if the level has not ended or nobody is logged in
     */
    public boolean saveLevelResult(GameLoop loop) {
        if (loop == null) {
            throw new IllegalArgumentException("loop must not be null");
        }
        GameState state = loop.getState();
        if (state != GameState.GAME_OVER && state != GameState.LEVEL_CLEARED) {
            throw new IllegalStateException("The level has not ended yet");
        }
        return saveLevelResult(loop.getLevel().getLevelNumber(), loop.createSummary(),
                state == GameState.LEVEL_CLEARED, loop.getPowerUpsUsed(), loop.isBossDefeated());
    }
 
    /**
     * Records and saves the results of a finished level, from raw values.
     *
     * @param levelNumber  the level that was played
     * @param summary      the results of the attempt
     * @param cleared      true if the level was cleared, false if it was lost
     * @param powerUpsUsed how many power-ups the player used
     * @param bossDefeated true if the player beat the boss
     * @return true if everything was saved, false if nothing needed saving
     *         (tutorial) or a file could not be written
     * @throws IllegalArgumentException if summary is null
     * @throws IllegalStateException if nobody is logged in
     */
    public boolean saveLevelResult(int levelNumber, LevelSummary summary, boolean cleared,
                                   int powerUpsUsed, boolean bossDefeated) {
        if (summary == null) {
            throw new IllegalArgumentException("summary must not be null");
        }
        Account account = accountManager.getCurrentAccount();
        if (account == null) {
            throw new IllegalStateException("No player is logged in");
        }
        if (levelNumber == Level.TUTORIAL_LEVEL) {
            return false;
        }
        int seconds = (int) Math.round(summary.secondsPlayed());
 
        updateStatistics(account.getStatistics(), levelNumber, summary, seconds,
                powerUpsUsed, bossDefeated);
        boolean newPersonalBest = updateProgress(account.getProgress(), levelNumber,
                summary.score(), cleared);
 
        try {
            if (newPersonalBest) {
                HighScoreBoard board = dataRepo.loadHighScores();
                board.addScore(String.valueOf(levelNumber),
                        new HighScoreEntry(account.getCredentials().getUsername(), summary.score()));
                dataRepo.saveHighScores(board);
            }
            // addPlayTime also saves the whole account, which is the autosave
            accountManager.addPlayTime(seconds);
        } catch (UncheckedIOException e) {
            return false;
        }
        return true;
    }
 
    /**
     * Adds this attempt to the player's lifetime statistics.
     *
     * @param stats        the player's statistics
     * @param levelNumber  the level played
     * @param summary      the results of the attempt
     * @param seconds      the time played, in whole seconds
     * @param powerUpsUsed how many power-ups were used
     * @param bossDefeated true if the boss was beaten
     */
    private void updateStatistics(Statistics stats, int levelNumber, LevelSummary summary,
                                  int seconds, int powerUpsUsed, boolean bossDefeated) {
        // FR 102: words typed are counted as asteroids destroyed
        stats.recordSession(levelNumber, summary.wpm(), summary.accuracy(),
                summary.errorCount(), summary.asteroidsDestroyed(), seconds);
        for (int i = 0; i < powerUpsUsed; i++) {
            stats.recordBoosterUsed();
        }
        if (bossDefeated) {
            stats.recordBossDefeated();
        }
    }
 
    /**
     * Updates the player's best score and unlocks the next level if this
     * one was cleared. Replaying an earlier level marks it complete without
     * moving the player back.
     *
     * @param progress    the player's progress
     * @param levelNumber the level played
     * @param score       the final score
     * @param cleared     true if the level was cleared
     * @return true if the score beat the player's best on this level
     */
    private boolean updateProgress(Progress progress, int levelNumber, int score, boolean cleared) {
        boolean newBest = score > progress.getHighScore(levelNumber);
        progress.addHighScore(levelNumber, score);
        if (!cleared) {
            return newBest;
        }
        if (levelNumber == progress.getCurrentLevel() && levelNumber < Level.MAX_LEVEL) {
            progress.unlockNextLevel();
        } else if (!progress.getCompletedLevels().contains(levelNumber)) {
            progress.getCompletedLevels().add(levelNumber);
        }
        return newBest;
    }
}
 