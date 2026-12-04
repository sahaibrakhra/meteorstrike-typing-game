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
        boss = new Boss(Difficulty.NORMAL, 400.0, 120.0);
    }

    /** Difficulty constructor sets starting health from HEALTH_BY_DIFFICULTY. */
    @Test
    public void difficultyConstructorSetsScaledHealth() {
        Boss normalBoss = new Boss(Difficulty.NORMAL, 100.0, 50.0);
        Boss mediumBoss = new Boss(Difficulty.MEDIUM, 100.0, 50.0);
        Boss hardcoreBoss = new Boss(Difficulty.HARDCORE, 100.0, 50.0);

        assertEquals(Boss.HEALTH_BY_DIFFICULTY.get(Difficulty.NORMAL), normalBoss.getMaxHealth());
        assertEquals(Boss.HEALTH_BY_DIFFICULTY.get(Difficulty.NORMAL), normalBoss.getCurrentHealth());
        assertEquals(Boss.HEALTH_BY_DIFFICULTY.get(Difficulty.MEDIUM), mediumBoss.getMaxHealth());
        assertEquals(Boss.HEALTH_BY_DIFFICULTY.get(Difficulty.HARDCORE), hardcoreBoss.getMaxHealth());
        assertEquals(Boss.DEFAULT_NAME, normalBoss.getName());
        assertEquals(Boss.DEFAULT_ATTACK_DAMAGE, normalBoss.getAttackDamage());
        assertEquals(Boss.DEFAULT_ATTACK_INTERVAL_SECONDS,
                normalBoss.getAttackCooldownRemaining(), 0.001);
        assertEquals(100.0, normalBoss.getX(), 0.001);
        assertEquals(50.0, normalBoss.getY(), 0.001);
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
            new Boss(null, 100.0, 100.0);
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
        assertEquals(0.5, boss.getHealthFraction(), 0.001);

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

    /** The tuned boss numbers: health per difficulty, attack timer and damage. */
    @Test
    public void tunedBossSettings() {
        assertEquals(40, Boss.getStartingHealthFor(Difficulty.NORMAL));
        assertEquals(55, Boss.getStartingHealthFor(Difficulty.MEDIUM));
        assertEquals(70, Boss.getStartingHealthFor(Difficulty.HARDCORE));
        Boss b = new Boss(Difficulty.NORMAL, 0, 0);
        assertEquals(12.0, b.getAttackCooldownRemaining(), 0.0001);
        assertEquals(1, b.getAttackDamage());
    }
}
