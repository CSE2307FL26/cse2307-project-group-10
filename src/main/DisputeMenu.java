package main;

import java.util.List;

public class DisputeMenu {
    private final InputReader input;
    private final DisputeRegister disputes;

    public DisputeMenu(InputReader input, DisputeRegister disputes) {
        this.input = input;
        this.disputes = disputes;
    }

    public void submit(int customerId, BankAccount account) {
        List<String> history = account.getTransactionHistory();
        if (history.isEmpty()) {
            System.out.println("This account has no transactions to dispute.");
            return;
        }
        System.out.println("Choose a transaction to dispute:");
        for (int i = 0; i < history.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, history.get(i));
        }
        int back = history.size() + 1;
        System.out.println(back + ". Back to Customer Menu");
        int choice = input.readSelection(back);
        if (choice != back) {
            submitWithReason(customerId, account, choice);
        }
    }

    private void submitWithReason(int customerId, BankAccount account, int number) {
        System.out.print("Why are you disputing this transaction? ");
        String reason = input.readText();
        try {
            TransactionDispute dispute = disputes.submit(customerId, account, number, reason);
            System.out.printf("Dispute submitted for transaction %d. Status: %s%n", dispute.getTransactionNumber(),
                    dispute.getStatus());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public void viewForAccount(int customerId, BankAccount account) {
        try {
            List<TransactionDispute> records = disputes.getDisputesForAccount(customerId, account);
            System.out.printf("Disputes for %s (Account ID: %d)%n",
                    account.getAccountName(), account.getAccountId());
            if (records.isEmpty()) {
                System.out.println("No disputes for this account.");
                return;
            }
            for (TransactionDispute dispute : records) {
                System.out.printf("Transaction #%d | Status: %s%n",
                        dispute.getTransactionNumber(), dispute.getStatus());
                System.out.printf("   %s%n   Reason: %s%n",
                        dispute.getTransactionDescription(), dispute.getReason());
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public void reviewPending() {
        List<TransactionDispute> pending = disputes.getPendingDisputes();
        if (pending.isEmpty()) {
            System.out.println("No pending disputes.");
            return;
        }
        System.out.println("Choose a dispute to review:");
        for (int i = 0; i < pending.size(); i++) {
            TransactionDispute d = pending.get(i);
            System.out.printf("%d. Customer ID %d | Account ID %d | Transaction #%d%n",
                    i + 1, d.getCustomerId(), d.getAccountId(), d.getTransactionNumber());
            System.out.printf("   %s%n   Reason: %s%n", d.getTransactionDescription(), d.getReason());
        }
        int back = pending.size() + 1;
        System.out.println(back + ". Back to Admin Menu");
        int choice = input.readSelection(back);
        if (choice != back) {
            reviewSelected(pending.get(choice - 1));
        }
    }

    private void reviewSelected(TransactionDispute dispute) {
        System.out.println("1. Approve");
        System.out.println("2. Reject");
        System.out.println("3. Back to Admin Menu");
        int choice = input.readSelection(3);
        if (choice == 3) {
            return;
        }
        try {
            if (choice == 1) {
                System.out.printf("Refund amount for Account ID %d ($): ", dispute.getAccountId());
                disputes.review(dispute, TransactionDispute.Status.APPROVED, input.readAmount());
            } else {
                disputes.review(dispute, TransactionDispute.Status.REJECTED);
            }
            System.out.printf("Transaction #%d: %s%n", dispute.getTransactionNumber(), dispute.getStatus());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
