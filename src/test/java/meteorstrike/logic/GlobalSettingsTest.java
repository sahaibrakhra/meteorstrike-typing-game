package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

/**
 * Unit tests for the GlobalSettings class.
 *
 * issue #4
 * @author Rayan Ghazal
 */
public class GlobalSettingsTest {

    /**
     * Checks that new settings have no parental password.
     */
    @Test
    public void noPasswordByDefault() {
        GlobalSettings settings = new GlobalSettings();
        assertFalse(settings.isParentalPasswordSet());
    }

    /**
     * Checks that verifying fails when no password is set.
     */
    @Test
    public void verifyFailsWhenNoPassword() {
        GlobalSettings settings = new GlobalSettings();
        assertFalse(settings.verifyParent("anything"));
        assertFalse(settings.verifyParent(null));
    }

    /**
     * Checks that a set password can be verified.
     */
    @Test
    public void updateThenVerify() {
        GlobalSettings settings = new GlobalSettings();
        settings.updateParentalPassword("teacher123");
        assertTrue(settings.isParentalPasswordSet());
        assertTrue(settings.verifyParent("teacher123"));
    }

    /**
     * Checks that a wrong password is rejected.
     */
    @Test
    public void wrongPasswordRejected() {
        GlobalSettings settings = new GlobalSettings();
        settings.updateParentalPassword("teacher123");
        assertFalse(settings.verifyParent("wrong"));
    }

    /**
     * Checks that the example settings.json from the design doc loads
     * correctly.
     */
    @Test
    public void loadsExampleJsonFromDesignDoc() {
        String json = "{ \"parentalPassword\": \"teacher123\" }";
        GlobalSettings settings = new Gson().fromJson(json, GlobalSettings.class);
        assertTrue(settings.verifyParent("teacher123"));
    }
}