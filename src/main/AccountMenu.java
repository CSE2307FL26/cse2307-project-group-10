package main;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AccountMenu {

    private InputReader input;
    private final Map<BankAccount, SavingsGoal> savingsGoals = new HashMap<>();

    public AccountMenu(InputReader input) {
        this.input = input;
    }

    public void printAccounts(Bank bank) {
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            String status = "";
            if (account.isClosed()) {
                status = " (closed)";
            } else if (account.isFrozen()) {
                status = " (frozen)";
            }
            System.out.println((i + 1) + ". " + account.getAccountName() + status);
        }
    }
    public BankAccount chooseAccount(Bank bank, String prompt) {
        System.out.println(prompt);
        printAccounts(bank);
        int selection = input.readSelection(bank.getAccountCount());
        return bank.getAccount(selection - 1);
    }

    public void performRename(Bank bank) {
        BankAccount account = chooseAccount(bank, "Choose an account to rename:");
        System.out.print("Enter a new account name: ");
        try {
            account.setAccountName(input.readText());
            System.out.println("Account renamed to: " + account.getAccountName());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performListAccounts(Bank bank) {
        ArrayList<String> summaries = bank.getAccountSummaries();
        if (summaries.isEmpty()) {
            System.out.println("No bank accounts available.");
            return;
        }
        System.out.println("----- All Bank Accounts -----");
        for (String summary : summaries) {
            System.out.println(summary);
            System.out.println();
        }
        System.out.println("Total Accounts: " + summaries.size());
    }
    public void performSavingsGoal(BankAccount account) {
        if (account.isClosed()) {
            System.out.println("Account is closed. Savings goals are only for open accounts.");
            return;
        }
        SavingsGoal goal = savingsGoals.get(account);
        if (goal != null) {
            printGoalProgress(account, goal);
        } else {
            System.out.println("No savings goal set for " + account.getAccountName() + ".");
        }
        System.out.println("1. Set a new savings goal");
        System.out.println("2. Back");
        if (input.readSelection(2) == 1) {
            setSavingsGoal(account);
        }
    }

    private void setSavingsGoal(BankAccount account) {
        System.out.print("Enter your savings goal amount: ");
        try {
            SavingsGoal goal = new SavingsGoal(input.readAmount());
            savingsGoals.put(account, goal);
            printGoalProgress(account, goal);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage() + ". No goal was set.");
        }
    }

    private void printGoalProgress(BankAccount account, SavingsGoal goal) {
        System.out.printf("Savings goal for %s: $%.2f%n", account.getAccountName(), goal.getTarget());
        System.out.printf("Current balance: $%.2f%n", account.getBalance());
        if (goal.isReached(account)) {
            System.out.println("Goal reached!");
        } else {
            System.out.printf("Still needed: $%.2f%n", goal.getAmountRemaining(account));
        }
    }
}
