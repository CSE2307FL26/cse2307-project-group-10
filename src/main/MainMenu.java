package main;

import java.util.List;
import java.util.Scanner;

public class MainMenu {

    private static final int EXIT_SELECTION = 12;
    private static final int MAX_SELECTION = 12;

    private BankAccount userAccount;
    private Bank bank;
    private InputReader input;
    private AccountMenu accountMenu;
    private AdminMenu adminMenu;

    public MainMenu() {
        this.bank = new Bank();
        this.userAccount = bank.createAccount();
        this.input = new InputReader(new Scanner(System.in));
        this.accountMenu = new AccountMenu(input);
        this.adminMenu = new AdminMenu(bank, input, accountMenu);
    }

    public void displayOptions() {
        System.out.println("Welcome to the 237 Bank App!");
        System.out.println("Current account: " + userAccount.getAccountName());
        System.out.println("1. Make a deposit");
        System.out.println("2. View transaction history");
        System.out.println("3. Create a new account");
        System.out.println("4. Switch account");
        System.out.println("5. Make a withdrawal");
        System.out.println("6. Check account balance");
        System.out.println("7. Transfer money");
        System.out.println("8. Close account");
        System.out.println("9. Rename account");
        System.out.println("10. Project future balance");
        System.out.println("11. Savings goal");
        System.out.println("12. Back to role selection");
    }

    private int selectRole() {
        System.out.println("Choose your role:");
        System.out.println("1. Customer");
        System.out.println("2. Admin");
        System.out.println("3. Exit");
        return input.readSelection(3);
    }

    public void processInput(int selection) {
        switch (selection) {
            case 1: performDeposit(); break;
            case 2: displayTransactionHistory(); break;
            case 3: createAdditionalAccount(); break;
            case 4: switchAccount(); break;
            case 5: performWithdrawal(); break;
            case 6: performCheckBalance(); break;
            case 7: performTransfer(); break;
            case 8: performClose(); break;
            case 9: accountMenu.performRename(bank); break;
            case 10: performProjectBalance(); break;
            case 11: accountMenu.performSavingsGoal(userAccount); break;
            default: break;
        }
    }

    public void performDeposit() {
        System.out.print("How much would you like to deposit: ");
        double depositAmount = input.readAmount();
        try {
            userAccount.deposit(depositAmount);
            System.out.println("Deposit complete");
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid deposit");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performWithdrawal() {
        System.out.print("How much would you like to withdraw: ");
        double withdrawAmount = input.readAmount();
        try {
            userAccount.withdraw(withdrawAmount);
            System.out.println("Withdrawal complete");
        } catch (IllegalArgumentException e) {
            System.out.println("You don't have the available funds to make a withdrawal.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was withdrawn.");
        }
    }

    public void performTransfer() {
        if (bank.getAccountCount() < 2) {
            System.out.println("You need at least two accounts");
            return;
        }
        BankAccount source = accountMenu.chooseAccount(bank, "Choose account to transfer FROM:");
        BankAccount destination = accountMenu.chooseAccount(bank, "Choose account to transfer TO:");
        System.out.println("How much would you like to transfer?");
        double amount = input.readAmount();
        try {
            source.transferTo(destination, amount);
            System.out.printf("Transferred $%.2f from %s to %s%n",
                    amount, source.getAccountName(), destination.getAccountName());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was transferred.");
        }
    }

    public void performCheckBalance() {
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            System.out.printf("%d. %s: $%.2f%n", i + 1, account.getAccountName(), account.getBalance());
        }
        System.out.printf("Total balance: $%.2f%n", bank.getTotalBalance());
    }

    public void displayTransactionHistory() {
        System.out.println("Transaction history for " + userAccount.getAccountName() + ":");
        List<String> history = userAccount.getTransactionHistory();
        if (history.isEmpty()) {
            System.out.println("No transactions have been made.");
            return;
        }
        for (String transaction : history) {
            System.out.println(transaction);
        }
    }

    public void createAdditionalAccount() {
        userAccount = bank.createAccount();
        System.out.println(userAccount.getAccountName() + " created and selected.");
    }

    public void switchAccount() {
        accountMenu.performListAccounts(bank);
        int selection = input.readSelection(bank.getAccountCount());
        userAccount = bank.getAccount(selection - 1);
        System.out.println("Selected " + userAccount.getAccountName());
    }

    public void performClose() {
        try {
            userAccount.close();
            System.out.println(userAccount.getAccountName() + " closed");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performProjectBalance() {
        System.out.print("Enter the monthly interest rate as a percent (e.g. 1 for 1%): ");
        double ratePercent = input.readAmount();
        if (ratePercent < 0) {
            System.out.println("Invalid interest rate. No projection was made.");
            return;
        }
        System.out.print("Enter the number of months to project: ");
        int months = input.readMonths();
        try {
            printProjection(ratePercent / 100, months);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No projection was made.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No projection was made.");
        }
    }

    private void printProjection(double monthlyRate, int months) {
        double projected = userAccount.projectBalance(monthlyRate, months);
        double interest = userAccount.projectInterest(monthlyRate, months);
        System.out.println("Projection for " + userAccount.getAccountName() + ":");
        System.out.printf("  Current balance:   $%.2f%n", userAccount.getBalance());
        System.out.printf("  After %d month(s): $%.2f%n", months, projected);
        System.out.printf("  Interest earned:   $%.2f%n", interest);
    }

    private void runCustomerMenu() {
        int selection = -1;
        while (selection != EXIT_SELECTION) {
            displayOptions();
            selection = input.readSelection(MAX_SELECTION);
            processInput(selection);
        }
    }

    public void run() {
        while (true) {
            int role = selectRole();
            if (role == 1) {
                runCustomerMenu();
            } else if (role == 2) {
                userAccount = adminMenu.run(userAccount);
            } else {
                return;
            }
        }
    }

    public static void main(String[] args) {
        MainMenu bankApp = new MainMenu();
        bankApp.run();
    }
}
