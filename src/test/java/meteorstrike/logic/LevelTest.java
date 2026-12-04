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
        assertEquals(33.0, level.getBaseSpeed(), 0.001);
        assertEquals(5.0, level.getSpawnRate(), 0.001);
        assertEquals(4, level.getMaxOnScreen());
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
        assertEquals(1.0, level.getDifficultyMultiplier(Difficulty.MEDIUM), 0.001);
        assertEquals(1.0, level.getDifficultyMultiplier(Difficulty.HARDCORE), 0.001);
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

    /** Every level caps how many asteroids can fall at once, and the cap never shrinks. */
    @Test
    public void onScreenCapRisesWithLevel() {
        int previous = 0;
        for (int i = Level.TUTORIAL_LEVEL; i <= Level.MAX_LEVEL; i++) {
            int cap = new Level(i).getMaxOnScreen();
            assertTrue(cap >= 1, "Level " + i + " needs a cap of at least 1");
            assertTrue(cap >= previous, "Level " + i + " cap should not be lower than the level before");
            previous = cap;
        }
    }

    /** Spawns are spaced out more on the later levels, which have longer words. */
    @Test
    public void spawnGapGrowsWithWordLength() {
        assertTrue(new Level(5).getSpawnRate() > new Level(1).getSpawnRate());
    }

    /** Easy keeps no minimum on screen; Normal keeps 2 and Hardcore 3, never above the cap. */
    @Test
    public void minOnScreenByDifficulty() {
        for (int i = 1; i <= Level.MAX_LEVEL; i++) {
            Level level = new Level(i);
            assertEquals(0, level.getMinOnScreen(Difficulty.NORMAL), "Easy must stay unchanged");
            assertEquals(Math.min(2, level.getMaxOnScreen(Difficulty.MEDIUM)), level.getMinOnScreen(Difficulty.MEDIUM));
            assertEquals(Math.min(3, level.getMaxOnScreen(Difficulty.HARDCORE)), level.getMinOnScreen(Difficulty.HARDCORE));
            assertTrue(level.getMinOnScreen(Difficulty.HARDCORE) <= level.getMaxOnScreen(Difficulty.HARDCORE));
        }
        assertEquals(0, new Level(Level.TUTORIAL_LEVEL).getMinOnScreen(Difficulty.HARDCORE));
    }

    /** Power-ups are rarer on harder difficulties; Easy keeps the old 10% chance. */
    @Test
    public void powerUpChanceFallsWithDifficulty() {
        Level level = new Level(3);
        assertEquals(0.10, level.getPowerUpChance(Difficulty.NORMAL), 0.0001);
        assertTrue(level.getPowerUpChance(Difficulty.MEDIUM) < level.getPowerUpChance(Difficulty.NORMAL));
        assertTrue(level.getPowerUpChance(Difficulty.HARDCORE) < level.getPowerUpChance(Difficulty.MEDIUM));
        assertEquals(0.10, new Level(0).getPowerUpChance(Difficulty.HARDCORE), 0.0001);
    }

    /** Only Hardcore turns off the free Mega Blast. */
    @Test
    public void pityMegaBlastOffOnlyOnHardcore() {
        Level level = new Level(2);
        assertTrue(level.givesPityMegaBlast(Difficulty.NORMAL));
        assertTrue(level.givesPityMegaBlast(Difficulty.MEDIUM));
        assertFalse(level.givesPityMegaBlast(Difficulty.HARDCORE));
    }

    /** Hardcore allows one more asteroid on screen; Easy and Normal keep the level's cap. */
    @Test
    public void onScreenCapByDifficulty() {
        Level level = new Level(3);
        assertEquals(level.getMaxOnScreen(), level.getMaxOnScreen(Difficulty.NORMAL));
        assertEquals(level.getMaxOnScreen(), level.getMaxOnScreen(Difficulty.MEDIUM));
        assertEquals(level.getMaxOnScreen() + 1, level.getMaxOnScreen(Difficulty.HARDCORE));
    }

    /** A null difficulty is rejected. */
    @Test
    public void nullDifficultyRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Level(1).getMaxOnScreen(null));
    }
}
