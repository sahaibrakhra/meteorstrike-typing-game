package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Planet}.
 *
 * <p>Some of these tests were suggested, but not implemented, by Claude.</p>
 *
 * @author Ettore Woods
 */
public class PlanetTest {

    // ---------- Tests that pass with your current Planet ----------

    /** A new planet starts with a full shield. */
    @Test
    void constructorStartsWithFullShield() {
        Planet planet = new Planet(5);
        assertEquals(5, planet.getCurrentShield());
        assertEquals(5, planet.getMaxShield());
        assertFalse(planet.planetHealthZero());
    }

    /** Damage reduces the shield by exactly that amount. */
    @Test
    void takeDamageReducesShield() {
        Planet planet = new Planet(5);
        planet.takeDamage(2);
        assertEquals(3, planet.getCurrentShield());
    }

    /** Zero damage changes nothing. */
    @Test
    void zeroDamageDoesNothing() {
        Planet planet = new Planet(5);
        planet.takeDamage(0);
        assertEquals(5, planet.getCurrentShield());
    }

    /** Several small hits add up. */
    @Test
    void repeatedHitsAccumulate() {
        Planet planet = new Planet(5);
        planet.takeDamage(1);
        planet.takeDamage(1);
        planet.takeDamage(1);
        assertEquals(2, planet.getCurrentShield());
        assertFalse(planet.planetHealthZero());
    }

    /** Damage equal to the shield destroys the planet. */
    @Test
    void exactDamageDestroysPlanet() {
        Planet planet = new Planet(3);
        planet.takeDamage(3);
        assertEquals(0, planet.getCurrentShield());
        assertTrue(planet.planetHealthZero());
    }

    /** Overkill damage stops at zero instead of going negative. */
    @Test
    void shieldDoesNotGoBelowZero() {
        Planet planet = new Planet(3);
        planet.takeDamage(10);
        assertEquals(0, planet.getCurrentShield());
        assertTrue(planet.planetHealthZero());
    }

    /** The planet is not destroyed while any shield remains. */
    @Test
    void notDestroyedWithOneBarLeft() {
        Planet planet = new Planet(3);
        planet.takeDamage(2);
        assertFalse(planet.planetHealthZero());
    }

    /** The shield setter changes the current shield. */
    @Test
    void setPlanetShieldUpdatesCurrent() {
        Planet planet = new Planet(5);
        planet.setPlanetShield(2);
        assertEquals(2, planet.getCurrentShield());
    }

    /** The max setter changes the maximum. */
    @Test
    void setMaxUpdatesMax() {
        Planet planet = new Planet(5);
        planet.setMaxPlanetShield(8);
        assertEquals(8, planet.getMaxShield());
    }

    // ---------- Tests that FAIL until you add the fixes below ----------

    /** Negative damage must be rejected (currently it heals the planet). */
    @Test
    void negativeDamageThrows() {
        Planet planet = new Planet(5);
        assertThrows(IllegalArgumentException.class, () -> planet.takeDamage(-1));
    }

    /** A planet needs at least one shield bar. */
    @Test
    void constructorRejectsZeroShield() {
        assertThrows(IllegalArgumentException.class, () -> new Planet(0));
    }

    /** The shield cannot be set above the maximum. */
    @Test
    void setShieldAboveMaxThrows() {
        Planet planet = new Planet(5);
        assertThrows(IllegalArgumentException.class, () -> planet.setPlanetShield(6));
    }

    /** The shield cannot be set below zero. */
    @Test
    void setShieldNegativeThrows() {
        Planet planet = new Planet(5);
        assertThrows(IllegalArgumentException.class, () -> planet.setPlanetShield(-1));
    }

    /** The maximum must stay at least one. */
    @Test
    void setMaxBelowOneThrows() {
        Planet planet = new Planet(5);
        assertThrows(IllegalArgumentException.class, () -> planet.setMaxPlanetShield(0));
    }

    /** Lowering the max below the current shield pulls the shield down too. */
    @Test
    void loweringMaxClampsCurrentShield() {
        Planet planet = new Planet(5);
        planet.setMaxPlanetShield(3);
        assertEquals(3, planet.getCurrentShield());
    }
}