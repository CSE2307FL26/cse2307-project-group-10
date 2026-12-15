package main;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// Charges one fee to every open customer account at once (frozen accounts included,
// closed accounts and accounts not linked to a customer skipped).
public class BatchFeeCollector {

    private static final BigDecimal LARGEST_AMOUNT = BigDecimal.valueOf(Double.MAX_VALUE);

    private final List<BankAccount> accounts;
    private final Set<BankAccount> linkedAccounts;
    private final List<String> adminLog;

    public BatchFeeCollector(List<BankAccount> accounts, Set<BankAccount> linkedAccounts, List<String> adminLog) {
        this.accounts = accounts;
        this.linkedAccounts = linkedAccounts;
        this.adminLog = adminLog;
    }

    public List<BankAccount> getOpenAccounts() {
        List<BankAccount> open = new ArrayList<>();
        for (BankAccount account : accounts) {
            if (!account.isClosed() && linkedAccounts.contains(account)) {
                open.add(account);
            }
        }
        return open;
    }

    // The total this fee would collect. Read-only: does not change any balance or the log.
    public double previewTotal(double fee) {
        return exactDouble(previewTotalExact(fee));
    }

    // Charges every open account and logs each charge with its Account ID.
    // Returns how many accounts were charged.
    public int collect(double fee) {
        previewTotalExact(fee);
        List<BankAccount> open = getOpenAccounts();
        for (BankAccount account : open) {
            account.collectFee(fee);
            adminLog.add(String.format("Charged a $%.2f fee to %s (Account ID: %d).",
                    fee, account.getAccountName(), account.getAccountId()));
        }
        return open.size();
    }

    // Checks everything before any account is charged, and returns the total.
    BigDecimal previewTotalExact(double fee) {
        if (!Double.isFinite(fee) || fee <= 0) {
            throw new IllegalArgumentException("Fee must be more than $0.00");
        }
        BigDecimal amount = BigDecimal.valueOf(fee);
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Fee must be in whole cents");
        }
        List<BankAccount> open = getOpenAccounts();
        BigDecimal total = amount.multiply(BigDecimal.valueOf(open.size()));
        if (total.compareTo(LARGEST_AMOUNT) > 0) {
            throw new IllegalArgumentException("Total fees are too large");
        }
                for (BankAccount account : open) {
            checkBalanceAfterFee(account, amount);
        }
        return total;
    }

    private void checkBalanceAfterFee(BankAccount account, BigDecimal amount) {
        BigDecimal after = BigDecimal.valueOf(account.getBalance()).subtract(amount);
        if (after.abs().compareTo(LARGEST_AMOUNT) > 0) {
            throw new IllegalArgumentException(String.format(
                    "Fee is too large for %s (Account ID: %d)",
                    account.getAccountName(), account.getAccountId()));
        }
        exactDouble(after);
    }

    static double exactDouble(BigDecimal amount) {
        double value = amount.doubleValue();
        if (!Double.isFinite(value) || BigDecimal.valueOf(value).compareTo(amount) != 0) {
            throw new IllegalArgumentException(
                    "Amount cannot be stored exactly to the cent");
        }
        return value;
    }
}
