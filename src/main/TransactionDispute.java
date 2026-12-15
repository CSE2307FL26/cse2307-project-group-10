package main;

public class TransactionDispute {
    public enum Status{
        PENDING,
        APPROVED,
        REJECTED
    }

    private final int customerId;
    private final int accountId;
    private final int transactionNumber;
    private final String transactionDescription;
    private final String reason;
    private Status status = Status.PENDING;

    public TransactionDispute(int customerId, int accountId, int transactionNumber,
        String transactionDescription, String reason) {
        if(transactionNumber < 1){
            throw new IllegalArgumentException("Transaction number must be at least 1.");
        }
        if(reason == null || reason.trim().isEmpty()){
            throw new IllegalArgumentException("Please enter a reason for the dispute");
        }
        this.customerId = customerId;
        this.accountId = accountId;
        this.transactionNumber = transactionNumber;
        this.transactionDescription = transactionDescription;
        this.reason = reason.trim();
    }
    public int getCustomerId(){
        return customerId;
    }
    public int getAccountId(){
        return accountId;
    }
    public int getTransactionNumber(){
        return transactionNumber;
    }
    public String getReason(){
        return reason;
    }
    public Status getStatus(){
        return status;
    }
    public String getTransactionDescription(){
        return transactionDescription;
    }
    void resolve(Status decision){
        if(status != Status.PENDING){
            throw new IllegalStateException("This dispute has already been reviewed");
        }
        if(decision != Status.APPROVED && decision != Status.REJECTED){
            throw new IllegalArgumentException("Choose APPROVED or REJECTED.");
        }
        status = decision;
    }
}
