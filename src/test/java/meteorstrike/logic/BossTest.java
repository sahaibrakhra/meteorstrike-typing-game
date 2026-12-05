package meteorstrike.logic;

// Imports to help with testing
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for Boss (issue #12).
 *
 * @author Mayar Al Jawhary
 */
public class BossTest {

    /** A Normal-difficulty boss, new for each test. */
    private Boss boss;

    /** Creates a Normal-difficulty boss before each test. */
    @BeforeEach
    public void setUp() {
        boss = new Boss(Level.MAX_LEVEL, Difficulty.NORMAL, 400.0, 120.0);
    }

    /** The level constructor names the titan and sets its health from the level and difficulty. */
    @Test
    public void levelConstructorSetsScaledHealth() {
        Boss normalBoss = new Boss(1, Difficulty.NORMAL, 100.0, 50.0);
        Boss mediumBoss = new Boss(1, Difficulty.MEDIUM, 100.0, 50.0);
        Boss hardcoreBoss = new Boss(1, Difficulty.HARDCORE, 100.0, 50.0);

        assertEquals(Boss.getStartingHealthFor(1, Difficulty.NORMAL), normalBoss.getMaxHealth());
        assertEquals(normalBoss.getMaxHealth(), normalBoss.getCurrentHealth());
        assertEquals(Boss.getStartingHealthFor(1, Difficulty.MEDIUM), mediumBoss.getMaxHealth());
        assertEquals(Boss.getStartingHealthFor(1, Difficulty.HARDCORE), hardcoreBoss.getMaxHealth());
        assertTrue(mediumBoss.getMaxHealth() > normalBoss.getMaxHealth());
        assertTrue(hardcoreBoss.getMaxHealth() > mediumBoss.getMaxHealth());
        assertEquals("Moon Titan", normalBoss.getName());
        assertEquals(Boss.DEFAULT_ATTACK_DAMAGE, normalBoss.getAttackDamage());
        assertEquals(Boss.DEFAULT_ATTACK_INTERVAL_SECONDS,
                normalBoss.getAttackCooldownRemaining(), 0.001);
        assertEquals(100.0, normalBoss.getX(), 0.001);
        assertEquals(50.0, normalBoss.getY(), 0.001);
    }

    /** Every level from 1 to 5 has its own titan, and the tutorial has none. */
    @Test
    public void everyLevelHasItsOwnTitan() {
        java.util.Set<String> names = new java.util.HashSet<>();
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
            names.add(Boss.nameFor(lv));
        }
        assertEquals(Level.MAX_LEVEL, names.size());
        assertThrows(IllegalArgumentException.class, () -> Boss.nameFor(Level.TUTORIAL_LEVEL));
        assertThrows(IllegalArgumentException.class, () -> Boss.nameFor(Level.MAX_LEVEL + 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Boss(Level.TUTORIAL_LEVEL, Difficulty.NORMAL, 0, 0));
    }

    /** Every titan needs 12 WPM more than the rest of its level, on every difficulty. */
    @Test
    public void titanNeedsTwelveMoreThanItsLevel() {
        for (Difficulty d : Difficulty.values()) {
            for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
                assertEquals(new Level(lv).getExpectedWpm(d) + Boss.BOSS_WPM_BONUS, Boss.getRequiredWpm(lv, d));
            }
        }
        assertEquals(12, Boss.BOSS_WPM_BONUS);
    }

    /** Normal sits halfway between Easy and Hardcore, and every difficulty gets harder each level. */
    @Test
    public void normalIsHalfwayBetweenEasyAndHardcore() {
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
            Level level = new Level(lv);
            int easy = level.getExpectedWpm(Difficulty.NORMAL);
            int normal = level.getExpectedWpm(Difficulty.MEDIUM);
            int hard = level.getExpectedWpm(Difficulty.HARDCORE);
            assertEquals((easy + hard) / 2, normal);
            assertTrue(easy < normal && normal < hard);
            if (lv > 1) {
                for (Difficulty d : Difficulty.values()) {
                    assertTrue(Boss.getRequiredWpm(lv, d) > Boss.getRequiredWpm(lv - 1, d));
                }
            }
        }
    }

    /** The tuned titan WPM targets for each level on Easy, Normal and Hardcore. */
    @Test
    public void tunedWpmTargets() {
        int[] easy = {18, 21, 24, 26, 28};
        int[] normal = {25, 31, 37, 42, 48};
        int[] hard = {32, 41, 50, 59, 68};
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
            assertEquals(easy[lv - 1], Boss.getRequiredWpm(lv, Difficulty.NORMAL));
            assertEquals(normal[lv - 1], Boss.getRequiredWpm(lv, Difficulty.MEDIUM));
            assertEquals(hard[lv - 1], Boss.getRequiredWpm(lv, Difficulty.HARDCORE));
        }
    }

    /**
     * Typing at exactly the target WPM deals the titan's health in letters
     * in the time its attacks take to break a full shield.
     */
    @Test
    public void healthMatchesTargetWpmOverTheFight() {
        double fightSeconds = Boss.FIGHT_ATTACKS * Boss.DEFAULT_ATTACK_INTERVAL_SECONDS;
        for (Difficulty d : Difficulty.values()) {
            for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
                double lettersAtTarget = Boss.getRequiredWpm(lv, d) * 5.0 * fightSeconds / 60.0;
                assertEquals(lettersAtTarget, Boss.getStartingHealthFor(lv, d), 0.5);
            }
        }
        assertEquals(75, Boss.getStartingHealthFor(1, Difficulty.NORMAL));
        assertEquals(117, Boss.getStartingHealthFor(5, Difficulty.NORMAL));
        assertEquals(283, Boss.getStartingHealthFor(5, Difficulty.HARDCORE));
    }

    /** Modular constructor stores custom name, health, cooldown, damage, and position. */
    @Test
    public void customConstructorSetsFields() {
        Boss custom = new Boss("Red Giant", 80, 5.0, 3, 250.0, 90.0);

        assertEquals("Red Giant", custom.getName());
        assertEquals(80, custom.getMaxHealth());
        assertEquals(80, custom.getCurrentHealth());
        assertEquals(5.0, custom.getAttackCooldownRemaining(), 0.001);
        assertEquals(3, custom.getAttackDamage());
        assertEquals(250.0, custom.getX(), 0.001);
        assertEquals(90.0, custom.getY(), 0.001);
    }

    /** Passing null difficulty throws IllegalArgumentException. */
    @Test
    public void nullDifficultyThrows() {
        try {
            new Boss(1, null, 100.0, 100.0);
            fail("Expected IllegalArgumentException for null difficulty");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    /** Passing invalid arguments to the custom constructor throws IllegalArgumentException. */
    @Test
    public void invalidCustomConstructorArgumentsThrow() {
        try {
            new Boss("   ", 50, 8.0, 2, 0.0, 0.0);
            fail("Expected IllegalArgumentException for blank name");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            new Boss("Mars Titan", 0, 8.0, 2, 0.0, 0.0);
            fail("Expected IllegalArgumentException for zero maxHealth");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            new Boss("Mars Titan", 50, 0.0, 2, 0.0, 0.0);
            fail("Expected IllegalArgumentException for non-positive interval");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            new Boss("Mars Titan", 50, 8.0, 0, 0.0, 0.0);
            fail("Expected IllegalArgumentException for zero attackDamage");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    /** update counts down cooldown without attacking before interval elapses. */
    @Test
    public void updateCountsDownBeforeAttack() {
        double halfInterval = Boss.DEFAULT_ATTACK_INTERVAL_SECONDS / 2.0;
        assertFalse(boss.update(halfInterval));
        assertEquals(halfInterval, boss.getAttackCooldownRemaining(), 0.001);
    }

    /** update returns true and resets cooldown once the attack interval elapses. */
    @Test
    public void updateTriggersAttackAndResetsCooldown() {
        double interval = Boss.DEFAULT_ATTACK_INTERVAL_SECONDS;
        assertFalse(boss.update(interval - 1.0));
        assertTrue(boss.update(1.0));
        assertEquals(interval, boss.getAttackCooldownRemaining(), 0.001);
    }

    /** update ignores non-positive deltaSeconds and does not attack when defeated. */
    @Test
    public void updateIgnoresNonPositiveDeltaAndDefeatedBoss() {
        double initialCooldown = boss.getAttackCooldownRemaining();
        assertFalse(boss.update(0.0));
        assertFalse(boss.update(-2.0));
        assertEquals(initialCooldown, boss.getAttackCooldownRemaining(), 0.001);

        boss.takeDamage(boss.getMaxHealth());
        assertTrue(boss.isDefeated());
        assertFalse(boss.update(Boss.DEFAULT_ATTACK_INTERVAL_SECONDS));
    }

    /** takeDamage reduces health and clamps at zero without going negative. */
    @Test
    public void takeDamageReducesAndClampsAtZero() {
        int maxHp = boss.getMaxHealth();
        boss.takeDamage(15);
        assertEquals(maxHp - 15, boss.getCurrentHealth());
        assertFalse(boss.isDefeated());

        boss.takeDamage(maxHp + 100);
        assertEquals(0, boss.getCurrentHealth());
        assertTrue(boss.isDefeated());
    }

    /** Negative damage throws IllegalArgumentException. */
    @Test
    public void negativeDamageThrows() {
        try {
            boss.takeDamage(-5);
            fail("Expected IllegalArgumentException for negative damage");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    /** getHealthFraction returns values from 1.0 down to 0.0. */
    @Test
    public void healthFractionReflectsRemainingHealth() {
        assertEquals(1.0, boss.getHealthFraction(), 0.001);

        boss.takeDamage(boss.getMaxHealth() / 2);
        double left = boss.getMaxHealth() - boss.getMaxHealth() / 2;
        assertEquals(left / boss.getMaxHealth(), boss.getHealthFraction(), 0.001);

        boss.takeDamage(boss.getMaxHealth());
        assertEquals(0.0, boss.getHealthFraction(), 0.001);
    }

    /** setPosition updates the boss's coordinates. */
    @Test
    public void setPositionUpdatesCoordinates() {
        boss.setPosition(620.5, 180.25);
        assertEquals(620.5, boss.getX(), 0.001);
        assertEquals(180.25, boss.getY(), 0.001);
    }

    /** reset restores full health and initial attack cooldown. */
    @Test
    public void resetRestoresHealthAndCooldown() {
        boss.takeDamage(30);
        boss.update(3.0);

        boss.reset();

        assertEquals(boss.getMaxHealth(), boss.getCurrentHealth());
        assertFalse(boss.isDefeated());
        assertEquals(Boss.DEFAULT_ATTACK_INTERVAL_SECONDS,
                boss.getAttackCooldownRemaining(), 0.001);
    }

    /** The tuned attack timer and damage. */
    @Test
    public void tunedBossSettings() {
        Boss b = new Boss(3, Difficulty.NORMAL, 0, 0);
        assertEquals(10.0, b.getAttackCooldownRemaining(), 0.0001);
        assertEquals(1, b.getAttackDamage());
    }
}
