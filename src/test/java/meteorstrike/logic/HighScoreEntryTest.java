package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the HighScoreEntry class.
 *
 * issue #4
 * @author Rayan Ghazal
 */
public class HighScoreEntryTest {

    /**
     * Checks that the constructor saves the username and score.
     */
    @Test
    public void constructorSetsUsernameAndScore() {
        HighScoreEntry entry = new HighScoreEntry("turtle", 1250);
        assertEquals("turtle", entry.getUsername());
        assertEquals(1250, entry.getScore());
    }
}