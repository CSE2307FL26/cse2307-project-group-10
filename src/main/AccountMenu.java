package main;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AccountMenu {

    private InputReader input;
    private PinMenu pinMenu;
    private final Map<BankAccount, SavingsGoal> savingsGoals = new HashMap<>();

    public AccountMenu(InputReader input, PinMenu pinMenu) {
        this.input = input;
        this.pinMenu = pinMenu;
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
        BankAccount account;
        if (accounts.isEmpty()) {
            account = offerFirstAccount(bank, customerId);
        } else {
            account = chooseOwnedAccount(accounts, "Choose one of your accounts:");
        }
        if (account == null || !pinMenu.unlock(account)) {
            return null;
        }
        return account;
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
    // Picks one of the customer's accounts to send money from. Returns null if there is none or the PIN fails.
    BankAccount chooseTransferSource(Bank bank, int customerId) {
        List<BankAccount> ownedAccounts = bank.getAccountsForCustomer(customerId);
        if (ownedAccounts.isEmpty()) {
            System.out.println("You need an account to transfer money.");
            return null;
        }
        BankAccount source = chooseOwnedAccount(ownedAccounts, "Choose account to transfer FROM:");
        if (!pinMenu.unlock(source)) {
            return null;
        }
        return source;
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
        if (!pinMenu.unlock(account)) {
            return;
        }
        System.out.print("Enter a new account name: ");
        try {
            account.setAccountName(input.readText());
            System.out.println("Account renamed to: " + account.getAccountName());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performListAccounts(Bank bank) {
        ArrayList<String> summaries = new AccountReport(bank).getAccountSummaries();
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

    public void performSplitDeposit(List<BankAccount> ownedAccounts) {
        List<BankAccount> usable = new ArrayList<>();
        for (BankAccount account : ownedAccounts) {
            if (!account.isClosed() && !account.isFrozen()) {
                usable.add(account);
            }
        }
        if (usable.size() < 2) {
            System.out.println("You need at least two open, unfrozen accounts to split a deposit.");
            return;
        }

        System.out.print("How much would you like to deposit: ");
        double amount;
        while (true) {
            try {
                amount = SplitDeposit.parseAmount(input.readText());
                break;
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid number: ");
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage() + ". No money was deposited.");
                return;
            }
        }
        System.out.println("Enter a whole-number percentage for each account (0 to skip). They must add up to 100.");

        List<BankAccount> chosen = new ArrayList<>();
        List<Integer> percents = new ArrayList<>();
        for (BankAccount account : usable) {
            System.out.printf("%s (Account ID: %d): ", account.getAccountName(), account.getAccountId());
            int percent;
            try {
                percent = Integer.parseInt(input.readText().trim());
            } catch (NumberFormatException e) {
                System.out.println("Percentages must be whole numbers. No money was deposited.");
                return;
            }
            if (percent != 0) {
                chosen.add(account);
                percents.add(percent);
            }
        }

        try {
            List<Double> shares = SplitDeposit.deposit(amount, chosen, percents);
            for (int i = 0; i < chosen.size(); i++) {
                System.out.printf("Deposited $%.2f into %s (%d%%)%n",
                        shares.get(i), chosen.get(i).getAccountName(), percents.get(i));
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was deposited.");
        }
    }

    public void performForeignDeposit(BankAccount account) {
        Currency currency = chooseCurrency();
        System.out.print("How many " + currency.name() + " would you like to deposit: ");
        double amount = input.readAmount();
        try {
            double dollars = currency.toUsd(amount);
            account.deposit(dollars);
            System.out.printf("Deposited %.2f %s = $%.2f (%s)%n",
                    amount, currency.name(), dollars, currency.describeRate());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was deposited.");
        }
    }

    private Currency chooseCurrency() {
        Currency[] currencies = Currency.values();
        System.out.println("Choose a currency:");
        for (int i = 0; i < currencies.length; i++) {
            Currency currency = currencies[i];
            System.out.printf("%d. %s - %s (%s)%n",
                    i + 1, currency.name(), currency.getDisplayName(), currency.describeRate());
        }
        return currencies[input.readSelection(currencies.length) - 1];
    }

    public void displayAccountsBelowMinimum(Bank bank) {
        System.out.print("Enter the minimum balance: ");
        double minimum = input.readAmount();
         List<BankAccount> lowAccounts = new AccountReport(bank).getOpenAccountsBelow(minimum);
        if (lowAccounts.isEmpty()) {
            System.out.printf("No open accounts have a balance below $%.2f.%n", minimum);
            return;
        }
        System.out.printf("Open accounts with a balance below $%.2f:%n", minimum);
        for (BankAccount account : lowAccounts) {
            String frozenLabel = account.isFrozen() ? " (frozen)" : "";
            System.out.printf("%s (Account ID: %d)%s: $%.2f%n",
                    account.getAccountName(), account.getAccountId(), frozenLabel, account.getBalance());
        }
        System.out.println("Total: " + lowAccounts.size());
    }

    public void performReopen(Bank bank) {
        BankAccount account = chooseAccount(bank, "Choose an account to reopen:");
        try {
            bank.reopenAccount(account);
            System.out.println(account.getAccountName() + " has been reopened.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Nothing was changed.");
        }
    }
}
