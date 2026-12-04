package meteorstrike.logic;

// Imports needed for tests
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for WordBank will go here, including multiple words files to test which are in test/resources/words folder.
 *
 * @author Mayar Al Jawhary
 */
public class WordBankTest {

    /** The word bank under test, new for each test. */
    private WordBank bank;

    /** Creates a new WordBank before each test. */
    @BeforeEach
    public void setUp() {
        bank = new WordBank();
    }

    /** A word comes back lowercase from the tier it was loaded into. */
    @Test
    public void returnsLowercaseWordFromCorrectTier() {
        bank.loadBank("/words/test_words.txt");
        assertEquals("planet", bank.getRandomWord(2));
    }

    /** A tier with several words returns one of them. */
    @Test
    public void returnsWordFromTierWithMultipleWords() {
        bank.loadBank("/words/test_words.txt");
        String word = bank.getRandomWord(1);
        assertTrue(word.equals("cat") || word.equals("sun"));
    }

    /** Blank lines in the file are skipped without errors. */
    @Test
    public void skipsBlankLines() {
        assertDoesNotThrow(() -> bank.loadBank("/words/test_words.txt"));
    }

    /** Loading a file that doesn't exist throws. */
    @Test
    public void missingFileThrows() {
        assertThrows(IllegalArgumentException.class, () -> bank.loadBank("/words/nope.txt"));
    }

    /** A line without a comma throws. */
    @Test
    public void badFormatThrows() {
        assertThrows(IllegalArgumentException.class, () -> bank.loadBank("/words/bad_format.txt"));
    }

    /** A tier outside 1 to 4 throws. */
    @Test
    public void tierOutOfRangeThrows() {
        assertThrows(IllegalArgumentException.class, () -> bank.loadBank("/words/bad_tier.txt"));
    }

    /** A tier that isn't a number throws. */
    @Test
    public void tierNotNumberThrows() {
        assertThrows(IllegalArgumentException.class, () -> bank.loadBank("/words/bad_number.txt"));
    }

    /** A word with non-letter characters throws. */
    @Test
    public void nonLetterWordThrows() {
        assertThrows(IllegalArgumentException.class, () -> bank.loadBank("/words/bad_words.txt"));
    }

    /** Asking for a tier with no words throws. */
    @Test
    public void emptyTierThrows() {
        bank.loadBank("/words/test_words.txt");
        assertThrows(IllegalArgumentException.class, () -> bank.getRandomWord(4));
    }

    /** Asking for a tier that doesn't exist throws. */
    @Test
    public void invalidTierThrows() {
        bank.loadBank("/words/test_words.txt");
        assertThrows(IllegalArgumentException.class, () -> bank.getRandomWord(7));
    }

    /** Asking for a word before loading throws. */
    @Test
    public void notLoadedThrows() {
        assertThrows(IllegalArgumentException.class, () -> bank.getRandomWord(1));
    }

        /** 21 calls on a 21-word tier never repeat a word. */
    @Test
    public void noRepeatWithinTwentyOneWords() {
        bank.loadBank("/words/repeat_words.txt");
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            String word = bank.getRandomWord(1);
            assertFalse(seen.contains(word), "Repeated word: " + word);
            seen.add(word);
        }
    }

    /** After 20 other words, the first word becomes available again. */
    @Test
    public void wordReturnsAfterTwentyOthers() {
        bank.loadBank("/words/repeat_words.txt");
        String first = bank.getRandomWord(1);
        for (int i = 0; i < 20; i++) {
            bank.getRandomWord(1);
        }
        assertEquals(first, bank.getRandomWord(1));
    }

    /** A file full of the same word does not hang. */
    @Test
    public void duplicateWordsDoNotHang() {
        bank.loadBank("/words/dup_words.txt");
        for (int i = 0; i < 25; i++) {
            assertEquals("cat", bank.getRandomWord(1));
        }
    }

    /** A tier with one word can be asked twice without hanging. */
    @Test
    public void smallTierAllowsRepeat() {
        bank.loadBank("/words/test_words.txt");
        assertEquals("planet", bank.getRandomWord(2));
        assertEquals("planet", bank.getRandomWord(2));
    }
}
