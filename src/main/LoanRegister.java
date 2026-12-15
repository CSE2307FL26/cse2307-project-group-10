package main;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class LoanRegister {
    private final Map<BankAccount, Customer> accountOwners;
    private final List<LoanApplication> applications = new ArrayList<>();
    private final List<String> adminActivity;

    LoanRegister(Map<BankAccount, Customer> accountOwners, List<String> adminActivity) {
        this.accountOwners = accountOwners;
        this.adminActivity = adminActivity;
    }

    public LoanApplication submit(int customerId, BankAccount account, double amount) {
        Customer owner = accountOwners.get(account);
        if (owner == null || owner.getId() != customerId) {
            throw new IllegalArgumentException("Account does not belong to customer.");
        }
        if (account.isClosed()) {
            throw new IllegalStateException("Cannot apply for a loan on a closed account.");
        }
        LoanApplication application = new LoanApplication(customerId, account.getAccountId(), amount);
        applications.add(application);
        return application;
    }

    public List<LoanApplication> getPendingApplications() {
        List<LoanApplication> pending = new ArrayList<>();
        for (LoanApplication application : applications) {
            if (application.getStatus() == LoanApplication.Status.PENDING) {
                pending.add(application);
            }
        }
        return pending;
    }

    public List<LoanApplication> getRepayableLoans(int customerId, int accountId) {
        List<LoanApplication> repayable = new ArrayList<>();
        for (LoanApplication loan : applications) {
            if (loan.getCustomerId() == customerId && loan.getAccountId() == accountId
                    && loan.getStatus() == LoanApplication.Status.APPROVED) {
                repayable.add(loan);
            }
        }
        return repayable;
    }

    public void approve(LoanApplication application) {
        BankAccount account = findLoanAccount(application);
        application.approveAndDisburse(account);
        adminActivity.add(String.format("Approved a $%.2f loan for %s (Account ID: %d).",
                application.getAmount(), account.getAccountName(), account.getAccountId()));
    }

    public void reject(LoanApplication application) {
        BankAccount account = findLoanAccount(application);
        application.reject();
        adminActivity.add(String.format("Rejected a $%.2f loan for %s (Account ID: %d).",
                application.getAmount(), account.getAccountName(), account.getAccountId()));
    }

    public void repay(int customerId, LoanApplication application, double paymentAmount) {
        BankAccount account = findLoanAccount(application);
        if (application.getCustomerId() != customerId) {
            throw new IllegalArgumentException("Loan does not belong to this customer.");
        }
        application.repayInstallment(account, paymentAmount);
    }

    private BankAccount findLoanAccount(LoanApplication application) {
        if (!applications.contains(application)) {
            throw new IllegalArgumentException("Loan application not found.");
        }
        for (Map.Entry<BankAccount, Customer> entry : accountOwners.entrySet()) {
            BankAccount account = entry.getKey();
            if (account.getAccountId() == application.getAccountId()
                    && entry.getValue().getId() == application.getCustomerId()) {
                return account;
            }
        }
        throw new IllegalArgumentException("Account for loan application not found.");
    }
}
