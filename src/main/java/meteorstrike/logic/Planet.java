package meteorstrike.logic;
/**
 * Represents the planet the player defends. The planet has a shield made of
 * bars, and it is destroyed when none remain. This class only tracks state;
 * deciding what happens when the planet is destroyed is up to GameEngine.
 * 
 * Claude suggested some of the methods, but did not implement any of them.
 *
 * @author Ettore Woods
 * 
 */
public class Planet {
    /** Shield bars left. */
    private int planetShield;
    /** The most shield bars the planet can have. */
    private int maxPlanetShield;

    /**
     * Creates a planet with a full shield.
     *
     * @param maxShield the starting and maximum number of shield bars
     */

     public Planet(int maxShield) {
        if (maxShield < 1) {
            throw new IllegalArgumentException("maxShield must be at least 1");
        }
        this.maxPlanetShield = maxShield;
        this.planetShield = maxShield;
    }

   /**
     * Sets the maximum shield. If the current shield is higher than the new
     * maximum, it is lowered to match.
     *
     * @param value the new maximum, at least 1
     * @throws IllegalArgumentException if value is less than 1
     */
    public void setMaxPlanetShield(int value) {
        if (value < 1) {
            throw new IllegalArgumentException("max shield must be at least 1");
        }
        maxPlanetShield = value;
        planetShield = Math.min(planetShield, maxPlanetShield);
    }

    /**
     * Sets the current shield.
     *
     * @param value the new shield, from 0 to the maximum
     * @throws IllegalArgumentException if value is outside that range
     */
    public void setPlanetShield(int value) {
        if (value < 0 || value > maxPlanetShield) {
            throw new IllegalArgumentException("shield must be between 0 and max");
        }
        planetShield = value;
    }

     /**
     * Removes shield bars. The shield never drops below zero.
     *
     * @param damage the number of bars to remove
     * @throws IllegalArgumentException if damage is negative
     */
    public void takeDamage(int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("damage must not be negative");
        }
        planetShield = Math.max(0, planetShield - damage);
    }

    /**
     * Returns the number of shield bars remaining.
     *
     * @return the current shield
     */

    public int getCurrentShield() {

        return planetShield;

    }

      /**
     * Returns the maximum number of shield bars.
     *
     * @return the maximum shield
     */

    public int getMaxShield() {
        return maxPlanetShield;

    }

     /**
     * Checks whether the planet has lost all of its shield.
     *
     * @return true if no shield bars remain
     */

    public boolean planetHealthZero() {
        return planetShield == 0;
    }

    /** Refills the shield to its maximum, for restarting a level. */
    public void reset() {
        planetShield = maxPlanetShield;
    }

    /**
     * Returns how full the shield is, for the colour-coded status bar.
     *
     * @return 0.0 (empty) to 1.0 (full)
     */
    public double getShieldFraction() {
        return (double) planetShield / maxPlanetShield;
    }

}
