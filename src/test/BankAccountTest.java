package test;

import main.BalanceProjection;
import main.BankAccount;
import main.Currency;
import main.SavingsGoal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;

import org.junit.jupiter.api.Test;

// Tests for a single bank account: deposits, withdrawals, transfers, history,
// freeze, close, projection, savings goal and foreign currency deposits.
public class BankAccountTest {

    // ==================== Bank account ====================

    @Test
    public void testDeposit() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(50);
        assertEquals(50, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testInvalidDeposit() {
        BankAccount testAccount = new BankAccount();
        try {
            testAccount.deposit(-50);
            fail();
        } catch (IllegalArgumentException e) {
        }
    }

    @Test
    public void testCollectFee() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(50);
        testAccount.collectFee(10);
        assertEquals(40, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testNegativeFee() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(50);
        assertThrows(IllegalArgumentException.class, () -> testAccount.collectFee(-10));
    }

    @Test
    public void testFeeExceedsBalance() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(20);
        testAccount.collectFee(30);
        assertEquals(-10, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testApplyInterest() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(100);
        testAccount.applyInterest(0.05);
        assertEquals(105, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testWithdrawFullBalanceAfterInterest(){
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(3.30);
        testAccount.applyInterest(0.05);
        testAccount.withdraw(3.47); 
        assertEquals(0.0, testAccount.getBalance());
    }
    @Test
    public void testNegativeInterest() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(100);
        assertThrows(IllegalArgumentException.class, () -> testAccount.applyInterest(-0.05));
        assertEquals(100, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testInterestOnZeroBalance() {
        BankAccount testAccount = new BankAccount();
        testAccount.applyInterest(0.05);
        assertEquals(0, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testInterestOnNegativeBalance() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(20);
        testAccount.collectFee(30); // balance is now -10
        assertThrows(IllegalStateException.class, () -> testAccount.applyInterest(0.05));
        assertEquals(-10, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testNewAccountBalanceIsZero() {
        BankAccount testAccount = new BankAccount();
        assertEquals(0, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testBalanceAfterMultipleDeposits() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(20);
        testAccount.deposit(30);
        assertEquals(50, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testSeperateAccountsSeperateBalances() {
        BankAccount account1 = new BankAccount();
        BankAccount account2 = new BankAccount();

        account1.deposit(50);
        account2.deposit(30);
        assertEquals(50, account1.getBalance(), 0.01);
        assertEquals(30, account2.getBalance(), 0.01);
    }

    @Test
    public void testDepositCreatesTransactionHistory() {
        BankAccount testAccount = new BankAccount();

        testAccount.deposit(100);
        assertEquals(1, testAccount.getTransactionHistory().size());
        assertEquals("Deposit: +100.0, Balance: 100.0", testAccount.getTransactionHistory().get(0));
    }

    @Test
    public void testNewAccountHasNoTransactionHistory() {
        BankAccount testAccount = new BankAccount();
        assertEquals(0, testAccount.getTransactionHistory().size());
    }

    @Test
    public void testTransactionHistoryKeepsOrder() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(100);
        testAccount.deposit(50);
        assertEquals(2, testAccount.getTransactionHistory().size());
        assertEquals("Deposit: +100.0, Balance: 100.0", testAccount.getTransactionHistory().get(0));
        assertEquals("Deposit: +50.0, Balance: 150.0", testAccount.getTransactionHistory().get(1));
    }

    @Test
    public void testTransactionHistoryRecordsDepositFeeAndInterest(){
        BankAccount account = new BankAccount();

        account.deposit(100);
        account.collectFee(5);
        account.applyInterest(0.10);

        assertEquals(List.of(
                "Deposit: +100.0, Balance: 100.0",
                "Fee collected: -5.0, Balance: 95.0",
                "Interest added: +9.5, Balance: 104.5"
        ), account.getTransactionHistory());
        assertEquals(104.5, account.getBalance(), 0.01);
    }

    @Test
    public void testInvalidDepositDoesNotCreateTransactionHistory() {
        BankAccount testAccount = new BankAccount();
        try {
            testAccount.deposit(-50);
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
        assertEquals(0, testAccount.getTransactionHistory().size());
    }

    @Test
    public void testReturnedHistoryDoesNotChangeAccount() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(100);

        testAccount.getTransactionHistory().clear();
        assertEquals(1, testAccount.getTransactionHistory().size());
    }

    // Test withdraw functionality
    @Test
    public void testWithdraw() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(100);
        testAccount.withdraw(40);
        assertEquals(60, testAccount.getBalance(), 0.01);
    }

    // Test whether you can withdraw your entire balance
    @Test
    public void testWithdrawFullBalance() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(50);
        testAccount.withdraw(50);
        assertEquals(0, testAccount.getBalance(), 0.01);
    }

    // Test whether you can withdraw a negative balance
    @Test
    public void testInvalidWithdraw() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(50);
        try {
            testAccount.withdraw(-20);
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
        assertEquals(50, testAccount.getBalance(), 0.01);
    }

    // Test whether you can withdraw more than is in your account balance
    @Test
    public void testWithdrawOverdraft() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(50);
        try {
            testAccount.withdraw(100);
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
        assertEquals(50, testAccount.getBalance(), 0.01);
    }

    // Testing double functionality after PR review
    @Test
    public void testWithdrawDecimal() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(100);
        testAccount.withdraw(12.50);
        assertEquals(87.50, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testWithdrawDecimalFromDecimalBalance() {
        BankAccount testAccount = new BankAccount();
        testAccount.deposit(20.75);
        testAccount.withdraw(5.25);
        assertEquals(15.50, testAccount.getBalance(), 0.01);
    }

    @Test
    public void testTransferMoney() {
        BankAccount first = new BankAccount();
        BankAccount second = new BankAccount();

        first.deposit(100);
        first.transferTo(second, 40);

        assertEquals(60, first.getBalance(), 0.01);
        assertEquals(40, second.getBalance(), 0.01);
    }

    @Test
    public void testNotEnoughMoney() {
        BankAccount first = new BankAccount();
        BankAccount second = new BankAccount();

        first.deposit(20);

        try {
            first.transferTo(second, 50);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals(20, first.getBalance(), 0.01);
            assertEquals(0, second.getBalance(), 0.01);
        }
    }

    @Test
    public void testInvalidAmount() {
        BankAccount first = new BankAccount();
        BankAccount second = new BankAccount();

        first.deposit(100);

        try {
            first.transferTo(second, -10);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals(100, first.getBalance(), 0.01);
        }
    }

    @Test
    public void testSameAccount() {
        BankAccount first = new BankAccount();
        first.deposit(100);

        try {
            first.transferTo(first, 20);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals(100, first.getBalance(), 0.01);
        }
    }

    @Test
    public void testTransferFromClosedAccount() {
        BankAccount source = new BankAccount();
        BankAccount destination = new BankAccount();
        source.close();
        destination.deposit(50);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> source.transferTo(destination, 10));

        assertEquals(0, source.getBalance(), 0.01);
        assertEquals(50, destination.getBalance(), 0.01);
    }

    @Test
    public void testCloseAccount() {
        BankAccount account = new BankAccount();

        account.close();

        assertEquals(true, account.isClosed());
    }

    @Test
    public void testCloseWithMoney() {
        BankAccount account = new BankAccount();
        account.deposit(100);

        try {
            account.close();
            fail();
        } catch (IllegalStateException e) {
            assertEquals(false, account.isClosed());
        }
    }

    @Test
    public void testDepositAfterClose() {
        BankAccount account = new BankAccount();
        account.close();

        try {
            account.deposit(50);
            fail();
        } catch (IllegalStateException e) {
            assertEquals(0, account.getBalance(), 0.01);
        }
    }

    @Test
    public void testDefaultAccountName() {
        BankAccount account = new BankAccount();
        assertEquals("Unnamed Account", account.getAccountName());
    }

    @Test
    public void testRenameAccount() {
        BankAccount account = new BankAccount();

        account.setAccountName("Savings");
        assertEquals("Savings", account.getAccountName());
    }

    @Test
    public void testEmptyAccountName() {
        BankAccount account = new BankAccount();

        assertThrows(IllegalArgumentException.class,
                () -> account.setAccountName(""));
    }

    @Test
    public void testBlankAccountName() {
        BankAccount account = new BankAccount();
        assertThrows(IllegalArgumentException.class,
                () -> account.setAccountName("   "));
    }

    @Test
    public void testRenameDoesNotChangeBalance() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.setAccountName("Savings");
        assertEquals(100, account.getBalance(), 0.01);
    }

    @Test
    public void testRenameOnlyOneAccount() {
        BankAccount account1 = new BankAccount();
        BankAccount account2 = new BankAccount();

        account2.setAccountName("Savings");

        assertEquals("Unnamed Account", account1.getAccountName());
        assertEquals("Savings", account2.getAccountName());
    }

    @Test
    public void testNewAccountIsNotFrozen() {
        BankAccount account = new BankAccount();
        assertEquals(false, account.isFrozen());
    }

    @Test
    public void testFreezeAccount() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.freeze();
        assertEquals(true, account.isFrozen());
        assertEquals(100, account.getBalance(), 0.01);
    }

    @Test
    public void testUnfreezeAccount() {
        BankAccount account = new BankAccount();
        account.freeze();
        account.unfreeze();
        assertEquals(false, account.isFrozen());
    }

    @Test
    public void testFreezeAlreadyFrozenAccount() {
        BankAccount account = new BankAccount();
        account.freeze();
        assertThrows(IllegalStateException.class, () -> account.freeze());
        assertEquals(true, account.isFrozen());
    }

    @Test
    public void testUnfreezeAccountThatIsNotFrozen() {
        BankAccount account = new BankAccount();
        assertThrows(IllegalStateException.class, () -> account.unfreeze());
        assertEquals(false, account.isFrozen());
    }

    @Test
    public void testFreezeClosedAccount() {
        BankAccount account = new BankAccount();
        account.close();
        assertThrows(IllegalStateException.class, () -> account.freeze());
        assertEquals(false, account.isFrozen());
    }

    @Test
    public void testDepositToFrozenAccount() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.freeze();
        assertThrows(IllegalStateException.class, () -> account.deposit(50));
        assertEquals(100, account.getBalance(), 0.01);
        assertEquals(1, account.getTransactionHistory().size());
    }
  
    @Test
    public void testProjectBalanceOneMonth() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertEquals(105, new BalanceProjection(account).projectBalance(0.05, 1), 0.01);
    }

    @Test
    public void testProjectBalanceCompoundsMonthly() {
        BankAccount account = new BankAccount();
        account.deposit(1000);
         // Round each monthly interest payment to the nearest cent.
        assertEquals(1126.84, new BalanceProjection(account).projectBalance(0.01, 12), 0.001);
    }

    @Test
    public void testProjectionMatchesApplyingInterestEachMonth() {
        BankAccount projected = new BankAccount();
        BankAccount applied = new BankAccount();
        projected.deposit(250);
        applied.deposit(250);

        applied.applyInterest(0.02);
        applied.applyInterest(0.02);
        applied.applyInterest(0.02);

        assertEquals(applied.getBalance(), new BalanceProjection(projected).projectBalance(0.02, 3), 0.01);
    }

    @Test
    public void testProjectBalanceZeroMonths() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertEquals(100, new BalanceProjection(account).projectBalance(0.05, 0), 0.01);
    }

    @Test
    public void testProjectBalanceZeroRate() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertEquals(100, new BalanceProjection(account).projectBalance(0, 12), 0.01);
    }

    @Test
    public void testProjectBalanceZeroBalance() {
        BankAccount account = new BankAccount();
        assertEquals(0, new BalanceProjection(account).projectBalance(0.05, 12), 0.01);
    }

    @Test
    public void testProjectBalanceDoesNotChangeAccount() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        new BalanceProjection(account).projectBalance(0.05, 12);
        assertEquals(100, account.getBalance(), 0.01);
        assertEquals(1, account.getTransactionHistory().size());
    }

    @Test
    public void testWithdrawFromFrozenAccount() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.freeze();
        assertThrows(IllegalStateException.class, () -> account.withdraw(40));
        assertEquals(100, account.getBalance(), 0.01);
    }

    @Test
    public void testTransferFromFrozenAccount() {
        BankAccount source = new BankAccount();
        BankAccount destination = new BankAccount();
        source.deposit(100);
        source.freeze();
        assertThrows(IllegalStateException.class, () -> source.transferTo(destination, 40));
        assertEquals(100, source.getBalance(), 0.01);
        assertEquals(0, destination.getBalance(), 0.01);
    }

    @Test
    public void testTransferToFrozenAccount() {
        BankAccount source = new BankAccount();
        BankAccount destination = new BankAccount();
        source.deposit(100);
        destination.freeze();
        assertThrows(IllegalStateException.class, () -> source.transferTo(destination, 40));
        assertEquals(100, source.getBalance(), 0.01);
        assertEquals(0, destination.getBalance(), 0.01);
    }

    @Test
    public void testCloseFrozenAccount() {
        BankAccount account = new BankAccount();
        account.freeze();
        assertThrows(IllegalStateException.class, () -> account.close());
        assertEquals(false, account.isClosed());
    }

    @Test
    public void testUnfreezeRestoresTransactions() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.freeze();
        account.unfreeze();
        account.deposit(50);
        account.withdraw(30);
        assertEquals(120, account.getBalance(), 0.01);
    }

    //Admin should still apply to a frozen account
    @Test
    public void testCollectFeeFromFrozenAccount() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.freeze();
        account.collectFee(10);
        assertEquals(90, account.getBalance(), 0.01);
    }

    @Test
    public void testApplyInterestToFrozenAccount() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.freeze();
        account.applyInterest(0.05);
        assertEquals(105, account.getBalance(), 0.01);
    }

    @Test
    public void testFreezeOnlyAffectsOneAccount() {
        BankAccount account1 = new BankAccount();
        BankAccount account2 = new BankAccount();
        account1.freeze();
        account2.deposit(50);
        assertEquals(true, account1.isFrozen());
        assertEquals(false, account2.isFrozen());
        assertEquals(50, account2.getBalance(), 0.01);
    }
  
    @Test
    public void testProjectBalanceNegativeMonths() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertThrows(IllegalArgumentException.class, () -> new BalanceProjection(account).projectBalance(0.05, -1));
    }

    @Test
    public void testProjectBalanceNegativeRate() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertThrows(IllegalArgumentException.class, () -> new BalanceProjection(account).projectBalance(-0.05, 12));
    }

    @Test
    public void testProjectBalanceInvalidRate() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertThrows(IllegalArgumentException.class,
            () -> new BalanceProjection(account).projectBalance(Double.NaN, 12));
        assertThrows(IllegalArgumentException.class,
            () -> new BalanceProjection(account).projectBalance(Double.POSITIVE_INFINITY, 12));
    }

    @Test
    public void testProjectBalanceNegativeBalance() {
        BankAccount account = new BankAccount();
        account.deposit(20);
        account.collectFee(30);   // balance is now -10
        assertThrows(IllegalStateException.class, () -> new BalanceProjection(account).projectBalance(0.05, 12));
    }

    @Test
    public void testProjectBalanceClosedAccount() {
        BankAccount account = new BankAccount();
        account.close();
        assertThrows(IllegalStateException.class, () -> new BalanceProjection(account).projectBalance(0.05, 12));
    }

    @Test
    public void testProjectBalanceRoundsToNearestCent() {
        BankAccount account = new BankAccount();
        account.deposit(1.00);
        //1.00 * 1.005 = 1.005, which rounds half up to 1.01
        assertEquals(1.01, new BalanceProjection(account).projectBalance(0.005, 1), 0.001);
    }

    @Test
    public void testProjectedInterestMatchesDisplayedBalances() {
        BankAccount account = new BankAccount();
        account.deposit(1.00);
        double projected = new BalanceProjection(account).projectBalance(0.005, 1);
        double interest = new BalanceProjection(account).projectInterest(0.005, 1);
        //$1.01 projected - $1.00 current must show $0.01 interest, not $0.00
        assertEquals(0.01, interest, 0.001);
        assertEquals(projected - account.getBalance(), interest, 0.001);
    }

    @Test
    public void testProjectedInterestCompounds() {
        BankAccount account = new BankAccount();
        account.deposit(1000);
        assertEquals(126.84, new BalanceProjection(account).projectInterest(0.01, 12), 0.001);
    }

    @Test
    public void testProjectedInterestZeroMonths() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertEquals(0, new BalanceProjection(account).projectInterest(0.05, 0), 0.001);
    }

    @Test
    public void testProjectedInterestRejectsInvalidInput() {
        BankAccount account = new BankAccount();
        account.deposit(100);
        assertThrows(IllegalArgumentException.class, () -> new BalanceProjection(account).projectInterest(-0.05, 12));
        assertThrows(IllegalArgumentException.class, () -> new BalanceProjection(account).projectInterest(0.05, -1));
    }

    //Testing savings goals
    @Test
    public void testSavingsGoalStoresTarget() {
        SavingsGoal goal = new SavingsGoal(500);
        assertEquals(500, goal.getTarget(), 0.01);
    }

    @Test
    public void testSavingsGoalAmountRemaining() {
        BankAccount account = new BankAccount();
        account.deposit(200);
        SavingsGoal goal = new SavingsGoal(500);
        assertEquals(300, goal.getAmountRemaining(account), 0.01);
        assertEquals(false, goal.isReached(account));
    }

    @Test
    public void testSavingsGoalUpdatesAfterDeposit() {
        BankAccount account = new BankAccount();
        SavingsGoal goal = new SavingsGoal(100);
        account.deposit(40);
        assertEquals(60, goal.getAmountRemaining(account), 0.01);
        account.deposit(25);
        assertEquals(35, goal.getAmountRemaining(account), 0.01);
    }

    @Test
    public void testSavingsGoalReachedExactly() {
        BankAccount account = new BankAccount();
        account.deposit(500);
        SavingsGoal goal = new SavingsGoal(500);
        assertEquals(0, goal.getAmountRemaining(account), 0.01);
        assertEquals(true, goal.isReached(account));
    }

    @Test
    public void testSavingsGoalPastTarget() {
        BankAccount account = new BankAccount();
        account.deposit(750);
        SavingsGoal goal = new SavingsGoal(500);
        assertEquals(0, goal.getAmountRemaining(account), 0.01);
        assertEquals(true, goal.isReached(account));
    }

    @Test
    public void testSavingsGoalWithDecimals() {
        BankAccount account = new BankAccount();
        account.deposit(50.05);
        SavingsGoal goal = new SavingsGoal(100.10);
        assertEquals(50.05, goal.getAmountRemaining(account), 0.001);
    }

    @Test
    public void testSavingsGoalRejectsZeroAndNegative() {
        assertThrows(IllegalArgumentException.class, () -> new SavingsGoal(0));
        assertThrows(IllegalArgumentException.class, () -> new SavingsGoal(-50));
    }

    //Testing reopening closed accounts
    @Test
    public void testReopenClosedAccount() {
        BankAccount account = new BankAccount();
        account.close();
        account.reopen();
        assertEquals(false, account.isClosed());
    }

    @Test
    public void testReopenedAccountAcceptsDeposits() {
        BankAccount account = new BankAccount();
        account.close();
        account.reopen();
        account.deposit(50);
        assertEquals(50, account.getBalance(), 0.01);
    }

    @Test
    public void testReopenOpenAccountIsRejected() {
        BankAccount account = new BankAccount();
        assertThrows(IllegalStateException.class, () -> account.reopen());
        assertEquals(false, account.isClosed());
    }

    @Test
    public void testReopenTwiceIsRejected() {
        BankAccount account = new BankAccount();
        account.close();
        account.reopen();
        assertThrows(IllegalStateException.class, () -> account.reopen());
    }

    @Test
    public void testReopenedAccountCanBeClosedAgain() {
        BankAccount account = new BankAccount();
        account.close();
        account.reopen();
        account.close();
        assertEquals(true, account.isClosed());
    }

    // ==================== Foreign currency deposits ====================

    @Test
    public void testFiveCurrenciesOffered() {
        assertEquals(5, Currency.values().length);
    }

    @Test
    public void testEuroToUsd() {
        assertEquals(108.00, Currency.EUR.toUsd(100), 0.001);
    }

    @Test
    public void testPoundToUsd() {
        assertEquals(127.00, Currency.GBP.toUsd(100), 0.001);
    }

    @Test
    public void testYenToUsd() {
        assertEquals(6.70, Currency.JPY.toUsd(1000), 0.001);
    }

    @Test
    public void testYuanToUsd() {
        assertEquals(14.00, Currency.CNY.toUsd(100), 0.001);
    }

    @Test
    public void testAustralianDollarToUsd() {
        assertEquals(66.00, Currency.AUD.toUsd(100), 0.001);
    }

    @Test
    public void testConversionRoundsHalfUpToCent() {
        // 0.5 EUR * 1.08 = 0.54 exactly; 12.345 EUR * 1.08 = 13.3326 -> 13.33
        assertEquals(0.54, Currency.EUR.toUsd(0.5), 0.0001);
        assertEquals(13.33, Currency.EUR.toUsd(12.345), 0.0001);
        // 75 JPY * 0.0067 = 0.5025 -> 0.50
        assertEquals(0.50, Currency.JPY.toUsd(75), 0.0001);
    }

    @Test
    public void testDecimalConversionIsExact() {
        // 0.1 + 0.2 style errors must not appear: 10.10 EUR * 1.08 = 10.908 -> 10.91
        assertEquals(10.91, Currency.EUR.toUsd(10.10));
    }

    @Test
    public void testZeroAndNegativeAmountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Currency.EUR.toUsd(0));
        assertThrows(IllegalArgumentException.class, () -> Currency.EUR.toUsd(-50));
    }

    @Test
    public void testNonNumberAmountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Currency.GBP.toUsd(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Currency.GBP.toUsd(Double.POSITIVE_INFINITY));
    }

    @Test
    public void testAmountTooSmallToConvertIsRejected() {
        // 0.5 JPY * 0.0067 = 0.00335 -> rounds to $0.00
        assertThrows(IllegalArgumentException.class, () -> Currency.JPY.toUsd(0.5));
    }

    @Test
    public void testDescribeRate() {
        assertEquals("1 EUR = $1.08", Currency.EUR.describeRate());
        assertEquals("1 JPY = $0.0067", Currency.JPY.describeRate());
    }

    @Test
    public void testConvertedDepositUpdatesBalanceAndHistory() {
        BankAccount account = new BankAccount();
        account.deposit(Currency.EUR.toUsd(100));
        assertEquals(108.00, account.getBalance(), 0.001);
        assertEquals("Deposit: +108.0, Balance: 108.0", account.getTransactionHistory().get(0));
    }

    @Test
    public void testConvertedDepositIntoClosedAccountIsRejected() {
        BankAccount account = new BankAccount();
        account.close();
        double dollars = Currency.GBP.toUsd(10);
        assertThrows(IllegalStateException.class, () -> account.deposit(dollars));
        assertEquals(0, account.getBalance(), 0.001);
    }
}
