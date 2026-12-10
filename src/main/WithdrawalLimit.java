package main;

import java.math.BigDecimal;

// The largest amount that can be taken out of an account in one withdrawal.
public class WithdrawalLimit {

    private static final WithdrawalLimit NO_LIMIT = new WithdrawalLimit(0);

    private final double maximum;

    private WithdrawalLimit(double maximum) {
        this.maximum = maximum;
    }

    public static WithdrawalLimit none() {
        return NO_LIMIT;
    }

    // 0 means "no limit"; a negative or non-finite maximum is invalid.
    public static WithdrawalLimit of(double maximum) {
        if (!Double.isFinite(maximum) || maximum < 0) {
            throw new IllegalArgumentException("Withdrawal limit cannot be negative");
        }
        if (maximum == 0) {
            return NO_LIMIT;
        }
        return new WithdrawalLimit(maximum);
    }

    public boolean hasLimit() {
        return maximum > 0;
    }

    public boolean allows(double amount) {
        if (!hasLimit()) {
            return true;
        }
        return BigDecimal.valueOf(amount).compareTo(BigDecimal.valueOf(maximum)) <= 0;
    }

    public String describe() {
        if (!hasLimit()) {
            return "No limit";
        }
        return String.format("$%.2f", maximum);
    }
}
