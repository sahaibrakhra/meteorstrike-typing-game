package meteorstrike;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the main menu credits cover everything requirement 3.1.3 asks for:
 * developers, team number, term and the CS2212 line.
 *
 * <p>This file and the tests outlined were suggested by Claude but not implemented by Claude.</p>
 * 
 * @author Ettore Woods
 */
class CreditsTest {

    /** The team line shows the team number and the term. */
    @Test
    void teamLineHasTeamNumberAndTerm() {
        assertEquals("Team 1 · Fall 2026", Credits.teamLine());
    }

    /** The course line names CS2212 and Western University. */
    @Test
    void courseLineMentionsCs2212AtWestern() {
        assertTrue(Credits.COURSE.contains("CS2212"));
        assertTrue(Credits.COURSE.contains("Western University"));
    }

    /** The term is a season followed by a year. */
    @Test
    void termNamesASeasonAndYear() {
        assertTrue(Credits.TERM.matches("(Fall|Winter|Summer) \\d{4}"), Credits.TERM);
    }

    /** Every developer appears in the developers line. */
    @Test
    void everyDeveloperIsListed() {
        assertFalse(Credits.DEVELOPERS.isEmpty());
        String line = Credits.developersLine();
        for (String name : Credits.DEVELOPERS) {
            assertFalse(name.isBlank());
            assertTrue(line.contains(name), name + " missing from " + line);
        }
    }

    /** All five team members are listed by first and last name. */
    @Test
    void listsAllFiveTeamMembersByFullName() {
        assertEquals(java.util.List.of("Ettore Woods", "Mayar Al Jawhary", "Rayan Ghazal", "Sahaib Rakhra", "Lance Zou"),
                Credits.DEVELOPERS);
        for (String name : Credits.DEVELOPERS) {
            assertTrue(name.trim().contains(" "), name + " needs a last name");
        }
    }

    /** The last developer is joined to the list with "and". */
    @Test
    void developersLineJoinsTheLastNameWithAnd() {
        String line = Credits.developersLine();
        String last = Credits.DEVELOPERS.get(Credits.DEVELOPERS.size() - 1);
        assertTrue(line.endsWith(" and " + last), line);
    }
}
