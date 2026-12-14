package main;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AdminMenu {
private static final int BACK_SELECTION = 17;

    private Bank bank;
    private InputReader input;
    private AccountMenu accountMenu;
    private BankAccount selectedAccount;
    private final BatchFeeMenu batchFeeMenu;
    private final DisputeMenu disputeMenu;

    public AdminMenu(Bank bank, InputReader input, AccountMenu accountMenu) {
        this.bank = bank;
        this.input = input;
        this.accountMenu = accountMenu;
        this.selectedAccount = bank.getAccount(0);
        this.batchFeeMenu = new BatchFeeMenu(bank.batchFees, input);
        this.disputeMenu = new DisputeMenu(input, bank.disputes);
    }

    public BankAccount run(BankAccount currentAccount) {
        this.selectedAccount = currentAccount;

        int choice = -1;
        while (choice != BACK_SELECTION) {
            displayOptions();
            choice = input.readSelection(BACK_SELECTION);
            processChoice(choice);
        }
        return selectedAccount;
    }

    private void displayOptions() {
        String frozenLabel = selectedAccount.isFrozen() ? " (frozen)" : "";
        System.out.println("Admin Menu");
        System.out.printf("Account: %s (Account ID: %d)%s%n",
                selectedAccount.getAccountName(), selectedAccount.getAccountId(), frozenLabel);
        System.out.println("1. Collect a fee");
        System.out.println("2. Apply interest");
        System.out.println("3. View activity log");
        System.out.println("4. Freeze account");
        System.out.println("5. Unfreeze account");
        System.out.println("6. Switch account");
        System.out.println("7. Batch interest payments");
        System.out.println("8. Create customer profile");
        System.out.println("9. Link an unassigned account to a customer");
        System.out.println("10. View accounts for a customer");
        System.out.println("11. Set withdrawal limit");     
        System.out.println("12. View accounts below a minimum balance");
        System.out.println("13. Reopen a closed account");
        System.out.println("14. Review pending loan applications");
        System.out.println("15. Review pending disputes");
        System.out.println("16. Batch fee collection");
        System.out.println(BACK_SELECTION + ". Back to role selection");
    }

    private void processChoice(int choice) {
        switch (choice) {
            case 1: performCollectFee(); break;
            case 2: performApplyInterest(); break;
            case 3: displayActivityLog(); break;
            case 4: performFreeze(); break;
            case 5: performUnfreeze(); break;
            case 6: selectedAccount = accountMenu.chooseAccount(bank, "Choose an account:"); break;
            case 7: performBatchInterest(); break;
            case 8: performCreateCustomerProfile(); break;
            case 9: performLinkAccountToCustomer(); break;
            case 10: displayCustomerAccounts(); break;
            case 11: performSetWithdrawalLimit(); break;
            case 12: accountMenu.displayAccountsBelowMinimum(bank); break;
            case 13: accountMenu.performReopen(bank); break;
            case 14: reviewPendingLoans(); break;
            case 15: disputeMenu.reviewPending(); break;
            case 16: batchFeeMenu.run(); break;  
            default: break;
        }
    }

    private void reviewPendingLoans() {
        List<LoanApplication> pending = bank.loans.getPendingApplications();
        if (pending.isEmpty()) {
            System.out.println("No pending loan applications.");
            return;
        }
        LoanApplication selected = choosePendingLoan(pending);
        if (selected != null) {
            approveSelectedLoan(selected);
        }
    }

    private LoanApplication choosePendingLoan(List<LoanApplication> pending) {
        System.out.println("Pending loan applications:");
        for (int i = 0; i < pending.size(); i++) {
            LoanApplication loan = pending.get(i);
            System.out.printf("%d. Customer ID %d | Account ID %d | $%.2f%n",
                    i + 1, loan.getCustomerId(), loan.getAccountId(), loan.getAmount());
        }
        int back = pending.size() + 1;
        System.out.println(back + ". Back to Admin Menu");
        int choice = input.readSelection(back);
        return choice == back ? null : pending.get(choice - 1);
    }

    private void approveSelectedLoan(LoanApplication loan) {
        System.out.printf("Approve $%.2f for customer ID %d, account ID %d?%n",
                loan.getAmount(), loan.getCustomerId(), loan.getAccountId());
        if (!confirmPayment()) {
            return;
        }
        try {
            bank.loans.approve(loan);
            System.out.printf("Loan approved. $%.2f paid to account ID %d.%n",
                    loan.getAmount(), loan.getAccountId());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage() + ". Loan was not approved.");
        }
    }
  
    private void performSetWithdrawalLimit() {
        BankAccount account = chooseAccountById();
        if (account == null) {
            return;
        }
        System.out.print("Enter the maximum withdrawal amount for " + account.getAccountName()
                + " (0 to remove the limit): ");
        double maximum = input.readAmount();
        try {
            bank.setWithdrawalLimit(account, WithdrawalLimit.of(maximum));
            System.out.printf("Withdrawal limit for Account ID %d is now: %s%n",
                    account.getAccountId(), account.getWithdrawalLimit().describe());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid limit. Nothing was changed.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Nothing was changed.");
        }
    }

    // Lists every account with its current limit, then asks for an Account ID. Returns null if not found.
    private BankAccount chooseAccountById() {
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            System.out.printf("Account ID %d: %s - limit: %s%n", account.getAccountId(),
                    account.getAccountName(), account.getWithdrawalLimit().describe());
        }
        System.out.print("Enter the Account ID: ");
        try {
            return bank.findAccountById(Integer.parseInt(input.readText().trim()));
        } catch (NumberFormatException e) {
            System.out.println("Please enter a numeric Account ID.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        return null;
    }

    private void performCreateCustomerProfile() {
        System.out.print("Enter the customer's name: ");
        String name = input.readText().trim();
        try {
            Customer customer = bank.createCustomer(name);
            System.out.printf("Created customer %s (ID: %d)%n", customer.getName(), customer.getId());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private void performLinkAccountToCustomer() {
        BankAccount account = chooseUnassignedAccount();
        if (account == null) {
            return;
        }
        System.out.print("Enter the customer ID: ");

        try {
            int customerId = Integer.parseInt(input.readText().trim());
            bank.linkAccountToCustomer(customerId, account);
            System.out.printf("Linked %s to customer ID %d%n", account.getAccountName(), customerId);
        } catch (NumberFormatException e) {
            System.out.println("Invalid customer ID format.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    private BankAccount chooseUnassignedAccount() {
        List<BankAccount> available = new ArrayList<>();
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            if (!bank.linkedAccounts.contains(account)) {
                available.add(account);
                System.out.printf("%d. %s (Account ID: %d)%n",
                        available.size(), account.getAccountName(), account.getAccountId());
            }
        }
        if (available.isEmpty()) {
            System.out.println("No unassigned accounts.");
            return null;
        }
        int choice = input.readSelection(available.size());
        return available.get(choice - 1);
    }

    private void displayCustomerAccounts() {
        if (bank.registeredCustomers.isEmpty()) {
            System.out.println("No customers have registered yet.");
            return;
        }
        for (Customer customer : bank.registeredCustomers) {
            System.out.printf("Customer ID %d: %s%n", customer.getId(), customer.getName());
        }
        System.out.print("Enter the customer ID (or 0 to go back): ");
        try {
            int id = Integer.parseInt(input.readText().trim());
            if (id != 0) {
                printCustomerAccounts(bank.findCustomerById(id));
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid customer ID format.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private void printCustomerAccounts(Customer customer) {
        System.out.printf("Accounts for %s (Customer ID: %d):%n", customer.getName(), customer.getId());
        List<BankAccount> accounts = bank.getAccountsForCustomer(customer.getId());
        if (accounts.isEmpty()) {
            System.out.println("This customer has no linked accounts.");
            return;
        }
        for (BankAccount account : accounts) {
            System.out.printf("%s (Account ID: %d)%n", account.getAccountName(), account.getAccountId());
        }
    }

    private void performCollectFee() {
        System.out.print("Enter the fee amount to collect: ");
        double feeAmount = input.readAmount();
        try {
            bank.collectFee(selectedAccount, feeAmount);
            System.out.printf("Fee collected. New balance: $%.2f%n", selectedAccount.getBalance());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid fee amount. No fee was collected.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No fee was collected.");
        }
    }

    private void performApplyInterest() {
        System.out.print("Enter the interest rate as a percent (e.g. 5 for 5%): ");
        double rate = input.readRate();
        try {
            bank.applyInterest(selectedAccount, rate);
            System.out.printf("Interest added. New balance: $%.2f%n", selectedAccount.getBalance());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No interest was added.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". No interest was added.");
        }
    }

    private void displayActivityLog() {
        List<String> entries = bank.getAdminActivityLog();
        if (entries.isEmpty()) {
            System.out.println("No admin actions yet.");
            return;
        }
        for (String entry : entries) {
            System.out.println(entry);
        }
    }

    private void performFreeze() {
        try {
            bank.freezeAccount(selectedAccount);
            System.out.println(selectedAccount.getAccountName() + " is now frozen.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Account was not frozen.");
        }
    }

    private void performUnfreeze() {
        try {
            bank.unfreezeAccount(selectedAccount);
            System.out.println(selectedAccount.getAccountName() + " is now unfrozen.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ". Nothing was changed.");
        }
    }

    private void performBatchInterest() {
        System.out.println("Enter the interest rate as a percent: ");
        double rate = input.readRate();
        try {
            double total = bank.previewTotalInterest(rate);
            if (total == 0) {
                System.out.println("No interest to pay.");
                return;
            }
            printInterestPreview(rate, total);
            if (confirmPayment()) {
                bank.applyBatchInterest(rate);
                System.out.println("Interest paid.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid interest rate. No interest was paid.");
        }
    }

    private void printInterestPreview(double rate, double total) {
        System.out.println("Interest by account:");
        for (int i = 0; i < bank.getAccountCount(); i++) {
            BankAccount account = bank.getAccount(i);
            if (!account.isClosed() && account.getBalance() > 0) {
                System.out.printf("%s: $%.2f%n", account.getAccountName(), account.calculateInterest(rate));
            }
        }
        System.out.printf("Total interest to pay: $%.2f%n", total);
    }

    private boolean confirmPayment() {
        System.out.println("1. Confirm payment");
        System.out.println("2. Cancel");
        if (input.readSelection(2) == 2) {
            System.out.println("Payment cancelled");
            return false;
        }
        return true;
    }
}
