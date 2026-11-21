package meteorstrike.logic;

/**
 * The class stores one account's login info and parental control settings
 * and is saved to data/players/USERNAME/credentials.json
 * 
 * issue #2
 * @author Rayan Ghazal
 */
public class Credentials {
    /** The username for this account */
    private String username;

    /** The password for this account */
    private String password;

    /** Whether parental controls are on for this account */
    private boolean parentalControls;

    /** Whether a parent turned on a play time limit */
    private boolean playTimeLimitEnabled;

    /** The play time limit, in minutes */
    private int playTimeLimitMinutes;

    /**
     * Creates credentials for a new account. Parental controls and the
     * play time limit start turned off.
     *
     * @param user the account's username
     * @param pass the account's password
     */
    public Credentials(String user, String pass) {
        this.username = user;
        this.password = pass;
    }

    /**
     * Gets the account's username.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Changes the account's username.
     *
     * @param newUsername the new username
     */
    public void setUsername(String newUsername) {
        this.username = newUsername;
    }

    /**
     * Checks if a password matches this account's password.
     *
     * @param pass the password to check
     * @return true if it matches, false otherwise
     */
    public boolean verifyPassword(String pass) {
        return pass != null && pass.equals(password);
    }

    /**
     * Changes the account's password.
     *
     * @param newPass the new password
     */
    public void setPassword(String newPass) {
        this.password = newPass;
    }

    /**
     * Checks if parental controls are on.
     *
     * @return true if parental controls are on
     */
    public boolean isParentalEnabled() {
        return parentalControls;
    }

    /**
     * Turns parental controls on or off.
     *
     * @param enabled true to turn them on, false to turn them off
     */
    public void setParentalControls(boolean enabled) {
        this.parentalControls = enabled;
    }

    /**
     * Checks if a play time limit is on.
     *
     * @return true if a play time limit is on
     */
    public boolean isPlayTimeLimited() {
        return playTimeLimitEnabled;
    }

    /**
     * Turns the play time limit on or off.
     *
     * @param limited true to turn the limit on, false to turn it off
     */
    public void setPlayTimeLimited(boolean limited) {
        this.playTimeLimitEnabled = limited;
    }

    /**
     * Gets the play time limit.
     *
     * @return the limit in minutes
     */
    public int getPlayTimeLimit() {
        return playTimeLimitMinutes;
    }

    /**
     * Sets the play time limit.
     *
     * @param minutes the limit in minutes, must be 0 or more
     * @throws IllegalArgumentException if minutes is negative
     */
    public void setPlayTimeLimit(int minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("Play time limit cannot be negative.");
        }
        this.playTimeLimitMinutes = minutes;
    }
}
