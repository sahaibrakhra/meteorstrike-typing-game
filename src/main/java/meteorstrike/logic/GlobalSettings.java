package meteorstrike.logic;

/**
 * The class stores settings that apply to the whole game, such as the
 * parental password. It is saved to data/settings.json
 *
 * issue #4
 * @author Rayan Ghazal
 */
public class GlobalSettings {
    /** The password needed to access parental controls */
    private String parentalPassword;

    /**
     * Creates settings with no parental password set yet.
     */
    public GlobalSettings() {
    }

    /**
     * Checks if a parental password has been set.
     *
     * @return true if a parental password exists
     */
    public boolean isParentalPasswordSet() {
        return parentalPassword != null && !parentalPassword.isEmpty();
    }

    /**
     * Checks if a password matches the parental password.
     *
     * @param pass the password to check
     * @return true if it matches, false otherwise
     */
    public boolean verifyParent(String pass) {
        return isParentalPasswordSet() && parentalPassword.equals(pass);
    }

    /**
     * Changes the parental password.
     *
     * @param newPass the new parental password
     */
    public void updateParentalPassword(String newPass) {
        this.parentalPassword = newPass;
    }
}