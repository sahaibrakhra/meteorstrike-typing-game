package meteorstrike;

import java.util.List;

/**
 * The team details shown on the main menu (requirement 3.1.3): developers, team number, term and course.
 * Kept free of JavaFX so the text can be unit tested.
 *
 * @author Ettore Woods
 */
final class Credits {
    /** Our team's number for CS2212. */
    static final int TEAM_NUMBER = 1;

    /** The term the game was created in. */
    static final String TERM = "Fall 2026";

    /** The course line the main menu must show. */
    static final String COURSE = "Created as part of CS2212 at Western University";

    /** The members of the team, in the order they are shown. */
    static final List<String> DEVELOPERS = List.of(
            "Ettore Woods", "Mayar Al Jawhary", "Rayan Ghazal", "Sahaib Rakhra", "Lance Zou");

    /** Holds constants only, so it is never created. */
    private Credits() {}

    /**
     * "Team 1 · Fall 2026"
     *
     * @return the team line
     */
    static String teamLine() {
        return "Team " + TEAM_NUMBER + " · " + TERM;
    }

    /**
     * The developers' names joined for a single line, e.g. "A, B and C".
     *
     * @return the developers line
     */
    static String developersLine() {
        int n = DEVELOPERS.size();
        if (n == 0) return "";
        if (n == 1) return DEVELOPERS.get(0);
        return String.join(", ", DEVELOPERS.subList(0, n - 1)) + " and " + DEVELOPERS.get(n - 1);
    }
}
