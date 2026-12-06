package main;

import java.math.BigDecimal;
import java.util.List;

public class AdminMenu {

    private static final int BACK_SELECTION = 8;

    private Bank bank;
    private InputReader input;
    private AccountMenu accountMenu;
    private BankAccount selectedAccount;

    public AdminMenu(Bank bank, InputReader input, AccountMenu accountMenu) {
        this.bank = bank;
        this.input = input;
        this.accountMenu = accountMenu;
        this.selectedAccount = bank.getAccount(0);
    }

    public BankAccount run(BankAccount currentAccount) {
        this.selectedAccount = currentAccount;

        int choice = -1;
        while (choice != BACK_SELECTION) {
            displayOptions();
            choice = input.readSelection(BACK_SELECTION);
            processChoice(choice);
        }
        return selectedAccount;
    }

    private void displayOptions() {
        String frozenLabel = selectedAccount.isFrozen() ? " (frozen)" : "";
        System.out.println("Admin Menu");
        System.out.println("Account: " + selectedAccount.getAccountName() + frozenLabel);
        System.out.println("1. Collect a fee");
        System.out.println("2. Apply interest");
        System.out.println("3. View activity log");
        System.out.println("4. Freeze account");
        System.out.println("5. Unfreeze account");
        System.out.println("6. Switch account");
        System.out.println("7. Batch interest payments");
        System.out.println("8. Back to role selection");
    }

    private void processChoice(int choice) {
        switch (choice) {
            case 1:
                performCollectFee();
                break;
            case 2:
                performApplyInterest();
                break;
            case 3:
                displayActivityLog();
                break;
            case 4:
                performFreeze();
                break;
            case 5:
                performUnfreeze();
                break;
            case 6:
                selectedAccount = accountMenu.chooseAccount(bank, "Choose an account:");
                break;
            case 7:
                performBatchInterest();
                break;
            default:
                break;
        }
    }

    private double readRate() {
        return BigDecimal.valueOf(input.readAmount()).movePointLeft(2).doubleValue();
    }

    private void performCollectFee() {
        System.out.print("Enter the fee amount to collect: ");
        double feeAmount = input.readAmount();
        try {
            bank.collectFee(selectedAccount, feeAmount);
            System.out.printf("Fee collected. New balance: $%.2f%n", selectedAccount.getBalance());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid fee amount. No fee was collected.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No fee was collected.");
        }
    }

    private void performApplyInterest() {
        System.out.print("Enter the interest rate as a percent (e.g. 5 for 5%): ");
        double rate = readRate();
        try {
            bank.applyInterest(selectedAccount, rate);
            System.out.printf("Interest added. New balance: $%.2f%n", selectedAccount.getBalance());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No interest was added.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No interest was added.");
        }
    }

    private void displayActivityLog() {
        List<String> entries = bank.getAdminActivityLog();
        if (entries.isEmpty()) {
            System.out.println("No admin actions yet.");
            return;
        }
        for (String entry : entries) {
            System.out.println(entry);
        }
    }

    private void performFreeze() {
        try {
            bank.freezeAccount(selectedAccount);
            System.out.println(selectedAccount.getAccountName() + " is now frozen.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Account was not frozen.");
        }
    }

    private void performUnfreeze() {
        try {
            bank.unfreezeAccount(selectedAccount);
            System.out.println(selectedAccount.getAccountName() + " is now unfrozen.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Nothing was changed.");
        }
    }

    private void performBatchInterest() {
        System.out.println("Enter the interest rate as a percent: ");
        double rate = readRate();
        try {
            double total = bank.previewTotalInterest(rate);
            if (total == 0) {
                System.out.println("No interest to pay.");
                return;
            }
            printInterestPreview(rate, total);
            if (confirmPayment()) {
                bank.applyBatchInterest(rate);
                System.out.println("Interest paid.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No interest was paid.");
        }
    }

    private void printInterestPreview(double rate, double total) {
        System.out.println("Interest by account:");
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            if (!account.isClosed() && account.getBalance() > 0) {
                System.out.printf("%s: $%.2f%n", account.getAccountName(), account.calculateInterest(rate));
            }
        }
        System.out.printf("Total interest to pay: $%.2f%n", total);
    }

    private boolean confirmPayment() {
        System.out.println("1. Confirm payment");
        System.out.println("2. Cancel");
        if (input.readSelection(2) == 2) {
            System.out.println("Payment cancelled");
            return false;
        }
        return true;
    }
}
