package test;

import main.Bank;
import main.BankAccount;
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
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;

public class BatchFeeTest {
    
    @Test
    public void testPreviewTotalCountsEveryOpenAccount() {
        Bank bank = new Bank();
        bank.createAccount().deposit(100);
        bank.createAccount().deposit(50);
        bank.createAccount();
        assertEquals(15, bank.previewTotalFees(5), 0.001);
        assertEquals(3, bank.countOpenAccounts());
    }

    @Test
    public void testPreviewDoesNotChangeBalancesOrLog() {
        Bank bank = new Bank();
        BankAccount account = bank.createAccount();
        account.deposit(100);
        bank.previewTotalFees(5);
        assertEquals(100, account.getBalance(), 0.001);
        assertEquals(0, bank.getAdminActivityLog().size());
    }

    @Test
    public void testPreviewWithNoOpenAccountsIsZero() {
        Bank bank = new Bank();
        bank.createAccount().close();
        assertEquals(0, bank.previewTotalFees(5), 0.001);
        assertEquals(0, bank.countOpenAccounts());
    }

    @Test
    public void testDecimalFeeTotalIsExact() {
        Bank bank = new Bank();
        bank.createAccount();
        bank.createAccount();
        bank.createAccount();
        //3 x $0.10 must be exactly $0.30, not 0.30000000000000004
        assertEquals(0.30, bank.previewTotalFees(0.10));
    }

    @Test
    public void testBatchFeeChargesEveryOpenAccount() {
        Bank bank = new Bank();
        BankAccount first = bank.createAccount();
        BankAccount second = bank.createAccount();
        first.deposit(100);
        second.deposit(50);

        assertEquals(2, bank.applyBatchFee(5));
        assertEquals(95, first.getBalance(), 0.001);
        assertEquals(45, second.getBalance(), 0.001);
    }

    @Test
    public void testBatchFeeSkipsClosedAccounts() {
        Bank bank = new Bank();
        BankAccount open = bank.createAccount();
        BankAccount closed = bank.createAccount();
        open.deposit(100);
        closed.close();

        assertEquals(1, bank.applyBatchFee(5));
        assertEquals(95, open.getBalance(), 0.001);
        assertEquals(0, closed.getBalance(), 0.001);
    }

    //Matches the freeze feature: admin fees still apply to frozen accounts
    @Test
    public void testBatchFeeChargesFrozenAccounts() {
        Bank bank = new Bank();
        BankAccount frozen = bank.createAccount();
        frozen.deposit(100);
        frozen.freeze();

        bank.applyBatchFee(5);
        assertEquals(95, frozen.getBalance(), 0.001);
    }

    //Matches collectFee: a fee can take a balance below zero
    @Test
    public void testBatchFeeCanMakeBalanceNegative() {
        Bank bank = new Bank();
        BankAccount empty = bank.createAccount();
        bank.applyBatchFee(5);
        assertEquals(-5, empty.getBalance(), 0.001);
    }

    @Test
    public void testBatchFeeTotalMatchesPreview() {
        Bank bank = new Bank();
        BankAccount first = bank.createAccount();
        BankAccount second = bank.createAccount();
        first.deposit(20);
        second.deposit(30);
        double before = bank.getTotalBalance();
        double preview = bank.previewTotalFees(2.50);

        bank.applyBatchFee(2.50);
        assertEquals(preview, before - bank.getTotalBalance(), 0.001);
    }

    @Test
    public void testBatchFeeLogsEachCharge() {
        Bank bank = new Bank();
        bank.createAccount();
        bank.createAccount().setAccountName("Savings");

        bank.applyBatchFee(5);
        assertEquals(List.of(
                "Charged a $5.00 fee to Account 1.",
                "Charged a $5.00 fee to Savings."
        ), bank.getAdminActivityLog());
    }

    @Test
    public void testBatchFeeAppearsInTransactionHistory() {
        Bank bank = new Bank();
        BankAccount account = bank.createAccount();
        account.deposit(100);
        bank.applyBatchFee(5);
        assertEquals("Fee collected: -5.0, Balance: 95.0", account.getTransactionHistory().get(1));
    }

    @Test
    public void testZeroAndNegativeFeesAreRejected() {
        Bank bank = new Bank();
        BankAccount account = bank.createAccount();
        account.deposit(100);
        assertThrows(IllegalArgumentException.class, () -> bank.applyBatchFee(0));
        assertThrows(IllegalArgumentException.class, () -> bank.applyBatchFee(-5));
        assertThrows(IllegalArgumentException.class, () -> bank.previewTotalFees(-5));
        assertEquals(100, account.getBalance(), 0.001);
        assertEquals(0, bank.getAdminActivityLog().size());
    }

    @Test
    public void testNonNumberFeesAreRejected() {
        Bank bank = new Bank();
        BankAccount account = bank.createAccount();
        account.deposit(100);
        assertThrows(IllegalArgumentException.class, () -> bank.applyBatchFee(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> bank.applyBatchFee(Double.POSITIVE_INFINITY));
        assertEquals(100, account.getBalance(), 0.001);
    }

    @Test
    public void testFeeWithFractionOfACentIsRejected() {
        Bank bank = new Bank();
        BankAccount account = bank.createAccount();
        account.deposit(100);
        assertThrows(IllegalArgumentException.class, () -> bank.applyBatchFee(0.005));
        assertEquals(100, account.getBalance(), 0.001);
    }

    //----- Admin menu -----

    @Test
    public void testAdminMenuChargesFeeAfterConfirming() {
        String out = runApp("2", "12", "5", "1", "3", "13", "3"); 
        assertTrue(out.contains("Total fees to collect: $5.00 from 1 account(s)"));
        assertTrue(out.contains("Collected $5.00 from 1 account(s)."));
        assertTrue(out.contains("Charged a $5.00 fee to Account 1."));
    }

    @Test
    public void testAdminMenuCancelChargesNothing() {
        String out = runApp("2","12", "5", "2", "3", "13", "3");
        assertTrue(out.contains("No fees were collected."));
        assertTrue(out.contains("No admin actions yet."));
    }

    @Test
    public void testAdminMenuRejectsInvalidFee() {
        String out = runApp("2", "12", "-5", "13", "3");
        assertTrue(out.contains("No fees were collected."));
        assertFalse(out.contains("Total fees to collect"));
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
