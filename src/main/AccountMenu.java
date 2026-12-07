package main;

import java.util.ArrayList;
import java.util.List;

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
            System.out.printf("%d. %s (Account ID: %d)%s%n",
                    i + 1, account.getAccountName(), account.getAccountId(), status);
        }
    }

    public BankAccount chooseAccount(Bank bank, String prompt) {
        System.out.println(prompt);
        printAccounts(bank);
        int selection = input.readSelection(bank.getAccountCount());
        return bank.getAccount(selection - 1);
    }

    public BankAccount selectCustomerAccount(Bank bank, int customerId) {
        List<BankAccount> accounts = bank.getAccountsForCustomer(customerId);
        if (accounts.isEmpty()) {
            return offerFirstAccount(bank, customerId);
        }
        return chooseOwnedAccount(accounts, "Choose one of your accounts:");
    }

    BankAccount chooseOwnedAccount(List<BankAccount> accounts, String prompt) {
        if (accounts.size() == 1) {
            return accounts.get(0);
        }

        System.out.println(prompt);
        for (int i = 0; i < accounts.size(); i++) {
            BankAccount account = accounts.get(i);
            System.out.printf("%d. %s (Account ID: %d)%n",
                    i + 1, account.getAccountName(), account.getAccountId());
        }
        int choice = input.readSelection(accounts.size());
        return accounts.get(choice - 1);
    }

    BankAccount chooseTransferDestination(Bank bank, int customerId, BankAccount source) {
        System.out.println("1. Transfer between my accounts");
        System.out.println("2. Send to another customer");
        if (input.readSelection(2) == 2) {
            System.out.print("Enter the recipient's Account ID: ");
            try {
                int id = Integer.parseInt(input.readText().trim());
                return bank.transferRecipients.find(customerId, id);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Please enter a numeric Account ID.");
            }
        }
        List<BankAccount> destinations = bank.getAccountsForCustomer(customerId);
        destinations.remove(source);
        if (destinations.isEmpty()) {
            throw new IllegalArgumentException("You need a second account to transfer between your accounts.");
        }
        return chooseOwnedAccount(destinations, "Choose account to transfer TO:");
    }

    private BankAccount offerFirstAccount(Bank bank, int customerId) {
        System.out.println("You have no linked accounts.");
        System.out.println("1. Create your first account");
        System.out.println("2. Back to role selection");
        if (input.readSelection(2) == 2) {
            return null;
        }

        BankAccount account = bank.createAccountForCustomer(customerId);
        System.out.println(account.getAccountName() + " created and linked to you.");
        return account;
    }

    public void performRename(List<BankAccount> ownedAccounts) {
        BankAccount account = chooseOwnedAccount(ownedAccounts, "Choose an account to rename:");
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
