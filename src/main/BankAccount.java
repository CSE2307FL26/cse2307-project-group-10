package main;
import java.util.ArrayList;
import java.util.List;

public class BankAccount {

    private double balance;
    private boolean closed;
    private String accountName;
    private final List<String> transactionHistory = new ArrayList<>();

    public BankAccount() {
        this.balance = 0;
        this.closed = false;
        this.accountName = "Unnamed Account";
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

    public void deposit(double amount) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (amount > 0) {
            this.balance += amount;
            transactionHistory.add("Deposit: +" + amount + ", Balance: " + balance);
        } else {
            throw new IllegalArgumentException();
        }
    }

     //withdraw based on amount taken in parameter, additional check to ensure balance is valid
    public void withdraw(double amount) {
        if (amount > 0 && amount <= this.balance) {
            this.balance -= amount;
        } else {
            throw new IllegalArgumentException();
        }
    }

    public void transferTo(BankAccount other, double amount) {
        if (other == null || other == this || amount <= 0
                || !Double.isFinite(amount) || amount > balance) {
            throw new IllegalArgumentException("Invalid transfer");
        }

        balance = balance - amount;
        other.balance = other.balance + amount;
    }

    public void close() {
        if (closed) {
            throw new IllegalStateException("Account already closed");
        }
        if (balance != 0) {
            throw new IllegalStateException("Account still has money");
        }
        closed = true;
    }

    public boolean isClosed() {
        return closed;
    }

    public double getBalance() {
        return this.balance;
    }

    public List<String> getTransactionHistory() {
        return new ArrayList<>(transactionHistory);
    }

    public void collectFee(double amount) {
        if(closed){
            throw new IllegalStateException("Account is closed");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException();
        }
        this.balance -= amount;
    }

    public void applyInterest(double rate) {
        if(closed){
            throw new IllegalStateException("Account is closed");
        }
        if (rate <= 0) {
            throw new IllegalArgumentException();
        }
        if (balance < 0) {
            throw new IllegalStateException("Account balance is negative");
        }

        this.balance += this.balance * rate;
    }

    //Shows what the balance would be after compounding monthlyRate for the given months.
    //Read-only: does not change the balance or transaction history.
    public double projectBalance(double monthlyRate, int months) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        if (monthlyRate < 0 || !Double.isFinite(monthlyRate) || months < 0) {
            throw new IllegalArgumentException("Invalid projection");
        }
        if (balance < 0) {
            throw new IllegalStateException("Account balance is negative");
        }
        return balance * Math.pow(1 + monthlyRate, months);
    }
}
