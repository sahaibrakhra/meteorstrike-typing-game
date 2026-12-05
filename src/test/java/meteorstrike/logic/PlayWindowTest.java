package meteorstrike.logic;

import java.nio.file.Path;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for PlayWindow, the hours of the day a parent allows an account
 * to play, and for how Credentials and AccountManager use it.
 *
 * @author Ettore Woods
 */
public class PlayWindowTest {

    /** A password that follows the password rules. */
    private static final String PASS = "typ!ng#1";

    /** A temporary folder that JUnit creates and deletes for each test. */
    @TempDir
    Path tempDir;

    /**
     * Shortcut for a time of day.
     *
     * @param h hour (0 to 23)
     * @param m minute
     * @return the time
     */
    private static LocalTime at(int h, int m) {
        return LocalTime.of(h, m);
    }

    /** A daytime window allows its start and the minutes up to its end, but not the end itself. */
    @Test
    public void daytimeWindowBoundaries() {
        PlayWindow w = new PlayWindow(at(16, 0), at(20, 0));
        assertFalse(w.crossesMidnight());
        assertFalse(w.allows(at(15, 59)));
        assertTrue(w.allows(at(16, 0)));
        assertTrue(w.allows(at(19, 59)));
        assertFalse(w.allows(at(20, 0)));
        assertFalse(w.allows(at(3, 0)));
    }

    /** A window whose end is before its start crosses midnight. */
    @Test
    public void overnightWindowCrossesMidnight() {
        PlayWindow w = new PlayWindow(at(20, 0), at(7, 0));
        assertTrue(w.crossesMidnight());
        assertTrue(w.allows(at(20, 0)));
        assertTrue(w.allows(at(23, 59)));
        assertTrue(w.allows(at(0, 0)));
        assertTrue(w.allows(at(6, 59)));
        assertFalse(w.allows(at(7, 0)));
        assertFalse(w.allows(at(12, 0)));
        assertFalse(w.allows(at(19, 59)));
    }

    /** Seconds are ignored, so the last allowed minute is allowed all the way through. */
    @Test
    public void secondsAreIgnored() {
        PlayWindow w = new PlayWindow(at(16, 0), at(20, 0));
        assertTrue(w.allows(LocalTime.of(19, 59, 59)));
    }

    /** Missing or equal times are refused. */
    @Test
    public void invalidWindowsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new PlayWindow(null, at(8, 0)));
        assertThrows(IllegalArgumentException.class, () -> new PlayWindow(at(8, 0), null));
        assertThrows(IllegalArgumentException.class, () -> new PlayWindow(at(8, 0), at(8, 0)));
        assertThrows(IllegalArgumentException.class, () -> new PlayWindow(at(8, 0), at(9, 0)).allows(null));
    }

    /** Times a parent types in 12- or 24-hour form are read correctly. */
    @Test
    public void parsesTypedTimes() {
        assertEquals(at(16, 0), PlayWindow.parse("4 PM"));
        assertEquals(at(16, 0), PlayWindow.parse("4pm"));
        assertEquals(at(16, 30), PlayWindow.parse("4:30 p.m."));
        assertEquals(at(0, 0), PlayWindow.parse("12 am"));
        assertEquals(at(12, 15), PlayWindow.parse("12:15 PM"));
        assertEquals(at(16, 0), PlayWindow.parse("16:00"));
        assertEquals(at(7, 0), PlayWindow.parse(" 7 "));
        assertEquals(at(0, 5), PlayWindow.parse("0:05"));
    }

    /** Text that is not a time of day is refused with a message. */
    @Test
    public void rejectsBadTimes() {
        for (String bad : new String[]{null, "", "  ", "abc", "25:00", "13 pm", "0 am", "4:7", "4:60", "1:2:3", ":30"}) {
            assertThrows(IllegalArgumentException.class, () -> PlayWindow.parse(bad), String.valueOf(bad));
        }
    }

    /** The window is shown on a 12-hour clock. */
    @Test
    public void formatsForPeople() {
        assertEquals("4:00 PM to 8:00 PM", new PlayWindow(at(16, 0), at(20, 0)).toString());
        assertEquals("12:00 AM", PlayWindow.format(at(0, 0)));
        assertEquals("12:30 PM", PlayWindow.format(at(12, 30)));
        assertEquals("9:05 AM", PlayWindow.format(at(9, 5)));
    }

    /** Credentials with no window allow play at any time. */
    @Test
    public void credentialsWithoutWindowAllowAnyTime() {
        Credentials c = new Credentials("turtle", PASS);
        assertNull(c.getPlayWindow());
        assertTrue(c.isPlayAllowedAt(at(3, 0)));
        c.setPlayWindow(new PlayWindow(at(16, 0), at(20, 0)));
        assertFalse(c.isPlayAllowedAt(at(3, 0)));
        assertTrue(c.isPlayAllowedAt(at(17, 0)));
        c.setPlayWindow(null);
        assertTrue(c.isPlayAllowedAt(at(3, 0)));
    }

    /** A parent sets the window, it is saved with the account and the player is checked against it. */
    @Test
    public void parentSetsWindowAndItIsSaved() {
        JsonDataRepository repo = new JsonDataRepository(tempDir.toString());
        AccountManager manager = new AccountManager(repo);
        manager.setupParentalPassword("teacher123");
        manager.loginParent("teacher123");
        manager.createAccount("turtle", PASS, true);
        manager.setPlayWindow("turtle", new PlayWindow(at(20, 0), at(7, 0)));

        PlayWindow saved = repo.loadAccount("turtle").getCredentials().getPlayWindow();
        assertEquals(at(20, 0), saved.getStart());
        assertEquals(at(7, 0), saved.getEnd());

        AccountManager player = new AccountManager(repo);
        assertFalse(player.isOutsidePlayWindow(at(12, 0)), "nobody logged in");
        assertTrue(player.login("turtle", PASS));
        assertTrue(player.isOutsidePlayWindow(at(12, 0)));
        assertFalse(player.isOutsidePlayWindow(at(23, 0)));
        assertFalse(player.isOutsidePlayWindow(at(1, 0)));

        manager.setPlayWindow("turtle", null);
        assertNull(repo.loadAccount("turtle").getCredentials().getPlayWindow());
    }

    /** Only a parent can set the window. */
    @Test
    public void playersCannotSetWindow() {
        AccountManager manager = new AccountManager(new JsonDataRepository(tempDir.toString()));
        manager.createAccount("turtle", PASS);
        assertThrows(IllegalStateException.class,
                () -> manager.setPlayWindow("turtle", new PlayWindow(at(16, 0), at(20, 0))));
    }
}
