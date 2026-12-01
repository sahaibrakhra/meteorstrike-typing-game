package meteorstrike.logic;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

/**
 * Unit tests for the Credentials class.
 *
 * issue #2
 * @author Rayan Ghazal
 */
public class CredentialsTest {

    /**
     * Checks that the constructor saves the username and password.
     */
    @Test
    public void constructorSetsUsernameAndPassword() {
        Credentials creds = new Credentials("turtle", "typing123");
        assertEquals("turtle", creds.getUsername());
        assertTrue(creds.verifyPassword("typing123"));
    }

    /**
     * Checks that a new account starts with parental controls and the
     * time limit turned off.
     */
    @Test
    public void newAccountStartsWithControlsOff() {
        Credentials creds = new Credentials("turtle", "typing123");
        assertFalse(creds.isParentalEnabled());
        assertFalse(creds.isPlayTimeLimited());
        assertEquals(0, creds.getPlayTimeLimit());
    }

    /**
     * Checks that a wrong or null password is rejected.
     */
    @Test
    public void verifyPasswordRejectsWrongPassword() {
        Credentials creds = new Credentials("turtle", "typing123");
        assertFalse(creds.verifyPassword("wrong"));
        assertFalse(creds.verifyPassword(null));
    }

    /**
     * Checks that changing the password replaces the old one.
     */
    @Test
    public void setPasswordReplacesOldPassword() {
        Credentials creds = new Credentials("turtle", "typing123");
        creds.setPassword("newpass");
        assertTrue(creds.verifyPassword("newpass"));
        assertFalse(creds.verifyPassword("typing123"));
    }

    /**
     * Checks that a valid play time limit is saved.
     */
    @Test
    public void setPlayTimeLimitSavesMinutes() {
        Credentials creds = new Credentials("turtle", "typing123");
        creds.setPlayTimeLimited(true);
        creds.setPlayTimeLimit(60);
        assertTrue(creds.isPlayTimeLimited());
        assertEquals(60, creds.getPlayTimeLimit());
    }

    /**
     * Checks that a negative play time limit is not allowed.
     */
    @Test
    public void setPlayTimeLimitRejectsNegative() {
        Credentials creds = new Credentials("turtle", "typing123");
        assertThrows(IllegalArgumentException.class, () -> creds.setPlayTimeLimit(-5));
    }

    /**
     * Checks that the JSON field names match credentials.json in the
     * design doc.
     */
    @Test
    public void jsonFieldNamesMatchFileFormat() {
        Credentials creds = new Credentials("turtle", "typing123");
        JsonObject json = new Gson().toJsonTree(creds).getAsJsonObject();
        assertTrue(json.has("username"));
        assertTrue(json.has("password"));
        assertTrue(json.has("parentalControls"));
        assertTrue(json.has("playTimeLimitEnabled"));
        assertTrue(json.has("playTimeLimitMinutes"));
    }

    
    /**
     * Checks that play time adds up during the same day.
     */
    @Test
    public void playTimeAddsUpSameDay() {
        Credentials creds = new Credentials("turtle", "typing123");
        LocalDate day = LocalDate.of(2026, 12, 1);
        creds.addPlayTime(600, day);
        creds.addPlayTime(300, day);
        assertEquals(900, creds.getPlayTimeUsed(day));
    }

    /**
     * Checks that a daily count starts over the next day.
     */
    @Test
    public void dailyPlayTimeStartsOverNextDay() {
        Credentials creds = new Credentials("turtle", "typing123");
        LocalDate day = LocalDate.of(2026, 12, 1);
        creds.addPlayTime(600, day);
        assertEquals(0, creds.getPlayTimeUsed(day.plusDays(1)));
    }

    /**
     * Checks that a weekly count lasts 7 days.
     */
    @Test
    public void weeklyPlayTimeLastsSevenDays() {
        Credentials creds = new Credentials("turtle", "typing123");
        creds.setPlayTimeLimitPeriod(Credentials.LimitPeriod.WEEKLY);
        LocalDate day = LocalDate.of(2026, 12, 1);
        creds.addPlayTime(600, day);
        assertEquals(600, creds.getPlayTimeUsed(day.plusDays(6)));
        assertEquals(0, creds.getPlayTimeUsed(day.plusDays(7)));
    }

    /**
     * Checks that an older credentials file without the new fields still
     * loads with a daily limit period.
     */
    @Test
    public void oldJsonDefaultsToDaily() {
        String json = "{ \"username\": \"turtle\", \"password\": \"typing123\" }";
        Credentials creds = new Gson().fromJson(json, Credentials.class);
        assertEquals(Credentials.LimitPeriod.DAILY, creds.getPlayTimeLimitPeriod());
        assertEquals(0, creds.getPlayTimeUsed(LocalDate.of(2026, 12, 1)));
    }
}