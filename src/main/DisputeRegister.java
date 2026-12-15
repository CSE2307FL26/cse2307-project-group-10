package main;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

public class DisputeRegister {
    private final Map<BankAccount, Customer> accountOwners;
    private final List<TransactionDispute> disputes = new ArrayList<>();
    private final List<String> adminActivity;

    DisputeRegister(Map<BankAccount, Customer> accountOwners, List<String> adminActivity) {
        this.accountOwners = accountOwners;
        this.adminActivity = adminActivity;
    }

    public TransactionDispute submit(int customerId, BankAccount account, int transactionNumber, String reason) {
        checkAccountOwner(customerId, account);
        List<String> history = account.getTransactionHistory();
        if (transactionNumber < 1 || transactionNumber > history.size()) {
            throw new IllegalArgumentException("Please select a transaction from this account");
        }
        for (TransactionDispute existing : disputes) {
            if (existing.getAccountId() == account.getAccountId()
                    && existing.getTransactionNumber() == transactionNumber
                    && existing.getStatus() != TransactionDispute.Status.REJECTED) {
                throw new IllegalArgumentException("This transaction already has a pending or approved dispute.");
            }
        }
        String description = history.get(transactionNumber - 1);
        TransactionDispute dispute = new TransactionDispute(customerId, account.getAccountId(), transactionNumber,
                description, reason);
        disputes.add(dispute);
        return dispute;
    }

    public List<TransactionDispute> getPendingDisputes() {
        List<TransactionDispute> pending = new ArrayList<>();
        for (TransactionDispute dispute : disputes) {
            if (dispute.getStatus() == TransactionDispute.Status.PENDING) {
                pending.add(dispute);
            }
        }
        return pending;
    }

    public void review(TransactionDispute dispute, TransactionDispute.Status decision) {
        review(dispute, decision, 0);
    }

    public void review(TransactionDispute dispute, TransactionDispute.Status decision, double refundAmount) {
        if (!disputes.contains(dispute)) {
            throw new IllegalArgumentException("Dispute not found.");
        }
        if (dispute.getStatus() != TransactionDispute.Status.PENDING) {
            throw new IllegalStateException("This dispute has already been reviewed.");
        }
        String detail = "";
        if (decision == TransactionDispute.Status.APPROVED) {
            refundOriginalAccount(dispute, refundAmount);
            detail = String.format(" Refund: $%.2f.", refundAmount);
        } else if (refundAmount != 0) {
            throw new IllegalArgumentException("Only approved disputes can receive a refund.");
        }
        dispute.resolve(decision);
        adminActivity.add(String.format("Dispute for Account ID %d, transaction #%d: %s.%s",
                dispute.getAccountId(), dispute.getTransactionNumber(), decision, detail));
    }

    public List<TransactionDispute> getDisputesForAccount(int customerId, BankAccount account) {
        checkAccountOwner(customerId, account);

        List<TransactionDispute> result = new ArrayList<>();
        for (TransactionDispute dispute : disputes) {
            if (dispute.getCustomerId() == customerId && dispute.getAccountId() == account.getAccountId()) {
                result.add(dispute);
            }
        }
        return result;
    }

    private void refundOriginalAccount(TransactionDispute dispute, double amount) {
        if (!Double.isFinite(amount) || amount <= 0 || BigDecimal.valueOf(amount).scale() > 2) {
            throw new IllegalArgumentException("Enter a positive refund amount in whole cents.");
        }
        BankAccount account = findOriginalAccount(dispute);
        BigDecimal total = BigDecimal.valueOf(account.getBalance()).add(BigDecimal.valueOf(amount));
        double newBalance = total.doubleValue();
        if (!Double.isFinite(newBalance) || BigDecimal.valueOf(newBalance).compareTo(total) != 0) {
            throw new IllegalArgumentException("The account cannot represent this refund accurately.");
        }
        account.deposit(amount, "Dispute refund for transaction #" + dispute.getTransactionNumber());
    }

    private BankAccount findOriginalAccount(TransactionDispute dispute) {
        for (BankAccount account : accountOwners.keySet()) {
            if (account.getAccountId() == dispute.getAccountId()) {
                checkAccountOwner(dispute.getCustomerId(), account);
                return account;
            }
        }
        throw new IllegalArgumentException("The original account could not be found.");
    }

    private void checkAccountOwner(int customerId, BankAccount account) {
        Customer owner = accountOwners.get(account);
        if (owner == null || owner.getId() != customerId) {
            throw new IllegalArgumentException("Account does not belong to customer.");
        }
    }
}
