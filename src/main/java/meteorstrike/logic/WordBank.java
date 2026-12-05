package meteorstrike.logic;

// Imports
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.Random;

/**
 * Loads words from a file (inside main/resources/words) and sorts them into difficulty tiers (1 to 4).
 *
 * @author Mayar Al Jawhary
 */
public class WordBank {
    // Store map from tier to list of words
    /** The loaded words, grouped by tier. */
    private Map<Integer, List<String>> wordsByTier = new HashMap<>();
    /** Picks random words. */
    private Random random = new Random();

    // To track recent words
    /** How many recent words are kept so they are not picked again too soon. */
    private static final int NO_REPEAT_COUNT = 20;
    /** The most recently picked words, oldest first. */
    private List<String> recentWords = new ArrayList<>();

    /** Creates an empty word bank; call {@link #loadBank(String)} to fill it. */
    public WordBank() {}

    /**
     * Loads words from a "tier,word" file in resources.
     *
     * @param filepath path to the word file, e.g. "/words/words.txt"
     * @throws IllegalArgumentException if the file is missing or a line is invalid
     */
    public void loadBank(String filepath){
        InputStream in = getClass().getResourceAsStream(filepath);
        if(in == null){
            throw new IllegalArgumentException("File not found: " + filepath);
        }

        // Clear map to prevent leaks from previous loads
        wordsByTier.clear();

        // Clear recent words list
        recentWords.clear();

        // Wrap in a reader
        Scanner sc = new Scanner(in, StandardCharsets.UTF_8.name());
        try {
            while(sc.hasNextLine()){
                String line = sc.nextLine();

                // trim line, check for emptiness
                line = line.trim();
                if(line.isEmpty()) {
                    continue;
                }

                // Process each line
                String[] parts = line.split(",");
                if(parts.length != 2){
                    throw new IllegalArgumentException("Invalid line format: " + line);
                }
                try {
                    int tier = Integer.parseInt(parts[0].trim());
                    // Ensure tier is correct
                    if (tier < 1 || tier > 4) {
                        throw new IllegalArgumentException("Tier must be between 1 and 4: " + tier);
                    }
                    // Ensure word is valid
                    String word = parts[1].trim().toLowerCase();
                    if (word.isEmpty()) {
                        throw new IllegalArgumentException("Word cannot be empty: " + line);
                    }
                    // Validate that the word contains only letters
                    for (char c : word.toCharArray()) {
                        if (!Character.isLetter(c)) {
                            throw new IllegalArgumentException("Word must contain only letters: " + word);
                        }
                    }

                    // Add to map
                    wordsByTier.putIfAbsent(tier, new ArrayList<>());
                    wordsByTier.get(tier).add(word);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Invalid tier number: " + parts[0], e);
                }
            }
        } finally {
            // Ensure the file closes even if an exception occurs
            sc.close();
        }
    }

      /**
     * Returns a random word from the given tier, avoiding the last 20 words returned.
     *
     * @param tier the difficulty tier (1 to 4)
     * @return a random word from that tier
     * @throws IllegalArgumentException if the tier has no words
     */
    public String getRandomWord(int tier){
        // Get and verify words for the specified tier
        List<String> words = wordsByTier.get(tier);
        if(words == null || words.isEmpty()){
            throw new IllegalArgumentException("No words available for tier: " + tier);
        }

        // Pick random words, removing each recent one from the pool so the loop is guranteed to halt
        List<String> pool = new ArrayList<>(words);
        String selectedWord = null;
        while (!pool.isEmpty()) {
            int index = random.nextInt(pool.size());
            String word = pool.get(index);
            if (!recentWords.contains(word)) {
                selectedWord = word;
                break;
            }
            pool.remove(index);
        }

        // Every word was recent (small tier or duplicates), so allow a repeat
        if (selectedWord == null) {
            selectedWord = words.get(random.nextInt(words.size()));
        }

        // Remember the word and keep only the last 20
        recentWords.add(selectedWord);
        if (recentWords.size() > NO_REPEAT_COUNT) {
            recentWords.remove(0);
        }
        return selectedWord;
    }
}