package meteorstrike.logic;

/**
 * The class groups one player's credentials, progress, and statistics into
 * a single account. Each part is saved to its own file in
 * data/players/USERNAME/
 *
 * issue #2
 * @author Rayan Ghazal
 */
public class Account {
    /** The account's login info and parental control settings */
    private Credentials credentials;

    /** The account's difficulty, level progress, and settings */
    private Progress progress;

    /** The account's typing statistics */
    private Statistics statistics;

    /**
     * Creates an account from its three parts.
     *
     * @param cred the account's credentials
     * @param prog the account's progress
     * @param stat the account's statistics
     */
    public Account(Credentials cred, Progress prog, Statistics stat) {
        this.credentials = cred;
        this.progress = prog;
        this.statistics = stat;
    }

    /**
     * Gets the account's credentials.
     *
     * @return the credentials
     */
    public Credentials getCredentials() {
        return credentials;
    }

    /**
     * Gets the account's progress.
     *
     * @return the progress
     */
    public Progress getProgress() {
        return progress;
    }

    /**
     * Gets the account's statistics.
     *
     * @return the statistics
     */
    public Statistics getStatistics() {
        return statistics;
    }
}