package test;

import main.BankAccount;
import main.BatchFeeCollector;
import main.MainMenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;

public class BatchFeeTest {

    //Admin menu option numbers. Update these if the admin menu changes.
    private static final String ADMIN_BATCH_FEE = "16";
    private static final String ADMIN_BACK = "17";
    private static final String ADMIN_VIEW_LOG = "3";

    private final List<BankAccount> accounts = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private final BatchFeeCollector fees = new BatchFeeCollector(accounts, log);

    // Preview 

    @Test
    public void testPreviewTotalCountsEveryOpenAccount() {
        addAccount("Account 1", 100);
        addAccount("Account 2", 50);
        addAccount("Account 3", 0);
        assertEquals(15, fees.previewTotal(5), 0.001);
        assertEquals(3, fees.getOpenAccounts().size());
    }

    @Test
    public void testPreviewDoesNotChangeBalancesOrLog() {
        BankAccount account = addAccount("Account 1", 100);
        fees.previewTotal(5);
        assertEquals(100, account.getBalance(), 0.001);
        assertEquals(0, log.size());
    }

    @Test
    public void testPreviewWithNoOpenAccountsIsZero() {
        addAccount("Account 1", 0).close();
        assertEquals(0, fees.previewTotal(5), 0.001);
        assertTrue(fees.getOpenAccounts().isEmpty());
    }

    @Test
    public void testDecimalFeeTotalIsExact() {
        addAccount("Account 1", 0);
        addAccount("Account 2", 0);
        addAccount("Account 3", 0);
        //3 x $0.10 must be exactly $0.30, not 0.30000000000000004
        assertEquals(0.30, fees.previewTotal(0.10));
    }

    // Charging 

    @Test
    public void testBatchFeeChargesEveryOpenAccount() {
        BankAccount first = addAccount("Account 1", 100);
        BankAccount second = addAccount("Account 2", 50);
        assertEquals(2, fees.collect(5));
        assertEquals(95, first.getBalance(), 0.001);
        assertEquals(45, second.getBalance(), 0.001);
    }

    @Test
    public void testBatchFeeSkipsClosedAccounts() {
        BankAccount open = addAccount("Account 1", 100);
        BankAccount closed = addAccount("Account 2", 0);
        closed.close();
        assertEquals(1, fees.collect(5));
        assertEquals(95, open.getBalance(), 0.001);
        assertEquals(0, closed.getBalance(), 0.001);
    }

    //Matches the freeze feature: admin fees still apply to frozen accounts
    @Test
    public void testBatchFeeChargesFrozenAccounts() {
        BankAccount frozen = addAccount("Account 1", 100);
        frozen.freeze();
        fees.collect(5);
        assertEquals(95, frozen.getBalance(), 0.001);
    }

    //Matches collectFee: a fee can take a balance below zero
    @Test
    public void testBatchFeeCanMakeBalanceNegative() {
        BankAccount empty = addAccount("Account 1", 0);
        fees.collect(5);
        assertEquals(-5, empty.getBalance(), 0.001);
    }

    @Test
    public void testAmountChargedMatchesPreview() {
        BankAccount first = addAccount("Account 1", 20);
        BankAccount second = addAccount("Account 2", 30);
        double preview = fees.previewTotal(2.50);
        fees.collect(2.50);
        assertEquals(preview, 50 - first.getBalance() - second.getBalance(), 0.001);
    }

    @Test
    public void testBatchFeeAppearsInTransactionHistory() {
        BankAccount account = addAccount("Account 1", 100);
        fees.collect(5);
        assertEquals("Fee collected: -5.0, Balance: 95.0", account.getTransactionHistory().get(1));
    }

    //----- Admin log -----

    @Test
    public void testLogEntryIncludesAccountId() {
        BankAccount account = addAccount("Savings", 100);
        fees.collect(5);
        assertEquals(List.of("Charged a $5.00 fee to Savings (Account ID: " + account.getAccountId() + ")."), log);
    }

    //Two customers can each have an "Account 1": their log entries must still be different
    @Test
    public void testSameNamedAccountsHaveDifferentLogEntries() {
        BankAccount alexs = addAccount("Account 1", 100);
        BankAccount sams = addAccount("Account 1", 100);
        fees.collect(5);
        assertEquals(List.of(
                "Charged a $5.00 fee to Account 1 (Account ID: " + alexs.getAccountId() + ").",
                "Charged a $5.00 fee to Account 1 (Account ID: " + sams.getAccountId() + ")."
        ), log);
        assertFalse(log.get(0).equals(log.get(1)));
    }

    //----- Invalid fees: nothing is charged and nothing is logged -----

    @Test
    public void testZeroAndNegativeFeesAreRejected() {
        BankAccount account = addAccount("Account 1", 100);
        assertThrows(IllegalArgumentException.class, () -> fees.collect(0));
        assertThrows(IllegalArgumentException.class, () -> fees.collect(-5));
        assertThrows(IllegalArgumentException.class, () -> fees.previewTotal(-5));
        assertEquals(100, account.getBalance(), 0.001);
        assertEquals(0, log.size());
    }

    @Test
    public void testNonNumberFeesAreRejected() {
        BankAccount account = addAccount("Account 1", 100);
        assertThrows(IllegalArgumentException.class, () -> fees.collect(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> fees.collect(Double.POSITIVE_INFINITY));
        assertEquals(100, account.getBalance(), 0.001);
    }

    @Test
    public void testFeeWithFractionOfACentIsRejected() {
        BankAccount account = addAccount("Account 1", 100);
        assertThrows(IllegalArgumentException.class, () -> fees.collect(0.005));
        assertEquals(100, account.getBalance(), 0.001);
    }

    // Amounts too large for a double

    //1e308 is a valid double, but 2 x 1e308 is not: the total would be Infinity
    @Test
    public void testTotalThatWouldOverflowIsRejected() {
        BankAccount first = addAccount("Account 1", 100);
        BankAccount second = addAccount("Account 2", 100);
        assertThrows(IllegalArgumentException.class, () -> fees.previewTotal(1e308));
        assertThrows(IllegalArgumentException.class, () -> fees.collect(1e308));
        assertEquals(100, first.getBalance(), 0.001);
        assertEquals(100, second.getBalance(), 0.001);
        assertEquals(0, log.size());
    }

    //The total fits, but one account would go below the smallest double: no account is charged
    @Test
    public void testBalanceThatWouldOverflowIsRejected() {
        BankAccount normal = addAccount("Account 1", 100);
        BankAccount deepNegative = addAccount("Account 2", 0);
        deepNegative.collectFee(1e308);           //balance is now -1e308
        assertThrows(IllegalArgumentException.class, () -> fees.collect(8.9e307));
        assertEquals(100, normal.getBalance(), 0.001);
        assertEquals(-1e308, deepNegative.getBalance(), 1e294);
        assertEquals(0, log.size());
    }

    //A very large fee is fine as long as nothing overflows
    @Test
    public void testLargeFeeThatFitsIsAllowed() {
        BankAccount account = addAccount("Account 1", 0);
        assertEquals(1, fees.collect(1e300));
        assertEquals(-1e300, account.getBalance(), 1e286);
    }

    // Admin menu 

    @Test
    public void testAdminMenuChargesFeeAfterConfirming() {
        String out = runApp(
                "2",                        //admin
                ADMIN_BATCH_FEE, "5", "1",  //batch fee of $5, confirm
                ADMIN_VIEW_LOG,
                ADMIN_BACK, "3");           //back to roles, exit
        assertTrue(out.contains("Total fees to collect: $5.00 from 1 account(s)"));
        assertTrue(out.contains("Collected $5.00 from 1 account(s)."));
        assertTrue(out.contains("Charged a $5.00 fee to Account 1 (Account ID: "));
    }

    @Test
    public void testAdminMenuCancelChargesNothing() {
        String out = runApp(
                "2",
                ADMIN_BATCH_FEE, "5", "2",  //cancel
                ADMIN_VIEW_LOG,
                ADMIN_BACK, "3");
        assertTrue(out.contains("No fees were collected."));
        assertTrue(out.contains("No admin actions yet."));
    }

    @Test
    public void testAdminMenuRejectsInvalidFee() {
        String out = runApp("2", ADMIN_BATCH_FEE, "-5", ADMIN_BACK, "3");
        assertTrue(out.contains("No fees were collected."));
        assertFalse(out.contains("Total fees to collect"));
    }

    //A second 1e308 fee would take the balance past the smallest double: the menu must never show Infinity
    @Test
    public void testAdminMenuRejectsFeeThatWouldOverflow() {
        String out = runApp(
                "2",
                ADMIN_BATCH_FEE, "1e308", "1",  
                ADMIN_BATCH_FEE, "1e308",       //second would overflow: rejected before the preview
                ADMIN_BACK, "3");
        assertFalse(out.contains("Infinity"));
        assertTrue(out.contains("is too large for Account 1 (Account ID: "));
        assertTrue(out.contains("No fees were collected."));
    }

    @Test
    public void testAdminMenuStillGoesBackToRoleSelection() {
        String out = runApp("2", ADMIN_BACK, "3");
        assertFalse(out.contains("Please enter a number from 1 to"));
    }

    private BankAccount addAccount(String name, double balance) {
        BankAccount account = new BankAccount();
        account.setAccountName(name);
        if (balance > 0) {
            account.deposit(balance);
        }
        accounts.add(account);
        return account;
    }

    //Types each line as if the user entered it and returns everything the app printed
    private String runApp(String... lines) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream((String.join("\n", lines) + "\n").getBytes()));
            System.setOut(new PrintStream(output));
            new MainMenu().run();
        } catch (NoSuchElementException e) {
            fail("App never reached Exit. Output was:\n" + output);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return output.toString();
    }
}
