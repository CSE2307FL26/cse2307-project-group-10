package main;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

// Splits one deposit across several accounts by whole-number percentages.
public final class SplitDeposit {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal CENT = new BigDecimal("0.01");

    private final BigDecimal total;
    private final List<Integer> percents;

    // Checks the amount and percentages once, when the split is created.
    public SplitDeposit(double amount, List<Integer> percents) {
        validateAmount(amount);
        validatePercents(percents);
        this.total = BigDecimal.valueOf(amount);
        this.percents = new ArrayList<>(percents);
    }

    public static List<Double> calculateShares(double amount, List<Integer> percents) {
        return new SplitDeposit(amount, percents).getShares();
    }

    // Each account's share, rounded down to the cent; leftover cents go to the first accounts.
    public List<Double> getShares() {
        List<BigDecimal> shares = new ArrayList<>();
        BigDecimal assigned = BigDecimal.ZERO;
        for (int percent : percents) {
            BigDecimal share = total.multiply(BigDecimal.valueOf(percent))
                    .divide(HUNDRED, 2, RoundingMode.DOWN);
            shares.add(share);
            assigned = assigned.add(share);
        }
        distributeLeftoverCents(shares, total.subtract(assigned));
        return toExactShares(shares);
    }

    private static void distributeLeftoverCents(List<BigDecimal> shares, BigDecimal leftover) {
        for (int i = 0; leftover.signum() > 0; i = (i + 1) % shares.size()) {
            shares.set(i, shares.get(i).add(CENT));
            leftover = leftover.subtract(CENT);
        }
    }

    private static List<Double> toExactShares(List<BigDecimal> shares) {
        List<Double> result = new ArrayList<>();
        for (BigDecimal share : shares) {
            if (share.signum() == 0) {
                throw new IllegalArgumentException("Deposit is too small to split this way");
            }
            result.add(BatchFeeCollector.exactDouble(share));
        }
        return result;
    }

    // Checks everything first, then deposits each share. Returns the shares in account order.
    public static List<Double> deposit(double amount, List<BankAccount> accounts, List<Integer> percents) {
        if (accounts == null || percents == null || accounts.size() != percents.size()) {
            throw new IllegalArgumentException("Each account needs a percentage");
        }
        if (new HashSet<>(accounts).size() != accounts.size()) {
            throw new IllegalArgumentException("Each account can only be chosen once");
        }
        return new SplitDeposit(amount, percents).depositInto(accounts);
    }

    // Deposits this split into the given accounts, in the same order as the percentages.
    public List<Double> depositInto(List<BankAccount> accounts) {
        List<Double> shares = getShares();
        for (int i = 0; i < accounts.size(); i++) {
            validateCredit(accounts.get(i), shares.get(i));
        }
        for (int i = 0; i < accounts.size(); i++) {
            accounts.get(i).deposit(shares.get(i));
        }
        return shares;
    }

    static double parseAmount(String text) {
        BigDecimal entered = new BigDecimal(text.trim());
        double amount = BatchFeeCollector.exactDouble(entered);
        validateAmount(amount);
        return amount;
    }

    private static void validateCredit(BankAccount account, double share) {
        if (account.isClosed()) {
            throw new IllegalStateException(account.getAccountName() + " is closed");
        }
        if (account.isFrozen()) {
            throw new IllegalStateException(account.getAccountName() + " is frozen");
        }
        double balance = account.getBalance();
        if (!Double.isFinite(balance)) {
            throw new IllegalStateException("Invalid balance for " + account.getAccountName());
        }
        BigDecimal after = BigDecimal.valueOf(balance).add(BigDecimal.valueOf(share));
        BatchFeeCollector.exactDouble(after);
    }

    private static void validateAmount(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Amount must be more than $0.00");
        }
        if (BigDecimal.valueOf(amount).stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount must be in whole cents");
        }
    }

    private static void validatePercents(List<Integer> percents) {
        if (percents == null || percents.size() < 2) {
            throw new IllegalArgumentException("Choose at least two accounts");
        }
        int sum = 0;
        for (int percent : percents) {
            if (percent < 1 || percent > 100) {
                throw new IllegalArgumentException("Each percentage must be from 1 to 100");
            }
            sum += percent;
        }
        if (sum != 100) {
            throw new IllegalArgumentException("Percentages must add up to 100");
        }
    }
}
