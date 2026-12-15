package test;

import main.BankAccount;
import main.MainMenu;
import main.Pin;
import main.PinRegistry;
import main.SplitDeposit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;

// Tests for customer features that work across accounts: PINs and split deposits.
public class CustomerTest {

    // ==================== Account PINs ====================

    @Test
    public void testValidPinMatches() {
        Pin pin = new Pin("1234");
        assertTrue(pin.matches("1234"));
    }

    @Test
    public void testWrongPinDoesNotMatch() {
        Pin pin = new Pin("1234");
        assertFalse(pin.matches("4321"));
        assertFalse(pin.matches(""));
        assertFalse(pin.matches(null));
    }

    @Test
    public void testPinWithLeadingZeroIsAllowed() {
        assertTrue(new Pin("0007").matches("0007"));
    }

    @Test
    public void testPinMustBeFourDigits() {
        assertThrows(IllegalArgumentException.class, () -> new Pin("123"));
        assertThrows(IllegalArgumentException.class, () -> new Pin("12345"));
        assertThrows(IllegalArgumentException.class, () -> new Pin(""));
        assertThrows(IllegalArgumentException.class, () -> new Pin(null));
    }

    @Test
    public void testPinMustBeDigitsOnly() {
        assertThrows(IllegalArgumentException.class, () -> new Pin("12a4"));
        assertThrows(IllegalArgumentException.class, () -> new Pin("12 4"));
        assertThrows(IllegalArgumentException.class, () -> new Pin("-123"));
    }

    @Test
    public void testNewAccountHasNoPin() {
        PinRegistry pins = new PinRegistry();
        assertFalse(pins.hasPin(new BankAccount()));
    }

    @Test
    public void testRegistryChecksPinForAccount() {
        PinRegistry pins = new PinRegistry();
        BankAccount account = new BankAccount();
        pins.setPin(account, new Pin("1234"));
        assertTrue(pins.hasPin(account));
        assertTrue(pins.matches(account, "1234"));
        assertFalse(pins.matches(account, "9999"));
    }

    @Test
    public void testEachAccountHasItsOwnPin() {
        PinRegistry pins = new PinRegistry();
        BankAccount checking = new BankAccount();
        BankAccount savings = new BankAccount();
        pins.setPin(checking, new Pin("1111"));
        pins.setPin(savings, new Pin("2222"));
        assertTrue(pins.matches(checking, "1111"));
        assertFalse(pins.matches(checking, "2222"));
        assertTrue(pins.matches(savings, "2222"));
    }

    @Test
    public void testTwoAccountsMayShareTheSamePin() {
        PinRegistry pins = new PinRegistry();
        BankAccount first = new BankAccount();
        BankAccount second = new BankAccount();
        pins.setPin(first, new Pin("4321"));
        pins.setPin(second, new Pin("4321"));
        assertTrue(pins.matches(first, "4321"));
        assertTrue(pins.matches(second, "4321"));
    }

    @Test
    public void testAccountWithoutPinNeverMatches() {
        PinRegistry pins = new PinRegistry();
        assertFalse(pins.matches(new BankAccount(), "1234"));
    }

    @Test
    public void testChangingPinReplacesOldPin() {
        PinRegistry pins = new PinRegistry();
        BankAccount account = new BankAccount();
        pins.setPin(account, new Pin("1111"));
        pins.setPin(account, new Pin("2222"));
        assertFalse(pins.matches(account, "1111"));
        assertTrue(pins.matches(account, "2222"));
    }

    @Test
    public void testRegistryRejectsMissingValues() {
        PinRegistry pins = new PinRegistry();
        assertThrows(IllegalArgumentException.class, () -> pins.setPin(null, new Pin("1234")));
        assertThrows(IllegalArgumentException.class, () -> pins.setPin(new BankAccount(), null));
    }

    // ==================== Split deposits ====================

    @Test
    public void testSharesFollowPercentages() {
        assertEquals(List.of(60.0, 40.0), SplitDeposit.calculateShares(100, List.of(60, 40)));
    }

    @Test
    public void testThreeWaySplit() {
        assertEquals(List.of(3.30, 3.30, 3.40), SplitDeposit.calculateShares(10, List.of(33, 33, 34)));
    }

    //$0.05 split 50/50 is 2.5 cents each: the extra cent goes to the first account
    @Test
    public void testLeftoverCentGoesToFirstAccount() {
        assertEquals(List.of(0.03, 0.02), SplitDeposit.calculateShares(0.05, List.of(50, 50)));
    }

    //No money is lost or created by rounding
    @Test
    public void testSharesAlwaysAddUpToTheDeposit() {
        List<Double> shares = SplitDeposit.calculateShares(100.01, List.of(33, 33, 34));
        BigDecimal total = BigDecimal.ZERO;
        for (double share : shares) {
            total = total.add(BigDecimal.valueOf(share));
        }
        assertEquals(0, total.compareTo(new BigDecimal("100.01")));
        assertEquals(List.of(33.01, 33.00, 34.00), shares);
    }

    @Test
    public void testPercentagesMustAddUpTo100() {
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(100, List.of(50, 40)));
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(100, List.of(60, 50)));
    }

    @Test
    public void testZeroOrNegativePercentageIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(100, List.of(100, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(100, List.of(110, -10)));
    }

    @Test
    public void testNeedsAtLeastTwoAccounts() {
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(100, List.of(100)));
    }

    @Test
    public void testInvalidAmountsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(0, List.of(50, 50)));
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(-20, List.of(50, 50)));
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(Double.NaN, List.of(50, 50)));
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(10.005, List.of(50, 50)));
    }

    //$0.01 cannot be split 50/50: one account would get $0.00
    @Test
    public void testDepositTooSmallToSplitIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.calculateShares(0.01, List.of(50, 50)));
    }

    //Depositing into the accounts 

    @Test
    public void testDepositUpdatesEachAccount() {
        BankAccount checking = new BankAccount();
        BankAccount savings = new BankAccount();
        SplitDeposit.deposit(100, List.of(checking, savings), List.of(70, 30));
        assertEquals(70, checking.getBalance(), 0.001);
        assertEquals(30, savings.getBalance(), 0.001);
    }

    @Test
    public void testDepositReturnsEachShare() {
        BankAccount first = new BankAccount();
        BankAccount second = new BankAccount();
        List<Double> shares = SplitDeposit.deposit(0.05, List.of(first, second), List.of(50, 50));
        assertEquals(List.of(0.03, 0.02), shares);
    }

    @Test
    public void testDepositIsRecordedInEachHistory() {
        BankAccount checking = new BankAccount();
        BankAccount savings = new BankAccount();
        SplitDeposit.deposit(100, List.of(checking, savings), List.of(70, 30));
        assertEquals("Deposit: +70.0, Balance: 70.0", checking.getTransactionHistory().get(0));
        assertEquals("Deposit: +30.0, Balance: 30.0", savings.getTransactionHistory().get(0));
    }

    //If any account can't take its share, no account gets anything
    @Test
    public void testClosedAccountMeansNothingIsDeposited() {
        BankAccount open = new BankAccount();
        BankAccount closed = new BankAccount();
        closed.close();
        assertThrows(IllegalStateException.class,
                () -> SplitDeposit.deposit(100, List.of(open, closed), List.of(50, 50)));
        assertEquals(0, open.getBalance(), 0.001);
        assertEquals(0, open.getTransactionHistory().size());
    }

    @Test
    public void testFrozenAccountMeansNothingIsDeposited() {
        BankAccount open = new BankAccount();
        BankAccount frozen = new BankAccount();
        frozen.freeze();
        assertThrows(IllegalStateException.class,
                () -> SplitDeposit.deposit(100, List.of(open, frozen), List.of(50, 50)));
        assertEquals(0, open.getBalance(), 0.001);
    }

    @Test
    public void testSameAccountTwiceIsRejected() {
        BankAccount account = new BankAccount();
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.deposit(100, List.of(account, account), List.of(50, 50)));
        assertEquals(0, account.getBalance(), 0.001);
    }

    @Test
    public void testEachAccountNeedsAPercentage() {
        BankAccount first = new BankAccount();
        BankAccount second = new BankAccount();
        assertThrows(IllegalArgumentException.class,
                () -> SplitDeposit.deposit(100, List.of(first, second), List.of(100)));
        assertEquals(0, first.getBalance(), 0.001);
    }

    //Customer menu 
    @Test
    public void testCustomerMenuSplitsDeposit() {
        String out = runApp(
        "1", "2", "Alex", "1234", "1234",
        "3", "4321", "4321",
        "17", "100", "60", "40", "18", "3");
        assertTrue(out.contains("Deposited $60.00 into Account 1 (60%)"));
        assertTrue(out.contains("Deposited $40.00 into Account 2 (40%)"));
    }

    @Test
    public void testCustomerMenuSkipsAccountsGivenZero() {
        String out = runApp(
        "1", "2", "Alex", "1234", "1234",
        "3", "4321", "4321",
        "3", "4567", "4567",
        "17", "50", "50", "0", "50", "18", "3");
        assertTrue(out.contains("Deposited $25.00 into Account 1 (50%)"));
        assertTrue(out.contains("Deposited $25.00 into Account 3 (50%)"));
        assertFalse(out.contains("into Account 2"));
    }

    @Test
    public void testCustomerMenuNeedsTwoAccounts() {
       String out = runApp(
        "1", "2", "Alex", "1234", "1234",
        "17", "18", "3");
        assertTrue(out.contains("You need at least two open, unfrozen accounts to split a deposit."));
    }

    @Test
    public void testCustomerMenuRejectsBadPercentages() {
        String out = runApp(
        "1", "2", "Alex", "1234", "1234",
        "3", "4321", "4321",
        "17", "100", "50", "40", "18", "3");
        assertTrue(out.contains("Percentages must add up to 100. No money was deposited."));
    }

    @Test
    public void testCustomerMenuRejectsNonNumberPercentage() {
        String out = runApp(
        "1", "2", "Alex", "1234", "1234",
        "3", "4321", "4321",
        "17", "100", "half", "18", "3");
        assertTrue(out.contains("Percentages must be whole numbers. No money was deposited."));
    }
    @Test
    public void testMenuRejectsAmountThatWouldRound() {
        String out = runApp(
            "1", "2", "Alex", "1234", "1234",
            "3", "4321", "4321",
            "17", "100000000000000.01", "6", "18", "3");
        assertTrue(out.contains("No money was deposited."));
        assertTrue(out.contains("Total balance: $0.00"));
    }

    @Test
    public void testRejectsShareThatWouldRound() {
        assertThrows(IllegalArgumentException.class, () ->
            SplitDeposit.calculateShares(200_000_000_000_000.06, List.of(60, 40)));
    }

    @Test
    public void testLostCentPreventsPartialDeposit() {
        assertSplitRejected(1e15, 0.02);
    }

    @Test
    public void testOverflowPreventsPartialDeposit() {
        assertSplitRejected(1.7e308, 1e308);
    }

    private void assertSplitRejected(double secondBalance, double amount) {
    BankAccount first = new BankAccount();
    BankAccount second = new BankAccount();
    second.deposit(secondBalance);
    List<String> history = second.getTransactionHistory();

    assertThrows(IllegalArgumentException.class, () ->
            SplitDeposit.deposit(amount, List.of(first, second), List.of(50, 50)));

    assertEquals(0.0, first.getBalance());
    assertEquals(secondBalance, second.getBalance());
    assertTrue(first.getTransactionHistory().isEmpty());
    assertEquals(history, second.getTransactionHistory());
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
