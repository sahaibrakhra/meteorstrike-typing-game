package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Asteroid}. Only tests generic asteroids.
 *
 * @author Ettore
 */
public class AsteroidTest {

    /** Verifies that an asteroid falls speed x time pixels. */
    @Test
    void fallsDownward() {
        Asteroid a = new Asteroid("cat", AsteroidSize.SMALL, 100, 50, PowerUp.NONE);
        a.update(2.0);
        assertEquals(100.0, a.getY(), 0.0001);
    }

    /** Verifies that correct letters advance progress and wrong ones do not. */
    @Test
    void typingTracksProgress() {
        Asteroid a = new Asteroid("cat", AsteroidSize.SMALL, 0, 50, PowerUp.NONE);
        assertTrue(a.typeCharacter('c'));
        assertFalse(a.typeCharacter('x'));
        assertEquals(1, a.getTypedCount());
        a.typeCharacter('a');
        a.typeCharacter('t');
        assertTrue(a.isFullyTyped());
    }

    /** Verifies that a redirected asteroid reaches its target. */
    @Test
    void redirectReachesTarget() {
        Asteroid a = new Asteroid("dog", AsteroidSize.BIG, 0, 100, PowerUp.NONE);
        a.redirectTo(0, 100);
        a.update(10.0);
        assertTrue(a.hasReachedTarget());
        assertFalse(a.hasReachedPlanet(0));
    }

    /** Verifies that an empty word is rejected. */
    @Test
    void emptyWordThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new Asteroid("", AsteroidSize.SMALL, 0, 10, false));
    }
}