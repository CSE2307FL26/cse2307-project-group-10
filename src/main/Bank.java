package main;

import java.util.ArrayList;
import java.util.List;

public class Bank {
    private final List<BankAccount> accounts = new ArrayList<>();
    private final List<String> adminActivity = new ArrayList<>();

    public void collectFee(BankAccount account, double fee) {
        account.collectFee(fee);
        adminActivity.add(String.format(
                "Charged a $%.2f fee to %s.", fee, account.getAccountName()));
    }

    public void applyInterest(BankAccount account, double rate) {
        double balanceBefore = account.getBalance();
        account.applyInterest(rate);
        double interestPaid = account.getBalance() - balanceBefore;

        adminActivity.add(String.format(
                "Paid $%.2f in interest to %s.", interestPaid, account.getAccountName()));
    }

    public void freezeAccount(BankAccount account) {
        account.freeze();
        adminActivity.add("Froze " + account.getAccountName() + ".");
    }
    
    public void unfreezeAccount(BankAccount account) {
        account.unfreeze();
        adminActivity.add("Unfroze " + account.getAccountName() + ".");
    }

    public List<String> getAdminActivityLog(){
        return new ArrayList<>(adminActivity);
    }

    public BankAccount createAccount() {
        BankAccount newAccount = new BankAccount();
        newAccount.setAccountName("Account " + (accounts.size() + 1));
        accounts.add(newAccount);
        return newAccount;
    }

    public BankAccount getAccount(int index) {
        return accounts.get(index);
    }

    public int getAccountCount() {
        return accounts.size();
    }

    public double previewTotalInterest(double rate){
        if(!Double.isFinite(rate) || rate <= 0){
            throw new IllegalArgumentException("Invalid interest rate");
        }
        double totalInterest = 0;

        for(BankAccount account : accounts){
            double balance = account.getBalance();
            if(!account.isClosed() && balance > 0){
                totalInterest += account.calculateInterest(rate);
            }
        }
        return totalInterest;
    }

    public void applyBatchInterest(double rate){
        if(!Double.isFinite(rate) || rate <= 0){
            throw new IllegalArgumentException("Invalid interest rate");
        }

        for(BankAccount account : accounts){
            if(!account.isClosed() && account.getBalance() > 0){
                applyInterest(account,rate);
            }
        }
    }

    //Converts typed text into a number, else throws
    public static double parseAmount(String text) {
        try {
            double amount = Double.parseDouble(text.trim());
            if (!Double.isFinite(amount)) {
                throw new IllegalArgumentException();
            }
            return amount;
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException();
        }
    }

    //Converts typed text into a menu choice from 1 to max, else throws
    public static int parseSelection(String text, int max) {
        try {
            int selection = Integer.parseInt(text.trim());
            if (selection < 1 || selection > max) {
                throw new IllegalArgumentException();
            }
            return selection;
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException();
        }
    }
    
    //Adds up the balances of every account
    public double getTotalBalance() {
        double total = 0;
        for (BankAccount account : accounts) {
            total += account.getBalance();
        }
        return total;
    }

    //Longest projection a user can ask for 
    public static final int MAX_PROJECTION_MONTHS = 600;

    //Converts typed text into a month count from 1 to MAX_PROJECTION_MONTHS, else throws
    public static int parseMonths(String text) {
        return parseSelection(text, MAX_PROJECTION_MONTHS);
    }

    public ArrayList<String> getAccountSummaries() {
    ArrayList<String> summaries = new ArrayList<>();

    for (int i = 0; i < getAccountCount(); i++) {
        BankAccount account = getAccount(i);
        String status = account.isClosed() ? " (closed)" : "";

        String summary = "Account " + (i + 1) + status
                + "\nName: " + account.getAccountName()
                + "\nBalance: $" + String.format("%.2f",
                    account.getBalance());

        summaries.add(summary);
    }

    return summaries;
}
}
