package test;

import main.BankAccount;
import main.Currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

public class CurrencyTest {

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
