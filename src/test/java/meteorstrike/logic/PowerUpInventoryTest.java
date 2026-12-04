package meteorstrike.logic;

// Imports to help with testing
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for PowerUpInventory.
 *
 * @author Mayar Al Jawhary
 */
public class PowerUpInventoryTest {

    /** The inventory under test, new for each test. */
    private PowerUpInventory inventory;

    /** Creates an empty inventory before each test. */
    @BeforeEach
    public void setUp() {
        inventory = new PowerUpInventory();
    }

    /** Collecting a power-up adds one charge. */
    @Test
    public void collectAddsCharge() {
        assertTrue(inventory.collect(PowerUp.SLOW_TIME));
        assertEquals(1, inventory.getCount(PowerUp.SLOW_TIME));
    }

    /** Charges stop at the maximum. */
    @Test
    public void collectStopsAtMax() {
        for (int i = 0; i < PowerUpInventory.MAX_CHARGES; i++) {
            assertTrue(inventory.collect(PowerUp.MEGA_BLAST));
        }
        assertFalse(inventory.collect(PowerUp.MEGA_BLAST));
        assertEquals(PowerUpInventory.MAX_CHARGES, inventory.getCount(PowerUp.MEGA_BLAST));
    }

    /** Collecting NONE or null does nothing. */
    @Test
    public void collectNoneOrNullReturnsFalse() {
        assertFalse(inventory.collect(PowerUp.NONE));
        assertFalse(inventory.collect(null));
        assertEquals(0, inventory.getCount(PowerUp.NONE));
    }

    /** Each power-up type has its own count. */
    @Test
    public void countsAreSeparatePerType() {
        for (int i = 0; i < PowerUpInventory.MAX_CHARGES; i++) {
            inventory.collect(PowerUp.SLOW_TIME);
        }
        assertTrue(inventory.collect(PowerUp.GRAPESHOT));
        assertEquals(PowerUpInventory.MAX_CHARGES, inventory.getCount(PowerUp.SLOW_TIME));
        assertEquals(1, inventory.getCount(PowerUp.GRAPESHOT));
    }

    /** Using a power-up spends one charge. */
    @Test
    public void useSpendsCharge() {
        inventory.collect(PowerUp.GRAPESHOT);
        inventory.collect(PowerUp.GRAPESHOT);
        assertTrue(inventory.use(PowerUp.GRAPESHOT));
        assertEquals(1, inventory.getCount(PowerUp.GRAPESHOT));
    }

    /** Using with no charges fails. */
    @Test
    public void useWithNoChargesReturnsFalse() {
        assertFalse(inventory.use(PowerUp.MEGA_BLAST));
        assertEquals(0, inventory.getCount(PowerUp.MEGA_BLAST));
    }

    /** Using NONE or null fails. */
    @Test
    public void useNoneOrNullReturnsFalse() {
        assertFalse(inventory.use(PowerUp.NONE));
        assertFalse(inventory.use(null));
    }

    /** Slow Time starts its timer and slows asteroids. */
    @Test
    public void slowTimeStartsTimer() {
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.use(PowerUp.SLOW_TIME);
        assertTrue(inventory.isSlowTimeActive());
        assertEquals(PowerUp.SLOW_TIME.getSpeedFactor(), inventory.getSpeedMultiplier(), 0.001);
    }

    /** Slow Time is still active partway through. */
    @Test
    public void slowTimeStillActiveBeforeDuration() {
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.use(PowerUp.SLOW_TIME);
        inventory.update(PowerUp.SLOW_TIME.getDurationSeconds() / 2);
        assertTrue(inventory.isSlowTimeActive());
    }

    /** Slow Time ends after its duration. */
    @Test
    public void slowTimeEndsAfterDuration() {
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.use(PowerUp.SLOW_TIME);
        inventory.update(PowerUp.SLOW_TIME.getDurationSeconds());
        assertFalse(inventory.isSlowTimeActive());
        assertEquals(1.0, inventory.getSpeedMultiplier(), 0.001);
    }

    /** Using Slow Time again restarts the timer instead of adding time. */
    @Test
    public void usingSlowTimeAgainRestartsTimer() {
        double duration = PowerUp.SLOW_TIME.getDurationSeconds();
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.collect(PowerUp.SLOW_TIME);

        inventory.use(PowerUp.SLOW_TIME);
        inventory.update(duration - 1.0);
        inventory.use(PowerUp.SLOW_TIME);

        inventory.update(duration - 1.0);
        assertTrue(inventory.isSlowTimeActive());

        inventory.update(1.0);
        assertFalse(inventory.isSlowTimeActive());
    }

    /** Grapeshot and Mega Blast are instant, so no timer starts. */
    @Test
    public void instantPowerUpsDoNotStartTimer() {
        inventory.collect(PowerUp.MEGA_BLAST);
        inventory.collect(PowerUp.GRAPESHOT);
        assertTrue(inventory.use(PowerUp.MEGA_BLAST));
        assertTrue(inventory.use(PowerUp.GRAPESHOT));
        assertFalse(inventory.isSlowTimeActive());
        assertEquals(1.0, inventory.getSpeedMultiplier(), 0.001);
    }

    /** Number keys map to the right power-ups. */
    @Test
    public void forKeyMapsKeys() {
        assertEquals(PowerUp.SLOW_TIME, PowerUpInventory.forKey(1));
        assertEquals(PowerUp.GRAPESHOT, PowerUpInventory.forKey(2));
        assertEquals(PowerUp.MEGA_BLAST, PowerUpInventory.forKey(3));
        assertEquals(PowerUp.NONE, PowerUpInventory.forKey(0));
        assertEquals(PowerUp.NONE, PowerUpInventory.forKey(4));
    }

    /** Reset clears charges and active effects. */
    @Test
    public void resetClearsEverything() {
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.collect(PowerUp.MEGA_BLAST);
        inventory.use(PowerUp.SLOW_TIME);

        inventory.reset();

        assertEquals(0, inventory.getCount(PowerUp.SLOW_TIME));
        assertEquals(0, inventory.getCount(PowerUp.MEGA_BLAST));
        assertFalse(inventory.isSlowTimeActive());
        assertEquals(1.0, inventory.getSpeedMultiplier(), 0.001);
    }

    /** Cancelling Slow Time stops it at once but keeps the other charges. */
    @Test
    public void cancelSlowTimeKeepsCharges() {
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.collect(PowerUp.SLOW_TIME);
        inventory.use(PowerUp.SLOW_TIME);
        inventory.cancelSlowTime();
        assertFalse(inventory.isSlowTimeActive());
        assertEquals(0, inventory.getSlowTimeRemaining(), 0.001);
        assertEquals(1.0, inventory.getSpeedMultiplier(), 0.001);
        assertEquals(1, inventory.getCount(PowerUp.SLOW_TIME));
    }
}
