package main;

import java.util.List;

// Loan screens: customers apply for and repay loans, admins review pending applications.
public class LoanMenu {

    private final LoanRegister loans;
    private final InputReader input;

    public LoanMenu(LoanRegister loans, InputReader input) {
        this.loans = loans;
        this.input = input;
    }

    public void apply(int customerId, BankAccount account) {
        System.out.printf("Loan amount for %s (Account ID: %d): ", account.getAccountName(), account.getAccountId());
        try {
            LoanApplication application = loans.submit(customerId, account, input.readAmount());
            System.out.printf("Loan application submitted for $%.2f. Status: %s%n",
                    application.getAmount(), application.getStatus());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void repay(int customerId, BankAccount account) {
        LoanApplication loan = chooseLoanToRepay(loans.getRepayableLoans(customerId, account.getAccountId()));
        if (loan == null) {
            return;
        }
        System.out.print("Enter the payment amount: ");
        double amount = input.readAmount();
        try {
            loans.repay(customerId, loan, amount);
            System.out.printf("Paid $%.2f. Remaining: $%.2f. Status: %s%n",
                    amount, loan.getRemainingPrincipal(), loan.getStatus());
        } catch (IllegalArgumentException | IllegalStateException e) {
            String message = e.getMessage();
            if (message == null) {
                message = "Insufficient funds.";
            }
            System.out.println(message);
        }
    }

    private LoanApplication chooseLoanToRepay(List<LoanApplication> repayable) {
        if (repayable.isEmpty()) {
            System.out.println("No loans to repay on this account");
            return null;
        }
        System.out.println("Choose a loan to repay: ");
        for (int i = 0; i < repayable.size(); i++) {
            LoanApplication loan = repayable.get(i);
            System.out.printf("%d. Original: $%.2f | Remaining: $%.2f%n",
                    i + 1, loan.getAmount(), loan.getRemainingPrincipal());
        }
        return chooseOrBack(repayable, "Back to Customer Menu");
    }

    public void reviewPending() {
        List<LoanApplication> pending = loans.getPendingApplications();
        if (pending.isEmpty()) {
            System.out.println("No pending loan applications.");
            return;
        }
        System.out.println("Pending loan applications:");
        for (int i = 0; i < pending.size(); i++) {
            LoanApplication loan = pending.get(i);
            System.out.printf("%d. Customer ID %d | Account ID %d | $%.2f%n",
                    i + 1, loan.getCustomerId(), loan.getAccountId(), loan.getAmount());
        }
        LoanApplication selected = chooseOrBack(pending, "Back to Admin Menu");
        if (selected != null) {
            reviewSelectedLoan(selected);
        }
    }

    private void reviewSelectedLoan(LoanApplication loan) {
        System.out.printf("Review $%.2f for customer ID %d, account ID %d%n",
                loan.getAmount(), loan.getCustomerId(), loan.getAccountId());
        System.out.printf("1. Confirm payment%n2. Cancel%n3. Reject application%n");
        int choice = input.readSelection(3);
        try {
            if (choice == 1) {
                loans.approve(loan);
                System.out.printf("Loan approved. $%.2f paid to account ID %d.%n",
                        loan.getAmount(), loan.getAccountId());
            } else if (choice == 3) {
                loans.reject(loan);
                System.out.println("Loan application rejected.");
            } else {
                System.out.println("Review cancelled. Application is still pending.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    // Shows a "Back" option after the listed loans; returns the chosen loan, or
    // null for Back.
    private LoanApplication chooseOrBack(List<LoanApplication> options, String backLabel) {
        int back = options.size() + 1;
        System.out.println(back + ". " + backLabel);
        int choice = input.readSelection(back);
        if (choice == back) {
            return null;
        }
        return options.get(choice - 1);
    }
}
