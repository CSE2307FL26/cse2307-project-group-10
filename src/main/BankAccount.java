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
        if (amount > 0) {
            this.balance = BigDecimal.valueOf(this.balance)
                    .add(BigDecimal.valueOf(amount))
                    .doubleValue();
            String label = "Deposit";
            if (labels.length > 0) {
                label = labels[0];
            }
            transactionHistory.add(label + ": +" + amount + ", Balance: " + balance);
        } else {
            throw new IllegalArgumentException();
        }
    }

    // withdraw based on amount taken in parameter, additional check to ensure
    // balance is valid
    public void withdraw(double amount, String... labels) {
        if (frozen) {
            throw new IllegalStateException("Account is frozen");
        }
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (!withdrawalLimit.allows(amount)) {
            throw new IllegalStateException("Amount is over the withdrawal limit of " + withdrawalLimit.describe());
        }        
        if (!(amount > 0 && amount <= this.balance)) {
            throw new IllegalArgumentException();
        }
        this.balance = BigDecimal.valueOf(this.balance).subtract(BigDecimal.valueOf(amount)).doubleValue();
        String label = "Withdrawal";
        if (labels.length > 0) {
            label = labels[0];
        }
        transactionHistory.add(label + ": -" + amount + ", Balance: " + balance);
        }

    public void transferTo(BankAccount other, double amount) {
        new TransferValidator(this, other, amount).validate();

        balance = BigDecimal.valueOf(balance).subtract(BigDecimal.valueOf(amount)).doubleValue();
        other.balance = BigDecimal.valueOf(other.balance).add(BigDecimal.valueOf(amount)).doubleValue();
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
    throw new IllegalStateException("Account has a negative balance. Please deposit to bring it to $0.00 first");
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
        if (amount <= 0) {
            throw new IllegalArgumentException();
        }
        this.balance = BigDecimal.valueOf(balance).subtract(BigDecimal.valueOf(amount)).doubleValue();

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
