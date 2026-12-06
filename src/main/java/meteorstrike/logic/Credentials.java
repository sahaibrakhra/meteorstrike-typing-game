package meteorstrike.logic;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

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

    /** How often the play time limit starts over */
    public enum LimitPeriod {
        /** The limit starts over every day */
        DAILY,
        /** The limit starts over every week */
        WEEKLY
    }

    /** Whether the play time limit is daily or weekly */
    private LimitPeriod playTimeLimitPeriod = LimitPeriod.DAILY;

    /** Seconds played so far in the current day or week */
    private int playTimeUsedSeconds;

    /** The date the current day or week started, as yyyy-mm-dd */
    private String playTimePeriodStart;

    /** The hours of the day this account may play, or null to allow any time */
    private PlayWindow playWindow;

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

    /**
     * Gets whether the play time limit is daily or weekly.
     *
     * @return the limit period (DAILY if none was saved)
     */
    public LimitPeriod getPlayTimeLimitPeriod() {
        if (playTimeLimitPeriod == null) {
            return LimitPeriod.DAILY;
        }
        return playTimeLimitPeriod;
    }

    /**
     * Sets whether the play time limit is daily or weekly.
     *
     * @param period the limit period
     * @throws IllegalArgumentException if period is null
     */
    public void setPlayTimeLimitPeriod(LimitPeriod period) {
        if (period == null) {
            throw new IllegalArgumentException("Limit period cannot be null.");
        }
        this.playTimeLimitPeriod = period;
    }

    /**
     * Adds time played to the current day or week. If a new day or week
     * has started, the count starts over first.
     *
     * @param seconds the seconds played, must be 0 or more
     * @param today today's date
     * @throws IllegalArgumentException if seconds is negative
     */
    public void addPlayTime(int seconds, LocalDate today) {
        if (seconds < 0) {
            throw new IllegalArgumentException("Play time cannot be negative.");
        }
        startNewPeriodIfNeeded(today);
        playTimeUsedSeconds += seconds;
    }

    /**
     * Gets the time played in the current day or week.
     *
     * @param today today's date
     * @return the seconds played in the current day or week
     */
    public int getPlayTimeUsed(LocalDate today) {
        startNewPeriodIfNeeded(today);
        return playTimeUsedSeconds;
    }

    /**
     * Gets the hours of the day this account may play.
     *
     * @return the allowed window, or null if play is allowed at any time
     */
    public PlayWindow getPlayWindow() {
        return playWindow;
    }

    /**
     * Sets the hours of the day this account may play.
     *
     * @param window the allowed window, or null to allow play at any time
     */
    public void setPlayWindow(PlayWindow window) {
        this.playWindow = window;
    }

    /**
     * Checks whether this account may play at a time of day.
     *
     * @param now the local time to check
     * @return true if no window is set or now is inside it
     */
    public boolean isPlayAllowedAt(LocalTime now) {
        return playWindow == null || playWindow.allows(now);
    }

    /**
     * Starts the count over if a new day or week has begun.
     *
     * Written with the help of AI (Claude by Anthropic).
     *
     * @param today today's date
     */
    private void startNewPeriodIfNeeded(LocalDate today) {
        LocalDate start;
        try {
            start = playTimePeriodStart == null ? null : LocalDate.parse(playTimePeriodStart);
        } catch (DateTimeParseException e) {
            start = null;
        }
        if (start == null) {
            playTimePeriodStart = today.toString();
            playTimeUsedSeconds = 0;
            return;
        }
        LocalDate nextStart = getPlayTimeLimitPeriod() == LimitPeriod.DAILY
                ? start.plusDays(1) : start.plusWeeks(1);
        if (!today.isBefore(nextStart)) {
            playTimePeriodStart = today.toString();
            playTimeUsedSeconds = 0;
        }
    }
}
