package main;

final class TransferValidator {
    private TransferValidator() {
        // Prevent instantiation
    }
    static void validate(BankAccount source, BankAccount destination, double amount){
        if(destination == null || destination == source){
            throw new IllegalArgumentException("Invalid transfer.");
        }
        if(source.isClosed() || destination.isClosed()){
            throw new IllegalArgumentException("Both accounts must be open to transfer money.");
        }
        if(!Double.isFinite(amount) || amount <= 0 || amount > source.getBalance()){
            throw new IllegalArgumentException("Invalid transfer.");
        }
        if(source.isFrozen() || destination.isFrozen()){
            throw new IllegalStateException("One of the accounts is frozen.");
        }
    }
}
