package meteorstrike.logic;

// Imports for testing
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for Level.java.
 *
 * @author Mayar Al Jawhary
 */
public class LevelTest {

    /** Level 3 gets the right speed, spawn rate, asteroids and word tier. */
    @Test
    public void constructorSetsLevelSettings() {
        Level level = new Level(3);
        // Here I added an allowed difference to avoid precision issues with floating point numbers in the test.
        assertEquals(60.0, level.getBaseSpeed(), 0.001);
        assertEquals(0.8, level.getSpawnRate(), 0.001);
        assertEquals(20, level.getRequiredAsteroids());
        assertEquals(3, level.getWordTier());
    }

    /** The level number passed in is stored. */
    @Test
    public void storesLevelNumber() {
        Level level = new Level(2);
        assertEquals(2, level.getLevelNumber());
    }

    /** Level 5 is the only boss level. */
    @Test
    public void levelFiveIsBossLevel() {
        Level level = new Level(5);
        assertTrue(level.isBossLevel());
    }

    /** Levels 0 to 4 have no boss. */
    @Test
    public void otherLevelsHaveNoBoss() {
        for (int i = 0; i <= 4; i++) {
            Level level = new Level(i);
            assertFalse(level.isBossLevel(), "Level " + i + " should not have a boss");
        }
    }

    /** Level 0 is the tutorial and uses word tier 0. */
    @Test
    public void levelZeroIsTutorial() {
        Level level = new Level(0);
        assertTrue(level.isTutorial());
        assertEquals(0, level.getWordTier());
    }

    /** Levels 1 to 5 are not the tutorial. */
    @Test
    public void otherLevelsAreNotTutorial() {
        for (int i = 1; i <= 5; i++) {
            Level level = new Level(i);
            assertFalse(level.isTutorial(), "Level " + i + " should not be the tutorial");
        }
    }

    /** Level 5 uses word tier 4. */
    @Test
    public void levelFiveUsesTierFour() {
        Level level = new Level(5);
        assertEquals(4, level.getWordTier());
    }

    /** Each difficulty returns the right multiplier. */
    @Test
    public void difficultyMultipliersAreCorrect() {
        Level level = new Level(1);
        // Same allowed difference for floating point precision issues.
        assertEquals(1.0, level.getDifficultyMultiplier(Difficulty.NORMAL), 0.001);
        assertEquals(1.25, level.getDifficultyMultiplier(Difficulty.MEDIUM), 0.001);
        assertEquals(1.5, level.getDifficultyMultiplier(Difficulty.HARDCORE), 0.001);
    }

    /** A negative level number throws. */
    @Test
    public void negativeLevelThrows() {
        try {
            new Level(-1);
            fail("Expected IllegalArgumentException for level -1");
        } catch (IllegalArgumentException e) {
            // expected
        }
    }

    /** A level number above 5 throws. */
    @Test
    public void levelAboveMaxThrows() {
        try {
            new Level(6);
            fail("Expected IllegalArgumentException for level 6");
        } catch (IllegalArgumentException e) {
            // expected
        }
    }
}