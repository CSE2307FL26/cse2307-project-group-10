package main;
import java.math.BigDecimal;

public class LoanApplication {
    public enum Status {
        PENDING,
        APPROVED,
        REJECTED,
        REPAID
    }

    private final int customerId;
    private final int accountId;
    private BigDecimal remainingPrincipal = BigDecimal.ZERO;
    private final double amount;
    private Status status = Status.PENDING;

    public LoanApplication(int customerId, int accountId, double amount) {
        if(!Double.isFinite(amount) || amount <= 0){
            throw new IllegalArgumentException("Loan amount must be greater than zero.");
        }
        requireWholeCents(amount);
        this.customerId = customerId;
        this.accountId = accountId;
        this.amount = amount;
    }

    private static void requireWholeCents(double amount){
        if(BigDecimal.valueOf(amount).stripTrailingZeros().scale() > 2){
            throw new IllegalArgumentException("Amount must be in whole cents.");
        }
    }

    public int getCustomerId() {
        return customerId;
    }

    public int getAccountId() {
        return accountId;
    }

    public double getAmount() {
        return amount;
    }

    public double getRemainingPrincipal(){
        return remainingPrincipal.doubleValue();
    }

    public Status getStatus() {
        return status;
    }

    void approveAndDisburse(BankAccount account){
        if(status != Status.PENDING){
            throw new IllegalStateException("Only pending loans can be approved.");          
        }
        requireLoanAccount(account);
        account.deposit(amount, "Loan disbursement");
        remainingPrincipal = BigDecimal.valueOf(amount);
        status = Status.APPROVED;
    }

    void reject(){
        if(status != Status.PENDING){
            throw new IllegalStateException("Only pending loans can be rejected");
        }
        status = Status.REJECTED;
    }

    private void requireLoanAccount(BankAccount account){
        if(account == null || account.getAccountId() != accountId){
            throw new IllegalArgumentException("Account does not match this loan application");
        }
    }

    void repayInstallment(BankAccount account, double paymentAmount){
        if(status != Status.APPROVED){
            throw new IllegalStateException("Only approved loans can be repaid");
        }
        requireLoanAccount(account);
        if(!Double.isFinite(paymentAmount) || paymentAmount <= 0){
            throw new IllegalArgumentException("Payment must be greater than zero");
        }
        requireWholeCents(paymentAmount);
        BigDecimal payment = BigDecimal.valueOf(paymentAmount);
        if(payment.compareTo(remainingPrincipal) > 0){
            throw new IllegalArgumentException("Payment exceeds the remaining principal");
        }

        account.withdraw(paymentAmount, "Loan repayment");
        remainingPrincipal = remainingPrincipal.subtract(payment);
        if(remainingPrincipal.signum() == 0){
            status = Status.REPAID;
        }
    }

}
