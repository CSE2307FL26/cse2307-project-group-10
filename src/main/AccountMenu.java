package main;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class AccountMenu {

    private InputReader input;
    private final Map<BankAccount, SavingsGoal> savingsGoals = new HashMap<>();

    public AccountMenu(InputReader input) {
        this.input = input;
    }

    public void printAccounts(Bank bank) {
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            String status = "";
            if (account.isClosed()) {
                status = " (closed)";
            } else if (account.isFrozen()) {
                status = " (frozen)";
            }
            System.out.printf("%d. %s (Account ID: %d)%s%n",
                    i + 1, account.getAccountName(), account.getAccountId(), status);
        }
    }

    public BankAccount chooseAccount(Bank bank, String prompt) {
        System.out.println(prompt);
        printAccounts(bank);
        int selection = input.readSelection(bank.getAccountCount());
        return bank.getAccount(selection - 1);
    }

    public BankAccount selectCustomerAccount(Bank bank, int customerId) {
        List<BankAccount> accounts = bank.getAccountsForCustomer(customerId);
        if (accounts.isEmpty()) {
            return offerFirstAccount(bank, customerId);
        }
        return chooseOwnedAccount(accounts, "Choose one of your accounts:");
    }

    BankAccount chooseOwnedAccount(List<BankAccount> accounts, String prompt) {
        if (accounts.size() == 1) {
            return accounts.get(0);
        }

        System.out.println(prompt);
        for (int i = 0; i < accounts.size(); i++) {
            BankAccount account = accounts.get(i);
            System.out.printf("%d. %s (Account ID: %d)%n",
                    i + 1, account.getAccountName(), account.getAccountId());
        }
        int choice = input.readSelection(accounts.size());
        return accounts.get(choice - 1);
    }

    BankAccount chooseTransferDestination(Bank bank, int customerId, BankAccount source) {
        System.out.println("1. Transfer between my accounts");
        System.out.println("2. Send to another customer");
        if (input.readSelection(2) == 2) {
            System.out.print("Enter the recipient's Account ID: ");
            try {
                int id = Integer.parseInt(input.readText().trim());
                return bank.transferRecipients.find(customerId, id);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Please enter a numeric Account ID.");
            }
        }
        List<BankAccount> destinations = bank.getAccountsForCustomer(customerId);
        destinations.remove(source);
        if (destinations.isEmpty()) {
            throw new IllegalArgumentException("You need a second account to transfer between your accounts.");
        }
        return chooseOwnedAccount(destinations, "Choose account to transfer TO:");
    }

    private BankAccount offerFirstAccount(Bank bank, int customerId) {
        System.out.println("You have no linked accounts.");
        System.out.println("1. Create your first account");
        System.out.println("2. Back to role selection");
        if (input.readSelection(2) == 2) {
            return null;
        }

        BankAccount account = bank.createAccountForCustomer(customerId);
        System.out.println(account.getAccountName() + " created and linked to you.");
        return account;
    }

    public void performRename(List<BankAccount> ownedAccounts) {
        BankAccount account = chooseOwnedAccount(ownedAccounts, "Choose an account to rename:");
        System.out.print("Enter a new account name: ");
        try {
            account.setAccountName(input.readText());
            System.out.println("Account renamed to: " + account.getAccountName());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performListAccounts(Bank bank) {
        ArrayList<String> summaries = bank.getAccountSummaries();
        if (summaries.isEmpty()) {
            System.out.println("No bank accounts available.");
            return;
        }
        System.out.println("----- All Bank Accounts -----");
        for (String summary : summaries) {
            System.out.println(summary);
            System.out.println();
        }
        System.out.println("Total Accounts: " + summaries.size());
    }

    void applyForLoan(LoanRegister loans, int customerId, BankAccount account){
        System.out.printf("Loan amount for %s (Account ID: %d): ", account.getAccountName(), account.getAccountId());
        try{
            LoanApplication application = loans.submit(customerId, account, input.readAmount());
            System.out.printf("Loan application submitted for $%.2f. Status: %s%n",
                    application.getAmount(), application.getStatus());
        } catch (IllegalArgumentException | IllegalStateException e){
            System.out.println(e.getMessage());
        }
    }

    void repayLoan(LoanRegister loans, int customerId, BankAccount account){
        List<LoanApplication> repayable = loans.getRepayableLoans(customerId, account.getAccountId());
        LoanApplication loan = chooseLoanToRepay(repayable);
        if(loan == null){
            return;
        }
        System.out.print("Enter the payment amount: ");
        double amount = input.readAmount();
        try{
            loans.repay(customerId, loan, amount);
             System.out.printf("Paid $%.2f. Remaining: $%.2f. Status: %s%n",
                    amount, loan.getRemainingPrincipal(), loan.getStatus());
        } catch(IllegalArgumentException | IllegalStateException e){
            System.out.println(e.getMessage() == null ? "Insufficient funds." : e.getMessage());
        }
    }

    private LoanApplication chooseLoanToRepay(List<LoanApplication> loans){
        if(loans.isEmpty()){
            System.out.println("No loans to repay on this account");
            return null;
        }

        System.out.println("Choose a loan to repay: ");
        for(int i = 0; i < loans.size(); i++){
            LoanApplication loan = loans.get(i);
            System.out.printf("%d. Original: $%.2f | Remaining: $%.2f%n",
                    i + 1, loan.getAmount(), loan.getRemainingPrincipal());
        }
        int back = loans.size() + 1;
        System.out.println(back + ". Back to Customer Menu");
        int choice = input.readSelection(back);
        return choice == back ? null : loans.get(choice - 1);
    }

    public void performSavingsGoal(BankAccount account) {
        if (account.isClosed()) {
            System.out.println("Account is closed. Savings goals are only for open accounts.");
            return;
        }
        SavingsGoal goal = savingsGoals.get(account);
        if (goal != null) {
            printGoalProgress(account, goal);
        } else {
            System.out.println("No savings goal set for " + account.getAccountName() + ".");
        }
        System.out.println("1. Set a new savings goal");
        System.out.println("2. Back");
        if (input.readSelection(2) == 1) {
            setSavingsGoal(account);
        }
    }

    private void setSavingsGoal(BankAccount account) {
        System.out.print("Enter your savings goal amount: ");
        try {
            SavingsGoal goal = new SavingsGoal(input.readAmount());
            savingsGoals.put(account, goal);
            printGoalProgress(account, goal);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage() + ". No goal was set.");
        }
    }

    private void printGoalProgress(BankAccount account, SavingsGoal goal) {
        System.out.printf("Savings goal for %s: $%.2f%n", account.getAccountName(), goal.getTarget());
        System.out.printf("Current balance: $%.2f%n", account.getBalance());
        if (goal.isReached(account)) {
            System.out.println("Goal reached!");
        } else {
            System.out.printf("Still needed: $%.2f%n", goal.getAmountRemaining(account));
        }
    }
}
