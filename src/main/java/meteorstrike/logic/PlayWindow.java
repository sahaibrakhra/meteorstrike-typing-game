package meteorstrike.logic;

import java.time.LocalTime;
import java.util.Locale;

/**
 * The hours of the day a parent allows an account to play, such as 4 PM to
 * 8 PM, checked against the computer's local time. A window whose end is
 * earlier than its start crosses midnight, so 8 PM to 7 AM allows the evening
 * and the early morning. The start is allowed and the end is not, so a 4 PM to
 * 8 PM window allows 4:00 PM up to 7:59 PM.
 *
 * <p>Times are stored as minutes after midnight so the window saves to JSON
 * as two plain numbers.</p>
 *
 * @author Ettore Woods
 */
public class PlayWindow {

    /** Minutes in one day. */
    private static final int MINUTES_PER_DAY = 24 * 60;

    /** When play is first allowed, in minutes after midnight (0 to 1439). */
    private int startMinute;

    /** When play stops being allowed, in minutes after midnight (0 to 1439). */
    private int endMinute;

    /**
     * Creates a window from a start time to an end time.
     *
     * @param start when play is first allowed
     * @param end   when play stops being allowed; earlier than start to cross midnight
     * @throws IllegalArgumentException if either time is null or they are the same minute
     */
    public PlayWindow(LocalTime start, LocalTime end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Start and end times are required.");
        }
        int s = toMinute(start);
        int e = toMinute(end);
        if (s == e) {
            throw new IllegalArgumentException("Start and end times must be different.");
        }
        this.startMinute = s;
        this.endMinute = e;
    }

    /**
     * Gets when play is first allowed each day.
     *
     * @return the start time
     */
    public LocalTime getStart() {
        return toTime(startMinute);
    }

    /**
     * Gets when play stops being allowed each day.
     *
     * @return the end time
     */
    public LocalTime getEnd() {
        return toTime(endMinute);
    }

    /**
     * Checks whether the window runs past midnight, such as 8 PM to 7 AM.
     *
     * @return true if the end is earlier in the day than the start
     */
    public boolean crossesMidnight() {
        return normalize(endMinute) < normalize(startMinute);
    }

    /**
     * Checks whether play is allowed at a time of day. Seconds are ignored.
     *
     * @param now the local time to check
     * @return true if now is inside the window
     * @throws IllegalArgumentException if now is null
     */
    public boolean allows(LocalTime now) {
        if (now == null) {
            throw new IllegalArgumentException("Time cannot be null.");
        }
        int m = toMinute(now);
        int s = normalize(startMinute);
        int e = normalize(endMinute);
        if (s < e) {
            return m >= s && m < e;
        }
        // Crosses midnight: allowed late in the day or early in the next
        return m >= s || m < e;
    }

    /**
     * Writes the window for people, such as "4:00 PM to 8:00 PM".
     *
     * @return the window as text
     */
    @Override
    public String toString() {
        return format(getStart()) + " to " + format(getEnd());
    }

    /**
     * Writes a time of day on a 12-hour clock, such as "4:00 PM".
     *
     * @param time the time to write
     * @return the time as text
     */
    public static String format(LocalTime time) {
        int h = time.getHour() % 12 == 0 ? 12 : time.getHour() % 12;
        return String.format(Locale.ROOT, "%d:%02d %s", h, time.getMinute(), time.getHour() < 12 ? "AM" : "PM");
    }

    /**
     * Reads a time of day typed by a parent. Accepts a 24-hour time such as
     * "16:00" or "16", or a 12-hour time such as "4 PM", "4pm" or "4:30 p.m.".
     *
     * @param text the typed time
     * @return the time
     * @throws IllegalArgumentException if the text is not a time of day
     */
    public static LocalTime parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Type a time, such as 4 PM or 16:00.");
        }
        String t = text.trim().toLowerCase(Locale.ROOT).replace(".", "").replace(" ", "");
        Boolean pm = null;
        if (t.endsWith("am") || t.endsWith("pm")) {
            pm = t.endsWith("pm");
            t = t.substring(0, t.length() - 2);
        }
        String[] parts = t.split(":", -1);
        int hour;
        int minute = 0;
        try {
            if (parts.length > 2 || parts[0].isEmpty()) {
                throw new NumberFormatException();
            }
            hour = Integer.parseInt(parts[0]);
            if (parts.length == 2) {
                if (parts[1].length() != 2) {
                    throw new NumberFormatException();
                }
                minute = Integer.parseInt(parts[1]);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + text.trim() + "\" is not a time. Try 4 PM or 16:00.");
        }
        if (pm != null) {
            if (hour < 1 || hour > 12) {
                throw new IllegalArgumentException("Hours go from 1 to 12 with AM or PM.");
            }
            hour = hour % 12 + (pm ? 12 : 0);
        }
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("\"" + text.trim() + "\" is not a time of day.");
        }
        return LocalTime.of(hour, minute);
    }

    /**
     * Converts a time to minutes after midnight, dropping seconds.
     *
     * @param time the time
     * @return minutes after midnight (0 to 1439)
     */
    private static int toMinute(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    /**
     * Converts minutes after midnight back to a time.
     *
     * @param minute minutes after midnight, wrapped into one day if out of range
     * @return the time
     */
    private static LocalTime toTime(int minute) {
        int m = normalize(minute);
        return LocalTime.of(m / 60, m % 60);
    }

    /**
     * Wraps a minute count into one day, so a hand-edited save file cannot
     * break the checks.
     *
     * @param minute any minute count
     * @return the same time of day, from 0 to 1439
     */
    private static int normalize(int minute) {
        return Math.floorMod(minute, MINUTES_PER_DAY);
    }
}
