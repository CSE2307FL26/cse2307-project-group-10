package main;

import java.util.ArrayList;

public class AccountMenu {

    private InputReader input;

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
}
