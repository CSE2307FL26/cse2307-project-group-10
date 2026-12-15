package main;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class BankAccount {

    private static int nextAccountId = 101;
    private final int accountId;
    private double balance;
    private boolean closed;
    private boolean frozen;
    private String accountName;
    private WithdrawalLimit withdrawalLimit = WithdrawalLimit.none();
    private final List<String> transactionHistory = new ArrayList<>();

    public BankAccount() {
        this.accountId = nextAccountId++;
        this.balance = 0;
        this.closed = false;
        this.frozen = false;
        this.accountName = "Unnamed Account";
    }

    public int getAccountId() {
        return accountId;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid account name");
        }
        accountName = name.trim();
    }

    public void deposit(double amount, String... labels) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (frozen) {
            throw new IllegalStateException("Account is frozen");
        }
        if (!Double.isFinite(amount) || amount <= 0
                || BigDecimal.valueOf(amount).stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Enter a positive amount in whole cents.");
        }
        BigDecimal total = BigDecimal.valueOf(balance).add(BigDecimal.valueOf(amount));
        balance = BatchFeeCollector.exactDouble(total);
        String label = labels.length == 0 ? "Deposit" : labels[0];
        transactionHistory.add(label + ": +" + amount + ", Balance: " + balance);
    }

    public void withdraw(double amount, String... labels) {
        if (frozen)
            throw new IllegalStateException("Account is frozen");
        if (closed)
            throw new IllegalStateException("Account is closed");
        if (!Double.isFinite(amount) || amount <= 0
                || BigDecimal.valueOf(amount).stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Enter a positive amount in whole cents.");
        }
        if (!withdrawalLimit.allows(amount)) {
            throw new IllegalStateException("Amount is over the withdrawal limit of " + withdrawalLimit.describe());
        }
        if (amount > balance)
            throw new IllegalArgumentException("Insufficient funds.");
        BigDecimal total = BigDecimal.valueOf(balance).subtract(BigDecimal.valueOf(amount));
        balance = BatchFeeCollector.exactDouble(total);
        String label = labels.length == 0 ? "Withdrawal" : labels[0];
        transactionHistory.add(label + ": -" + amount + ", Balance: " + balance);
    }

    public void transferTo(BankAccount other, double amount) {
        new TransferValidator(this, other, amount).validate();

        BigDecimal transfer = BigDecimal.valueOf(amount);
        if (transfer.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Transfer amount must be in whole cents.");
        }

        double newSourceBalance = BatchFeeCollector.exactDouble(
                BigDecimal.valueOf(balance).subtract(transfer));
        double newTargetBalance = BatchFeeCollector.exactDouble(
                BigDecimal.valueOf(other.balance).add(transfer));

        balance = newSourceBalance;
        other.balance = newTargetBalance;
        transactionHistory.add("Transfer out: -" + amount + " to " + other.getAccountName() + ", Balance: " + balance);
        other.transactionHistory
                .add("Transfer in: +" + amount + " from " + accountName + ", Balance: " + other.balance);
    }

    public void close() {
        if (closed) {
            throw new IllegalStateException("Account already closed");
        }
        if (frozen) {
            throw new IllegalStateException("Account is frozen");
        }
        if (balance > 0) {
            throw new IllegalStateException("Account still has money");
        }
        if (balance < 0) {
            throw new IllegalStateException(
                    "Account has a negative balance. Please deposit to bring it to $0.00 first");
        }
        closed = true;
    }

    public void reopen() {
        if (!closed) {
            throw new IllegalStateException("Account is not closed");
        }
        closed = false;
    }

    public boolean isClosed() {
        return closed;
    }

    public void freeze() {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (frozen) {
            throw new IllegalStateException("Account is already frozen");
        }
        frozen = true;
    }

    public void unfreeze() {
        if (!frozen) {
            throw new IllegalStateException("Account is not frozen");
        }
        frozen = false;
    }

    public WithdrawalLimit getWithdrawalLimit() {
        return withdrawalLimit;
    }

    public void setWithdrawalLimit(WithdrawalLimit limit) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (limit == null) {
            throw new IllegalArgumentException("Withdrawal limit is required");
        }
        withdrawalLimit = limit;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public double getBalance() {
        return this.balance;
    }

    public List<String> getTransactionHistory() {
        return new ArrayList<>(transactionHistory);
    }

    public void collectFee(double amount) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Fee must be more than $0.00");
        }
        BigDecimal fee = BigDecimal.valueOf(amount);
        if (fee.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Fee must be in whole cents");
        }
        BigDecimal after = BigDecimal.valueOf(balance).subtract(fee);
        balance = BatchFeeCollector.exactDouble(after);

        transactionHistory.add("Fee collected: -" + amount + ", Balance: " + balance);
    }

    public double calculateInterest(double rate) {
        BigDecimal interest = BigDecimal.valueOf(balance).multiply(BigDecimal.valueOf(rate));
        return interest.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public void applyInterest(double rate) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (rate <= 0) {
            throw new IllegalArgumentException();
        }
        if (balance < 0) {
            throw new IllegalStateException("Account balance is negative");
        }
        double interestPaid = calculateInterest(rate);
        this.balance = BigDecimal.valueOf(balance)
                .add(BigDecimal.valueOf(interestPaid))
                .doubleValue();

        if (interestPaid > 0) {
            transactionHistory.add("Interest added: +" + interestPaid + ", Balance: " + balance);
        }
    }
}
