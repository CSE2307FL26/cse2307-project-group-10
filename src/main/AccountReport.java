package main;

import java.util.ArrayList;
import java.util.List;

// Read-only reports about all of the bank's accounts
public class AccountReport {

    private final Bank bank;

    public AccountReport(Bank bank) {
        this.bank = bank;
    }

    // Adds up the balances of every account
    public double getTotalBalance() {
        double total = 0;
        for (int i = 0; i < bank.getAccountCount(); i++) {
            total += bank.getAccount(i).getBalance();
        }
        return total;
    }

    // Open accounts (including frozen ones) with a balance below the minimum
    public List<BankAccount> getOpenAccountsBelow(double minimum) {
        List<BankAccount> lowAccounts = new ArrayList<>();
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            if (!account.isClosed() && account.getBalance() < minimum) {
                lowAccounts.add(account);
            }
        }
        return lowAccounts;
    }

    public ArrayList<String> getAccountSummaries() {
        ArrayList<String> summaries = new ArrayList<>();
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            String status = "";
            if (account.isClosed()) {
                status = " (closed)";
            }
            String summary = "Account " + (i + 1) + status
                    + "\nName: " + account.getAccountName()
                    + "\nBalance: $" + String.format("%.2f", account.getBalance());
            summaries.add(summary);
        }
        return summaries;
    }
}