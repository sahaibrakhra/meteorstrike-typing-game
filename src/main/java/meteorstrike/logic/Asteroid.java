package meteorstrike.logic;

/**
 * Represents one falling asteroid (issue #8). An asteroid carries a word,
 * falls toward the planet, and tracks how many letters of its word the player
 * has typed. During a boss fight it can be redirected toward the boss instead
 * of being destroyed.
 *
 * <p>Screen coordinates follow the JavaFX convention: x grows to the right and
 * y grows downward. This class has no JavaFX dependencies.</p>
 *
 *
 * @author Ettore Woods
 */
public class Asteroid {

    /** Multiplier applied to the speed while a redirect is in flight. */
    private static final double REDIRECT_SPEED_MULTIPLIER = 4.0;

    /** The word the player must type. */
    private final String word;

    /** The size category, which sets points and damage. */
    private final AsteroidSize size;

    /** The powerup this asteroid grants, or NONE for a generic asteroid. */
    private final PowerUp powerUp;

    /** Horizontal position in pixels. */
    private double xPos;

    /** Vertical position in pixels (0 is the top of the screen). */
    private double yPos;

    /** Base fall speed in pixels per second. */
    private final double velocity;

    /** Speed multiplier, below 1.0 while Slow Time is active. */
    private double speedMultiplier = 1.0;

    /** How many letters of the word have been typed correctly. */
    private int typedCount;

    /** True once the asteroid has been sent toward the boss. */
    private boolean redirected;

    /** Horizontal position of the redirect target. */
    private double targetX;

    /** Vertical position of the redirect target. */
    private double targetY;

    /**
     * Creates an asteroid at the top of the screen.
     *
     * @param word     the word engraved on the asteroid
     * @param size     the size category
     * @param x        the starting horizontal position in pixels
     * @param velocity the fall speed in pixels per second
     * @param powerUp  true if typing the word grants a powerup
     * @throws IllegalArgumentException if word is null or empty, size is null,
     *                                  or velocity is negative
     * @throws IllegalArgumentException if powerUp is null
     * The proceeding constructor is in case a power up is not passed as a parameter.
     */
    public Asteroid(String word, AsteroidSize size, double x, double velocity, PowerUp powerUp) {
        if (word == null || word.isEmpty()) {
            throw new IllegalArgumentException("word must not be empty");
        }
        if (size == null) {
            throw new IllegalArgumentException("size must not be null");
        }
        if (velocity < 0) {
            throw new IllegalArgumentException("velocity must not be negative");
        }
        if (powerUp == null) {
            throw new IllegalArgumentException("powerUp must not be null");
        }
        this.word = word;
        this.size = size;
        this.xPos = x;
        this.yPos = 0;
        this.velocity = velocity;
        this.powerUp = powerUp;
    }

    /**
     * Creates an asteroid that carries no power-up.
     *
     * @param word     the word engraved on the asteroid
     * @param size     the size category
     * @param x        the starting horizontal position in pixels
     * @param velocity the fall speed in pixels per second
     * @throws IllegalArgumentException if word is null or empty, size is null,
     *                                  or velocity is negative
     */
    public Asteroid(String word, AsteroidSize size, double x, double velocity) {
        this(word, size, x, velocity, PowerUp.NONE);
    }

    /**
     * Moves the asteroid for one game tick. Normal asteroids fall straight
     * down. Redirected asteroids fly toward their target instead.
     * 
     * This method was generated using Claude.
     *
     * @param deltaSeconds the time since the last tick, in seconds
     */
    public void update(double deltaSeconds) {
        double distanceToTravel = velocity * speedMultiplier * deltaSeconds;
        if (redirected) {
            double dx = targetX - xPos;
            double dy = targetY - yPos;
            double distance = Math.hypot(dx, dy);
            double step = distanceToTravel * REDIRECT_SPEED_MULTIPLIER;
            if (distance <= step) {
                xPos = targetX;
                yPos = targetY;
            } else {
                xPos += dx / distance * step;
                yPos += dy / distance * step;
            }
        } else {
            yPos += distanceToTravel;
        }
    }

    /**
     * Tries to match the next letter of the word.
     *
     * @param c the character the player typed
     * @return true if it matched the next expected letter, false otherwise
     */
    public boolean typeCharacter(char c) {
        if (isFullyTyped()) {
            return false;
        }
        if (word.charAt(typedCount) == c) {
            typedCount++;
            return true;
        }
        return false;
    }

    /**
     * Checks whether the whole word has been typed.
     *
     * @return true if every letter has been matched
     */
    public boolean isFullyTyped() {
        return typedCount == word.length();
    }

    /**
     * Returns how many letters have been typed, so the UI can highlight them.
     *
     * @return the number of matched letters
     */
    public int getTypedCount() {
        return typedCount;
    }

    /**
     * Clears typing progress, for example after the player abandons this target.
     */
    public void resetTyping() {
        typedCount = 0;
    }

    /**
     * Checks whether the asteroid has reached the planet's line.
     *
     * @param planetY the y position where the planet's surface begins
     * @return true if the asteroid is not redirected and is at or past that line
     */
    public boolean hasReachedPlanet(double planetY) {
        return !redirected && yPos >= planetY;
    }

    /**
     * Sends the asteroid toward the boss.
     *
     * @param bossX the boss's x position
     * @param bossY the boss's y position
     */
    public void redirectTo(double bossX, double bossY) {
        redirected = true;
        targetX = bossX;
        targetY = bossY;
    }

    /**
     * Checks whether a redirected asteroid has arrived at its target.
     *
     * @return true if redirected and at the target position
     */
    public boolean hasReachedTarget() {
        return redirected && xPos == targetX && yPos == targetY;
    }

    /**
     * Sets the Slow Time multiplier.
     *
     * @param multiplier 1.0 for normal speed, or a value between 0 and 1 to slow down
     * @throws IllegalArgumentException if multiplier is negative
     */
    public void setSpeedMultiplier(double multiplier) {
        if (multiplier < 0) {
            throw new IllegalArgumentException("multiplier must not be negative");
        }
        speedMultiplier = multiplier;
    }

    /**
     * Gets the Slow Time multiplier currently applied to this asteroid.
     *
     * @return 1.0 at normal speed, less while slowed
     */
    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    /**
     * Returns the distance from this asteroid to a point, for the Grapeshot
     * radius check.
     *
     * @param px the point's x position
     * @param py the point's y position
     * @return the straight-line distance in pixels
     */
    public double distanceTo(double px, double py) {
        return Math.hypot(px - xPos, py - yPos);
    }

    /**
     * Returns the word engraved on this asteroid.
     *
     * @return the word
     */
    public String getWord() {
        return word;
    }

    /**
     * Returns the size category, which gives points and damage.
     *
     * @return the size
     */
    public AsteroidSize getSize() {
        return size;
    }

    /**
     * Checks whether this is a powerup asteroid.
     *
     * @return true if typing its word grants a powerup
     */
    public boolean isPowerUp() {
        return powerUp != PowerUp.NONE;
    }

    /**
     * Returns the powerup type, which also sets the asteroid's colour.
     *
     * @return the powerup, never null
     */
    public PowerUp getPowerUp() {
        return powerUp;
    }

    /**
     * Checks whether this asteroid has been sent toward the boss.
     *
     * @return true if redirected
     */
    public boolean isRedirected() {
        return redirected;
    }

    /**
     * Returns the horizontal position.
     *
     * @return x in pixels
     */
    public double getX() {
        return xPos;
    }

    /**
     * Returns the vertical position.
     *
     * @return y in pixels
     */
    public double getY() {
        return yPos;
    }
}