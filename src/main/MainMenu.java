package main;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

public class MainMenu {

    private static final int EXIT_SELECTION = 18;
    private static final int MAX_SELECTION = EXIT_SELECTION;

    private BankAccount userAccount;
    private int currentCustomerId;
    private Bank bank;
    private InputReader input;
    private AccountMenu accountMenu;
    private PinMenu pinMenu;
    private AdminMenu adminMenu;
    private final DisputeMenu disputeMenu;
    private final SplitDepositMenu splitDepositMenu;
    private final LoanMenu loanMenu;

    public MainMenu() {
        this.bank = new Bank();
        this.userAccount = bank.createAccount();
        this.input = new InputReader(new Scanner(System.in));
        this.pinMenu = new PinMenu(input, new PinRegistry());
        this.accountMenu = new AccountMenu(input, pinMenu);
        this.disputeMenu = new DisputeMenu(input, bank.getDisputes());
        this.loanMenu = new LoanMenu(bank.getLoans(), input);
        this.splitDepositMenu = new SplitDepositMenu(input);
        this.adminMenu = new AdminMenu(bank, input, accountMenu);
    }

    private void printHeader() {
        System.out.println("Welcome to the 237 Bank App!");
        System.out.printf("Current account: %s (Account ID: %d)%n",
                userAccount.getAccountName(), userAccount.getAccountId());
    }

    public void displayOptions() {
        printHeader();
        System.out.println("1. Make a deposit");
        System.out.println("2. View transaction history");
        System.out.println("3. Create a new account");
        System.out.println("4. Switch account");
        System.out.println("5. Make a withdrawal");
        System.out.println("6. Check account balance");
        System.out.println("7. Transfer money");
        System.out.println("8. Close account");
        System.out.println("9. Rename account");
        System.out.println("10. Project future balance");
        System.out.println("11. Savings goal");
        System.out.println("12. Deposit foreign currency");
        System.out.println("13. Apply for a loan on the current account");
        System.out.println("14. Repay a loan on the current account");
        System.out.println("15. Dispute a transaction");
        System.out.println("16. View disputes for the current account");
        System.out.println("17. Split deposit by percentage across accounts");
        System.out.println(EXIT_SELECTION + ". Back to role selection");
    }

    public void processInput(int selection) {
        switch (selection) {
            case 1:
                performDeposit();
                break;
            case 2:
                displayTransactionHistory();
                break;
            case 3:
                createAdditionalAccount();
                break;
            case 4:
                switchAccount();
                break;
            case 5:
                performWithdrawal();
                break;
            case 6:
                performCheckBalance();
                break;
            case 7:
                performTransfer();
                break;
            case 8:
                performClose();
                break;
            case 9:
                accountMenu.performRename(bank.getAccountsForCustomer(currentCustomerId));
                break;
            case 10:
                performProjectBalance();
                break;
            case 11:
                accountMenu.performSavingsGoal(userAccount);
                break;
            case 12:
                accountMenu.performForeignDeposit(userAccount);
                break;
            case 13:
                loanMenu.apply(currentCustomerId, userAccount);
                break;
            case 14:
                loanMenu.repay(currentCustomerId, userAccount);
                break;
            case 15:
                disputeMenu.submit(currentCustomerId, userAccount);
                break;
            case 16:
                disputeMenu.viewForAccount(currentCustomerId, userAccount);
                break;
            case 17:
                splitDepositMenu.run(bank.getAccountsForCustomer(currentCustomerId));
                break;
            default:
                break;
        }
    }

    public void performDeposit() {
        System.out.print("How much would you like to deposit: ");
        double depositAmount = input.readAmount();
        try {
            userAccount.deposit(depositAmount);
            System.out.println("Deposit complete");
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid deposit");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performWithdrawal() {
        System.out.print("How much would you like to withdraw: ");
        double withdrawAmount = input.readAmount();
        try {
            userAccount.withdraw(withdrawAmount);
            System.out.println("Withdrawal complete");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was withdrawn.");
        }
    }

    public void performTransfer() {
        BankAccount source = accountMenu.chooseTransferSource(bank, currentCustomerId);
        if (source == null) {
            return;
        }
        try {
            BankAccount destination = accountMenu.chooseTransferDestination(bank, currentCustomerId, source);
            System.out.println("How much would you like to transfer?");
            double amount = input.readAmount();
            source.transferTo(destination, amount);
            System.out.printf("Transferred $%.2f from %s (Account ID: %d) to %s (Account ID: %d)%n", amount,
                    source.getAccountName(), source.getAccountId(), destination.getAccountName(),
                    destination.getAccountId());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No money was transferred.");
        }
    }

    public void performCheckBalance() {
        List<BankAccount> accounts = bank.getAccountsForCustomer(currentCustomerId);
        BigDecimal total = BigDecimal.ZERO;
        String totalLabel = "Total balance";

        for (int i = 0; i < accounts.size(); i++) {
            BankAccount account = accounts.get(i);
            if (!pinMenu.isUnlocked(account)) {
                System.out.printf("%d. %s: (locked)%n", i + 1, account.getAccountName());
                totalLabel = "Total for unlocked accounts";
                continue;
            }
            double balance = account.getBalance();
            System.out.printf("%d. %s: $%.2f%n", i + 1, account.getAccountName(), balance);
            total = total.add(BigDecimal.valueOf(balance));
        }

        System.out.printf("%s: $%.2f%n", totalLabel, total);
    }

    public void displayTransactionHistory() {
        System.out.println("Transaction history for " + userAccount.getAccountName() + ":");
        List<String> history = userAccount.getTransactionHistory();
        if (history.isEmpty()) {
            System.out.println("No transactions have been made.");
            return;
        }
        for (String transaction : history) {
            System.out.println(transaction);
        }
    }

    public void createAdditionalAccount() {
        userAccount = bank.createAccountForCustomer(currentCustomerId);
        pinMenu.unlock(userAccount);
        System.out.println(userAccount.getAccountName() + " created and selected.");
    }

    public void switchAccount() {
        BankAccount selected = accountMenu.selectCustomerAccount(bank, currentCustomerId);
        if (selected != null) {
            userAccount = selected;
            System.out.println("Selected " + userAccount.getAccountName());
        }
    }

    public void performClose() {
        for (LoanApplication loan : bank.getLoans().getPendingApplications()) {
            if (loan.getAccountId() == userAccount.getAccountId()) {
                System.out.println("This account has a pending loan application and cannot be closed");
                return;
            }
        }
        if (!bank.getLoans().getRepayableLoans(currentCustomerId, userAccount.getAccountId()).isEmpty()) {
            System.out.println("Please repay all outstanding loans before closing this account");
            return;
        }
        try {
            userAccount.close();
            System.out.println(userAccount.getAccountName() + " closed");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void performProjectBalance() {
        System.out.print("Enter the monthly interest rate as a percent (e.g. 1 for 1%): ");
        double monthlyRate = input.readRate();
        if (monthlyRate < 0) {
            System.out.println("Invalid interest rate. No projection was made.");
            return;
        }
        System.out.print("Enter the number of months to project: ");
        int months = input.readMonths();
        try {
            printProjection(monthlyRate, months);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No projection was made.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No projection was made.");
        }
    }

    private void printProjection(double monthlyRate, int months) {
        BalanceProjection projection = new BalanceProjection(userAccount);
        double projected = projection.projectBalance(monthlyRate, months);
        double interest = projection.projectInterest(monthlyRate, months);
        System.out.println("Projection for " + userAccount.getAccountName() + ":");
        System.out.printf("  Current balance:   $%.2f%n", userAccount.getBalance());
        System.out.printf("  After %d month(s): $%.2f%n", months, projected);
        System.out.printf("  Interest earned:   $%.2f%n", interest);
    }

    private boolean startCustomerSession() {
        pinMenu.lockAll();
        System.out.println("1. Existing customer");
        System.out.println("2. New customer");
        System.out.println("3. Back to role selection");

        int choice = input.readSelection(3);
        if (choice == 1) {
            return selectCustomerForSession();
        }
        if (choice == 2) {
            return registerCustomer();
        }
        return false;
    }

    private boolean registerCustomer() {
        System.out.print("Enter your name: ");
        String name = input.readText().trim();
        try {
            Customer customer = bank.createCustomer(name);
            userAccount = bank.createAccountForCustomer(customer.getId());
            currentCustomerId = customer.getId();

            System.out.printf("Welcome, %s! Your customer ID is %d.%n",
                    customer.getName(), currentCustomerId);
            pinMenu.unlock(userAccount);
            System.out.printf("%s is ready to use.%n", userAccount.getAccountName());
            return true;
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return false;
        }
    }

    private boolean selectCustomerForSession() {
        while (true) {
            System.out.print("Enter your customer ID (or 0 to go back): ");
            String text = input.readText().trim();
            if (text.equals("0"))
                return false;
            try {
                int id = Integer.parseInt(text);
                BankAccount account = accountMenu.selectCustomerAccount(bank, id);
                if (account == null)
                    return false;
                currentCustomerId = id;
                userAccount = account;
                return true;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a numeric customer ID.");
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void runCustomerMenu() {
        if (!startCustomerSession()) {
            return;
        }
        int selection = -1;
        while (selection != EXIT_SELECTION) {
            displayOptions();
            selection = input.readSelection(MAX_SELECTION);
            processInput(selection);
        }
    }

    public void run() {
        while (true) {
            System.out.println("Choose your role:");
            System.out.println("1. Customer");
            System.out.println("2. Admin");
            System.out.println("3. Exit");
            int role = input.readSelection(3);
            if (role == 1) {
                runCustomerMenu();
            } else if (role == 2) {
                userAccount = adminMenu.run(userAccount);
            } else {
                return;
            }
        }
    }

    public static void main(String[] args) {
        MainMenu bankApp = new MainMenu();
        bankApp.run();
    }
}
