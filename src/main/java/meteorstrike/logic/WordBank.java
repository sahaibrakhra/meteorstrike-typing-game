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
    private Map<Integer, List<String>> wordsByTier = new HashMap<>();
    private Random random = new Random();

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
     * Returns a random word from the specified tier.
     *
     * @param tier the difficulty tier (1 to 4)
     * @return a random word from the specified tier
     * @throws IllegalArgumentException if no words are available for the given tier
     */
    public String getRandomWord(int tier){
        // Get and verify words for the specified tier
        List<String> words = wordsByTier.get(tier);
        if(words == null || words.isEmpty()){
            throw new IllegalArgumentException("No words available for tier: " + tier);
        }
        // Return a random word from the list
        return words.get(random.nextInt(words.size()));
    }

}