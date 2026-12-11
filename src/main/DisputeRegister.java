package main;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DisputeRegister {
    private final Map<BankAccount, Customer> accountOwners;
    private final List<TransactionDispute> disputes = new ArrayList<>();
    private final List<String> adminActivity;

    DisputeRegister(Map<BankAccount, Customer> accountOwners, List<String>adminActivity){
        this.accountOwners = accountOwners;
        this.adminActivity = adminActivity;
    }
    public TransactionDispute submit(int customerId, BankAccount account, int transactionNumber, String reason){
        checkAccountOwner(customerId, account);
        List<String>history = account.getTransactionHistory();
        if(transactionNumber < 1 || transactionNumber > history.size()){
            throw new IllegalArgumentException("Please select a transaction from this account");
        }
        for(TransactionDispute existing : disputes){
            if(existing.getAccountId() == account.getAccountId() && existing.getTransactionNumber() == transactionNumber && existing.getStatus() == TransactionDispute.Status.PENDING){
                throw new IllegalArgumentException("This transaction already has a pending dispute.");
            }
        }
        String description = history.get(transactionNumber - 1);
        TransactionDispute dispute = new TransactionDispute(customerId, account.getAccountId(), transactionNumber, description, reason);
        disputes.add(dispute);
        return dispute;
    }

    public List<TransactionDispute>getPendingDisputes(){
        List<TransactionDispute> pending = new ArrayList<>();
        for(TransactionDispute dispute : disputes){
            if(dispute.getStatus() == TransactionDispute.Status.PENDING){
                pending.add(dispute);
            }
        }
        return pending;
    }

    public void review(TransactionDispute dispute, TransactionDispute.Status decision){
        if(!disputes.contains(dispute)){
            throw new IllegalArgumentException("Dispute not found.");
        }
        dispute.resolve(decision);
        adminActivity.add(String.format("Dispute for Account ID %d, transaction #%d: %s.", dispute.getAccountId(), dispute.getTransactionNumber(), dispute.getStatus()));
    }

    public List<TransactionDispute> getDisputesForAccount(int customerId, BankAccount account){
        checkAccountOwner(customerId, account);

        List<TransactionDispute> result = new ArrayList<>();
        for(TransactionDispute dispute: disputes){
            if(dispute.getCustomerId() == customerId && dispute.getAccountId() == account.getAccountId()){
                result.add(dispute);
            }
        }
        return result;
    }

    private void checkAccountOwner(int customerId, BankAccount account){
        Customer owner = accountOwners.get(account);
        if(owner == null || owner.getId() != customerId){
            throw new IllegalArgumentException("Account does not belong to customer.");
        }
    }
}
