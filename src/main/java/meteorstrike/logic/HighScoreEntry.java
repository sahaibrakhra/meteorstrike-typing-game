package meteorstrike.logic;

/**
 * The class stores one score on the high score table: who got it and
 * how many points they scored.
 *
 * issue #4
 * @author Rayan Ghazal
 */
public class HighScoreEntry {
    /** The player who got the score */
    private String username;

    /** The score */
    private int score;

    /**
     * Creates a high score entry.
     *
     * @param user the player who got the score
     * @param score the score
     */
    public HighScoreEntry(String user, int score) {
        this.username = user;
        this.score = score;
    }

    /**
     * Gets the score.
     *
     * @return the score
     */
    public int getScore() {
        return score;
    }

    /**
     * Gets the player who got the score.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }
}