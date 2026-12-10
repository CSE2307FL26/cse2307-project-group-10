package test;

import main.Bank;
import main.BankAccount;
import main.WithdrawalLimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class WithdrawalLimitTest {

    @Test
    public void testNoLimitAllowsAnyAmount() {
        assertFalse(WithdrawalLimit.none().hasLimit());
        assertTrue(WithdrawalLimit.none().allows(1_000_000));
    }

    @Test
    public void testZeroMeansNoLimit() {
        assertFalse(WithdrawalLimit.of(0).hasLimit());
    }

    @Test
    public void testLimitAllowsAmountUpToMaximum() {
        WithdrawalLimit limit = WithdrawalLimit.of(100);
        assertTrue(limit.allows(99.99));
        assertTrue(limit.allows(100));
        assertFalse(limit.allows(100.01));
    }

    @Test
    public void testDecimalLimitIsExact() {
        WithdrawalLimit limit = WithdrawalLimit.of(19.99);
        assertTrue(limit.allows(19.99));
        assertFalse(limit.allows(20.00));
    }

    @Test
    public void testNegativeLimitIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> WithdrawalLimit.of(-5));
    }

    @Test
    public void testNonNumberLimitIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> WithdrawalLimit.of(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> WithdrawalLimit.of(Double.POSITIVE_INFINITY));
    }

    @Test
    public void testDescribe() {
        assertEquals("No limit", WithdrawalLimit.none().describe());
        assertEquals("$50.00", WithdrawalLimit.of(50).describe());
    }

    @Test
    public void testNewAccountHasNoLimit() {
        assertFalse(new BankAccount().getWithdrawalLimit().hasLimit());
    }

    @Test
    public void testWithdrawAtLimitSucceeds() {
        BankAccount account = accountWith(200);
        account.setWithdrawalLimit(WithdrawalLimit.of(50));
        account.withdraw(50);
        assertEquals(150, account.getBalance(), 0.01);
    }

    @Test
    public void testWithdrawOverLimitIsRejected() {
        BankAccount account = accountWith(200);
        account.setWithdrawalLimit(WithdrawalLimit.of(50));
        assertThrows(IllegalStateException.class, () -> account.withdraw(60));
        assertEquals(200, account.getBalance(), 0.01);
        assertEquals(1, account.getTransactionHistory().size());
    }

    @Test
    public void testRemovingLimitAllowsLargeWithdrawal() {
        BankAccount account = accountWith(200);
        account.setWithdrawalLimit(WithdrawalLimit.of(50));
        account.setWithdrawalLimit(WithdrawalLimit.none());
        account.withdraw(150);
        assertEquals(50, account.getBalance(), 0.01);
    }

    @Test
    public void testLimitDoesNotApplyToTransfers() {
        BankAccount account = accountWith(200);
        BankAccount other = new BankAccount();
        account.setWithdrawalLimit(WithdrawalLimit.of(50));
        account.transferTo(other, 100);
        assertEquals(100, other.getBalance(), 0.01);
    }

    @Test
    public void testCannotSetLimitOnClosedAccount() {
        BankAccount account = new BankAccount();
        account.close();
        assertThrows(IllegalStateException.class, () -> account.setWithdrawalLimit(WithdrawalLimit.of(50)));
    }

    @Test
    public void testSettingLimitIsLoggedForAdmin() {
        Bank bank = new Bank();
        BankAccount account = bank.createAccount();
        bank.setWithdrawalLimit(account, WithdrawalLimit.of(75));
        assertEquals("Set withdrawal limit for Account ID " + account.getAccountId() + " to $75.00.",
                bank.getAdminActivityLog().get(0));
    }

    @Test
    public void testEachAccountHasItsOwnLimit() {
        Bank bank = new Bank();
        BankAccount first = bank.createAccount();
        BankAccount second = bank.createAccount();
        bank.setWithdrawalLimit(first, WithdrawalLimit.of(50));
        bank.setWithdrawalLimit(second, WithdrawalLimit.of(500));
        assertEquals("$50.00", first.getWithdrawalLimit().describe());
        assertEquals("$500.00", second.getWithdrawalLimit().describe());
    }

    @Test
    public void testLimitOnOneAccountDoesNotAffectAnother() {
        Bank bank = new Bank();
        BankAccount limited = bank.createAccount();
        BankAccount other = bank.createAccount();
        other.deposit(200);
        bank.setWithdrawalLimit(limited, WithdrawalLimit.of(50));
        other.withdraw(150);
        assertEquals(50, other.getBalance(), 0.01);
    }

    @Test
    public void testFindAccountById() {
        Bank bank = new Bank();
        bank.createAccount();
        BankAccount second = bank.createAccount();
        assertSame(second, bank.findAccountById(second.getAccountId()));
    }

    @Test
    public void testFindUnknownAccountIdThrows() {
        Bank bank = new Bank();
        bank.createAccount();
        assertThrows(IllegalArgumentException.class, () -> bank.findAccountById(-1));
    }

    @Test
    public void testCustomerCannotWithdrawOverLimitSetByAccountId() {
        Bank bank = new Bank();
        BankAccount limited = bank.createAccount();
        BankAccount unlimited = bank.createAccount();
        limited.deposit(200);
        unlimited.deposit(300);

        bank.setWithdrawalLimit(bank.findAccountById(limited.getAccountId()), WithdrawalLimit.of(50));

        assertThrows(IllegalStateException.class, () -> limited.withdraw(60));
        assertThrows(IllegalStateException.class, () -> limited.withdraw(50.01));
        limited.withdraw(50);
        unlimited.withdraw(150);
        assertEquals(150, limited.getBalance(), 0.01);
        assertEquals(150, unlimited.getBalance(), 0.01);
    }

    private BankAccount accountWith(double balance) {
        BankAccount account = new BankAccount();
        account.deposit(balance);
        return account;
    }
}
