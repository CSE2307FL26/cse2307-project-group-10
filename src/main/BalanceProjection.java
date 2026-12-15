package main;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Read-only "what if" view of an account's future balance. Never changes the account.
public class BalanceProjection {

    private final BankAccount account;

    public BalanceProjection(BankAccount account) {
        this.account = account;
    }

    // Shows what the balance would be after compounding monthlyRate for the given
    // months.
    public double projectBalance(double monthlyRate, int months) {
        if (account.isClosed()) {
            throw new IllegalStateException("Account is closed");
        }
        if (monthlyRate < 0 || !Double.isFinite(monthlyRate) || months < 0) {
            throw new IllegalArgumentException("Invalid projection");
        }
        if (account.getBalance() < 0) {
            throw new IllegalStateException("Account balance is negative");
        }
        double projected = account.getBalance();
        BigDecimal rate = BigDecimal.valueOf(monthlyRate);
        for (int i = 0; i < months; i++) {
            BigDecimal balance = BigDecimal.valueOf(projected);
            BigDecimal interest = balance.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            projected = BatchFeeCollector.exactDouble(balance.add(interest));
        }
        return projected;
    }

    // Interest earned over the projection, computed from the rounded amounts so
    // that it always
    // equals projected balance minus current balance on screen.
    public double projectInterest(double monthlyRate, int months) {
        double projected = projectBalance(monthlyRate, months);
        return roundToCents(projected - roundToCents(account.getBalance()));
    }

    // Rounds to the nearest cent, half up (1.005 -> 1.01). BigDecimal.valueOf
    // avoids floating-point error
    private static double roundToCents(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
