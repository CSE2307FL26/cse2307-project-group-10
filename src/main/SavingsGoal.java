package main;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class SavingsGoal {

    private final double target;

    public SavingsGoal(double target) {
        if (target <= 0 || !Double.isFinite(target)) {
            throw new IllegalArgumentException("Savings goal must be more than $0.00");
        }
        this.target = target;
    }

    public double getTarget() {
        return target;
    }

    //How much more the account needs to reach the goal, or 0 once it is reached
    public double getAmountRemaining(BankAccount account) {
        BigDecimal remaining = BigDecimal.valueOf(target).subtract(BigDecimal.valueOf(account.getBalance()));
        if (remaining.signum() <= 0) {
            return 0;
        }
        return remaining.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public boolean isReached(BankAccount account) {
        return getAmountRemaining(account) == 0;
    }
}