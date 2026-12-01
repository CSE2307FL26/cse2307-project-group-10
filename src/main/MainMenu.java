package main;

import java.util.List;
import java.util.Scanner;
import java.math.BigDecimal;

public class MainMenu {

    private static final int EXIT_SELECTION = 12;
    private static final int MAX_SELECTION = 12;

    private BankAccount userAccount;
    private Bank bank;
    private Scanner keyboardInput;
    private AccountMenu accountMenu;

    public MainMenu() {
        this.bank = new Bank();
        this.userAccount = bank.createAccount();
        this.keyboardInput = new Scanner(System.in);
        this.accountMenu = new AccountMenu(keyboardInput);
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
        System.out.println("10. List all bank accounts");
        System.out.println("11. Project future balance");
        System.out.println("12. Back to role selection");
    }

    public int getUserSelection(int max) {
        while (true) {
            System.out.print("Please make a selection: ");
            try {
                return Bank.parseSelection(keyboardInput.nextLine(), max);
            } catch (IllegalArgumentException e) {
                System.out.println("Please enter a number from 1 to " + max + ".");
            }
        }
    }

    public double getUserAmount() {
        while (true) {
            try {
                return Bank.parseAmount(keyboardInput.nextLine());
            } catch (IllegalArgumentException e) {
                System.out.print("Please enter a valid number: ");
            }
        }
    }

    private int selectRole() {
        System.out.println("Choose your role:");
        System.out.println("1. Customer");
        System.out.println("2. Admin");
        System.out.println("3. Exit");
        return getUserSelection(3);
    }

    public void processInput(int selection) {
        switch (selection) {
            case 1:
                performDeposit();
                break;
            case 2:
                displayTransactionHistory();
                break;
            case 3:
                createAdditionalAccount();
                break;
            case 4:
                switchAccount();
                break;
            case 5:
                performWithdrawal();
                break;
            case 6:
                performCheckBalance();
                break;
            case 7:
                performTransfer();
                break;
            case 8:
                performClose();
                break;
            case 9:
                accountMenu.performRename(bank);
                break;
            case 10:
                accountMenu.performListAccounts(bank);
                break;
            case 11:
                performProjectBalance();
                break;
            case 12:
                return;
        }
    }

    private void printAccounts() {
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            String status = account.isClosed() ? " (closed)" :  account.isFrozen() ? " (frozen)" : "";
            System.out.println((i + 1) + ". " + account.getAccountName() + status);
        }
    }

    public void performDeposit() {
        System.out.print("How much would you like to deposit: ");
        double depositAmount = getUserAmount();

        try {
            userAccount.deposit(depositAmount);
            System.out.println("Deposit complete");
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid deposit");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performTransfer() {
        if (bank.getAccountCount() < 2) {
            System.out.println("You need at least two accounts");
            return;
        }

        System.out.println("Choose account to transfer FROM:");
        printAccounts();
        int from = getUserSelection(bank.getAccountCount());

        System.out.println("Choose account to transfer TO:");
        printAccounts();
        int to = getUserSelection(bank.getAccountCount());
        System.out.println("How much would you like to transfer?");
        double amount = getUserAmount();

        try {
            BankAccount source = bank.getAccount(from - 1);
            BankAccount destination = bank.getAccount(to - 1);

            source.transferTo(destination, amount);
            System.out.printf("Transferred $%.2f from %s to %s%n", amount, source.getAccountName(),
                    destination.getAccountName());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was transferred.");
        }
    }

    public void performCheckBalance() {
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            System.out.printf("%d. %s: $%.2f%n",
                    i + 1, account.getAccountName(), account.getBalance());
        }
        System.out.printf("Total balance: $%.2f%n", bank.getTotalBalance());
    }

    public void displayAdminActivityLog() {
        List<String> entries = bank.getAdminActivityLog();

        if (entries.isEmpty()) {
            System.out.println("No admin actions yet.");
            return;
        }

        for (String entry : entries) {
            System.out.println(entry);
        }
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
        System.out.println("Choose an account:");
        printAccounts();

        int selection = getUserSelection(bank.getAccountCount());
        userAccount = bank.getAccount(selection - 1);

        System.out.println("Selected " + userAccount.getAccountName());
    }

    public void performWithdrawal() {
        if (userAccount.isClosed()) {
            System.out.println("Account is closed");
            return;
        }
        if (userAccount.getBalance() <= 0) {
            System.out.println(
                    "You don't have the available funds to make a withdrawal.");
            return;
        }

        System.out.print("How much would you like to withdraw: ");
        double withdrawAmount = getUserAmount();

        if (withdrawAmount <= 0 || withdrawAmount > userAccount.getBalance()) {
            System.out.println(
                    "You don't have the available funds to make a withdrawal.");
        } else {
            try {
                userAccount.withdraw(withdrawAmount);
            } catch (IllegalStateException e) {
                System.out.println(e.getMessage() + ". No money was withdrawn.");
            }
        }
    }

    public void performFreeze() {
        try {
            bank.freezeAccount(userAccount);
            System.out.println(userAccount.getAccountName() + " is now frozen.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Account was not frozen.");
        }
    }

    public void performUnfreeze() {
        try {
            bank.unfreezeAccount(userAccount);
            System.out.println(userAccount.getAccountName() + " is now unfrozen.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Nothing was changed.");
        }
    }

    public void performCollectFee() {
        System.out.print("Enter the fee amount to collect: ");
        double feeAmount = getUserAmount();

        try {
            bank.collectFee(userAccount, feeAmount);
            System.out.printf("Fee collected. New balance: $%.2f%n", userAccount.getBalance());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid fee amount. No fee was collected.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No fee was collected.");

        }
    }

    private void performBatchInterest() {
        System.out.println("Enter the interest rate as a percent: ");
        double rate = BigDecimal.valueOf(getUserAmount())
                .movePointLeft(2)
                .doubleValue();

        try {
            double total = bank.previewTotalInterest(rate);
            if (total == 0) {
                System.out.println("No interest to pay.");
                return;
            }
            System.out.println("Interest by account:");
            for (int i = 0; i < bank.getAccountCount(); i++) {
                BankAccount account = bank.getAccount(i);
                double balance = account.getBalance();
                if (!account.isClosed() && balance > 0) {
                    System.out.printf("%s: $%.2f%n", account.getAccountName(), account.calculateInterest(rate));
                }
            }
            System.out.printf("Total interest to pay: $%.2f%n", total);
            System.out.println("1. Confirm payment");
            System.out.println("2. Cancel");

            if (getUserSelection(2) == 2) {
                System.out.println("Payment cancelled");
                return;
            }

            bank.applyBatchInterest(rate);
            System.out.println("Interest paid.");
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No interest was paid.");
        }
    }

    public void performApplyInterest() {
        System.out.print("Enter the interest rate as a percent (e.g. 5 for 5%): ");
        double ratePercent = getUserAmount();

        try {
            bank.applyInterest(userAccount, BigDecimal.valueOf(ratePercent).movePointLeft(2).doubleValue());
            System.out.printf(
                    "Interest added. New balance: $%.2f%n",
                    userAccount.getBalance());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No interest was added.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No interest was added.");
        }
    }

    public void performClose() {
        try {
            userAccount.close();
            System.out.println(userAccount.getAccountName() + " closed");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public int getUserMonths() {
        while (true) {
            try {
                return Bank.parseMonths(keyboardInput.nextLine());
            } catch (IllegalArgumentException e) {
                System.out.print("Please enter a valid number of months from 1 to "
                        + Bank.MAX_PROJECTION_MONTHS + ": ");
            }
        }
    }

    public void performProjectBalance() {
        System.out.print("Enter the monthly interest rate as a percent (e.g. 1 for 1%): ");
        double ratePercent = getUserAmount();
        if (ratePercent < 0) {
            System.out.println("Invalid interest rate. No projection was made.");
            return;
        }
        System.out.print("Enter the number of months to project: ");
        int months = getUserMonths();

        try {
            double projected = userAccount.projectBalance(ratePercent / 100, months);
            double interest = userAccount.projectInterest(ratePercent / 100, months);
            System.out.println("Projection for " + userAccount.getAccountName() + ":");
            System.out.printf("  Current balance:   $%.2f%n", userAccount.getBalance());
            System.out.printf("  After %d month(s): $%.2f%n", months, projected);
            System.out.printf("  Interest earned:   $%.2f%n", interest);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No projection was made.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No projection was made.");
        }
    }

    public void run() {
        AdminMenu adminMenu = new AdminMenu();

        while (true) {
            int role = selectRole();

            while(role == 2){
                String frozenLabel = userAccount.isFrozen() ? " (frozen)" : "";
                adminMenu.displayOptions(userAccount.getAccountName() + frozenLabel);
                int choice = getUserSelection(8);

                if(choice == 1){
                    performCollectFee();
                }
                else if(choice == 2){
                    performApplyInterest();
                }
                else if(choice == 3){
                    displayAdminActivityLog();
                }
                else if(choice == 4){
                    performFreeze();
                }
                else if(choice == 5){
                    performUnfreeze();
                }
                else if(choice == 6){
                    switchAccount();
                }
                else if (choice == 7) {
                    performBatchInterest();
                } 
                else if (choice == 8) {
                    role = selectRole();
                }else {
                    System.out.println("Invalid selection");
                }
            }

            if (role == 3) {
                    return;
            }

            int selection = -1;

            while (selection != EXIT_SELECTION) {
                displayOptions();
                selection = getUserSelection(MAX_SELECTION);
                processInput(selection);
            }
        }
    }

    public static void main(String[] args) {
        MainMenu bankApp = new MainMenu();
        bankApp.run();
    }
}
