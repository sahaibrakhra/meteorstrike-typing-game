package meteorstrike.logic;

import static org.junit.jupiter.api.Assertions.assertSame;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the Account class.
 *
 * issue #2
 * @author Rayan Ghazal
 */
public class AccountTest {

    /**
     * Checks that the account returns the same parts it was created with.
     */
    @Test
    public void gettersReturnTheSameParts() {
        Credentials creds = new Credentials("turtle", "typing123");
        Progress progress = new Progress();
        Statistics stats = new Statistics();
        Account account = new Account(creds, progress, stats);
        assertSame(creds, account.getCredentials());
        assertSame(progress, account.getProgress());
        assertSame(stats, account.getStatistics());
    }
}