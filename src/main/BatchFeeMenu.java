package main;

import java.math.BigDecimal;
import java.util.List;

// Admin screen for batch fee collection: ask for a fee, preview it, then confirm or cancel.
public class BatchFeeMenu {

    private final BatchFeeCollector collector;
    private final InputReader input;

    public BatchFeeMenu(BatchFeeCollector collector, InputReader input) {
        this.collector = collector;
        this.input = input;
    }

    public void run() {
        System.out.print("Enter the fee to charge every open customer account: ");
        try {
    double fee = readFee();
            BigDecimal total = collector.previewTotalExact(fee);
            List<BankAccount> open = collector.getOpenAccounts();
            if (open.isEmpty()) {
                System.out.println("No open customer accounts to charge. No fees were collected.");
                return;
            }
            printPreview(open, fee, total);
            if (confirm()) {
                int charged = collector.collect(fee);
                System.out.printf("Collected $%.2f from %d account(s).%n", total, charged);
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage() + ". No fees were collected.");
        }
    }

    private double readFee() {
    while (true) {
        try {
            BigDecimal amount = new BigDecimal(input.readText().trim());
            return BatchFeeCollector.exactDouble(amount);
        } catch (NumberFormatException e) {
            System.out.print("Please enter a valid number: ");
        }
    }
}

    private void printPreview(List<BankAccount> open, double fee, BigDecimal total) {
        System.out.println("Balances after the fee:");
        for (BankAccount account : open) {
            double after = BigDecimal.valueOf(account.getBalance())
                    .subtract(BigDecimal.valueOf(fee)).doubleValue();
            System.out.printf("%s (Account ID: %d): %s -> %s%n", account.getAccountName(),
                    account.getAccountId(), money(account.getBalance()), money(after));
        }
        System.out.printf("Total fees to collect: $%.2f from %d account(s)%n", total, open.size());
    }

    private boolean confirm() {
        System.out.println("1. Confirm fees");
        System.out.println("2. Cancel");
        if (input.readSelection(2) == 2) {
            System.out.println("Cancelled. No fees were collected.");
            return false;
        }
        return true;
    }

    // Shows negative amounts as -$5.00 instead of $-5.00
    private static String money(double amount) {
        String sign = "$";
        if (amount < 0) {
            sign = "-$";
        }
        return sign + String.format("%.2f", Math.abs(amount));
    }
}
