package main;

import java.util.ArrayList;
import java.util.List;

final class SplitDepositMenu {
    private final InputReader input;

    SplitDepositMenu(InputReader input) {
        this.input = input;
    }

    void run(List<BankAccount> ownedAccounts) {
        List<BankAccount> usable = usableAccounts(ownedAccounts);
        if (usable.size() < 2) {
            System.out.println("You need at least two open, unfrozen accounts to split a deposit.");
            return;
        }
        try {
            double amount = readAmount();
            splitAcrossAccounts(amount, usable);
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was deposited.");
        }
    }

    private List<BankAccount> usableAccounts(List<BankAccount> accounts) {
        List<BankAccount> usable = new ArrayList<>();
        for (BankAccount account : accounts) {
            if (!account.isClosed() && !account.isFrozen()) {
                usable.add(account);
            }
        }
        return usable;
    }

    private double readAmount() {
        System.out.print("How much would you like to deposit: ");
        while (true) {
            try {
                return SplitDeposit.parseAmount(input.readText());
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid number: ");
            }
        }
    }

    private int readPercent(BankAccount account) {
        System.out.printf("%s (Account ID: %d): ", account.getAccountName(), account.getAccountId());
        try {
            return Integer.parseInt(input.readText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Percentages must be whole numbers", e);
        }
    }

    private void splitAcrossAccounts(double amount, List<BankAccount> usable) {
        System.out.println("Enter a whole-number percentage for each account (0 to skip). They must add up to 100.");
        List<BankAccount> chosen = new ArrayList<>();
        List<Integer> percents = new ArrayList<>();
        for (BankAccount account : usable) {
            int percent = readPercent(account);
            if (percent != 0) {
                chosen.add(account);
                percents.add(percent);
            }
        }
        List<Double> shares = SplitDeposit.deposit(amount, chosen, percents);
        for (int i = 0; i < chosen.size(); i++) {
            System.out.printf("Deposited $%.2f into %s (%d%%)%n",
                    shares.get(i), chosen.get(i).getAccountName(), percents.get(i));
        }
    }
}
