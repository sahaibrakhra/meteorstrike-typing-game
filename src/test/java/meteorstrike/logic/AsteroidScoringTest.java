package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for how asteroid points are decided: size from word length,
 * and the difficulty point multiplier.
 *
 * @author Ettore Woods
 */
public class AsteroidScoringTest {

    /** Word length picks the size: 1-5 letters small, 6-8 medium, 9 or more big. */
    @Test
    public void sizeComesFromWordLength() {
        assertEquals(AsteroidSize.SMALL, AsteroidSize.forWord("a"));
        assertEquals(AsteroidSize.SMALL, AsteroidSize.forWord("comet"));
        assertEquals(AsteroidSize.MEDIUM, AsteroidSize.forWord("planet"));
        assertEquals(AsteroidSize.MEDIUM, AsteroidSize.forWord("asteroid"));
        assertEquals(AsteroidSize.BIG, AsteroidSize.forWord("satellite"));
        assertEquals(AsteroidSize.BIG, AsteroidSize.forWord("constellation"));
        assertThrows(IllegalArgumentException.class, () -> AsteroidSize.forWord(null));
    }

    /** Easy scores 0.75x, Normal 1.0x and Hardcore 1.5x. */
    @Test
    public void difficultyPointMultipliers() {
        assertEquals(0.75, Difficulty.NORMAL.getPointMultiplier(), 0.0001);
        assertEquals(1.0, Difficulty.MEDIUM.getPointMultiplier(), 0.0001);
        assertEquals(1.5, Difficulty.HARDCORE.getPointMultiplier(), 0.0001);
    }

    /** Points are multiplied and rounded to whole points; the wrong-key penalty is not. */
    @Test
    public void scoreAppliesMultiplier() {
        Score easy = new Score(Difficulty.NORMAL.getPointMultiplier());
        assertEquals(8, easy.pointsFor(AsteroidSize.SMALL));
        assertEquals(38, easy.pointsFor(AsteroidSize.MEDIUM));
        assertEquals(75, easy.pointsFor(AsteroidSize.BIG));

        Score hard = new Score(Difficulty.HARDCORE.getPointMultiplier());
        hard.addDestroyedAsteroid(AsteroidSize.BIG);
        hard.addDestroyedAsteroid(AsteroidSize.SMALL);
        assertEquals(165, hard.getCurrentScore());
        hard.recordIncorrectKeystroke();
        assertEquals(165 - Score.INCORRECT_KEYSTROKE_PENALTY, hard.getCurrentScore());

        assertEquals(50, new Score().pointsFor(AsteroidSize.MEDIUM));
        assertThrows(IllegalArgumentException.class, () -> new Score(0));
        assertThrows(IllegalArgumentException.class, () -> easy.pointsFor(null));
    }

    /** The game loop scores with the chosen difficulty and sizes asteroids by their words. */
    @Test
    public void gameLoopUsesDifficultyAndWordLength() {
        WordBank bank = new WordBank();
        bank.loadBank("/words/words.txt");
        GameLoop loop = new GameLoop(new Level(3), Difficulty.HARDCORE, bank, new Planet(5),
                800, 100_000, new java.util.Random(4));
        loop.tick(0.01);
        for (Asteroid a : loop.getAsteroids()) {
            assertEquals(AsteroidSize.forWord(a.getWord()), a.getSize());
        }
        assertEquals(150, loop.getScore().pointsFor(AsteroidSize.BIG));
    }
}
