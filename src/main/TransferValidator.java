package main;

// Checks that a transfer between two accounts is allowed before any money moves.
final class TransferValidator {

    private final BankAccount source;
    private final BankAccount destination;
    private final double amount;

    TransferValidator(BankAccount source, BankAccount destination, double amount) {
        this.source = source;
        this.destination = destination;
        this.amount = amount;
    }

    void validate() {
        if (destination == null || destination == source) {
            throw new IllegalArgumentException("Invalid transfer.");
        }
        if (source.isClosed() || destination.isClosed()) {
            throw new IllegalArgumentException("Both accounts must be open to transfer money.");
        }
        if (!Double.isFinite(amount) || amount <= 0 || amount > source.getBalance()) {
            throw new IllegalArgumentException("Invalid transfer.");
        }
        if (source.isFrozen() || destination.isFrozen()) {
            throw new IllegalStateException("One of the accounts is frozen");
        }
    }
}