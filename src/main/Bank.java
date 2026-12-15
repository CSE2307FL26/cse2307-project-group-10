package main;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Bank {
    private final List<BankAccount> accounts = new ArrayList<>();
    private final List<String> adminActivity = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();
    final List<Customer> registeredCustomers = Collections.unmodifiableList(customers);
    private final Map<BankAccount, Customer> accountOwners = new HashMap<>();
    final Set<BankAccount> linkedAccounts = Collections.unmodifiableSet(accountOwners.keySet());
    final TransferRecipients transferRecipients = new TransferRecipients(accountOwners);
    final BatchFeeCollector batchFees = new BatchFeeCollector(accounts, linkedAccounts, adminActivity);
    private final LoanRegister loans = new LoanRegister(accountOwners, adminActivity);
    private final DisputeRegister disputes = new DisputeRegister(accountOwners, adminActivity);
    private int nextCustomerId = 1;

    public void collectFee(BankAccount account, double fee) {
        account.collectFee(fee);
        adminActivity.add(String.format("Charged a $%.2f fee to %s (Account ID: %d).",
                fee, account.getAccountName(), account.getAccountId()));
    }

    public void applyInterest(BankAccount account, double rate) {
        double balanceBefore = account.getBalance();
        account.applyInterest(rate);
        double interestPaid = account.getBalance() - balanceBefore;

        adminActivity.add(String.format("Paid $%.2f in interest to %s (Account ID: %d).",
            interestPaid, account.getAccountName(), account.getAccountId()));
    }

    public void freezeAccount(BankAccount account) {
        account.freeze();
        adminActivity.add(String.format("Froze %s (Account ID: %d).",
                account.getAccountName(), account.getAccountId()));
    }

    public void reopenAccount(BankAccount account) {
        account.reopen();
        adminActivity.add(String.format("Reopened %s (Account ID: %d).",
                account.getAccountName(), account.getAccountId()));
    }

    public void unfreezeAccount(BankAccount account) {
        account.unfreeze();
        adminActivity.add(String.format("Unfroze %s (Account ID: %d).",
                account.getAccountName(), account.getAccountId()));
    }
    public void setWithdrawalLimit(BankAccount account, WithdrawalLimit limit) {
        account.setWithdrawalLimit(limit);
        adminActivity.add("Set withdrawal limit for Account ID " + account.getAccountId()
                + " to " + limit.describe() + ".");
    }
    public LoanRegister getLoans() {
        return loans;
    }
    public DisputeRegister getDisputes() {
        return disputes;
    }
    public List<String> getAdminActivityLog() {
        return new ArrayList<>(adminActivity);
    }

    public Customer createCustomer(String name) {
        Customer customer = new Customer(nextCustomerId, name);
        customers.add(customer);
        nextCustomerId++;
        return customer;
    }

    Customer findCustomerById(int customerId) {
        for (Customer customer : customers) {
            if (customer.getId() == customerId) {
                return customer;
            }
        }
        throw new IllegalArgumentException("Customer with ID " + customerId + " not found");
    }

    public void linkAccountToCustomer(int customerId, BankAccount account) {
        Customer customer = findCustomerById(customerId);
        if (!accounts.contains(account)) {
            throw new IllegalArgumentException("Account does not belong to this bank");
        }
        if (accountOwners.containsKey(account)) {
            throw new IllegalStateException("Account is already linked to a customer");
        }
        accountOwners.put(account, customer);
    }

    public List<BankAccount> getAccountsForCustomer(int customerId) {
        Customer customer = findCustomerById(customerId);
        List<BankAccount> customerAccounts = new ArrayList<>();
        for (BankAccount account : accounts) {
            if (accountOwners.get(account) == customer) {
                customerAccounts.add(account);
            }
        }
        return customerAccounts;
    }

    public BankAccount createAccount() {
        BankAccount newAccount = new BankAccount();
        newAccount.setAccountName("Account " + (accounts.size() + 1));
        accounts.add(newAccount);
        return newAccount;
    }

    public BankAccount createAccountForCustomer(int customerId) {
        List<BankAccount> ownedAccounts = getAccountsForCustomer(customerId);
        List<String> usedNames = new ArrayList<>();
        for (BankAccount ownedAccount : ownedAccounts) {
            usedNames.add(ownedAccount.getAccountName());
        }

        int number = ownedAccounts.size() + 1;
        while (usedNames.contains("Account " + number)) {
            number++;
        }

        BankAccount account = createAccount();
        account.setAccountName("Account " + number);
        linkAccountToCustomer(customerId, account);
        return account;
    }
    public BankAccount findAccountById(int accountId) {
        for (BankAccount account : accounts) {
            if (account.getAccountId() == accountId) {
                return account;
            }
        }
        throw new IllegalArgumentException("No account with ID " + accountId + ".");
    }
    public BankAccount getAccount(int index) {
        return accounts.get(index);
    }

    public int getAccountCount() {
        return accounts.size();
    }

    public double previewTotalInterest(double rate) {
        if (!Double.isFinite(rate) || rate <= 0) {
            throw new IllegalArgumentException("Invalid interest rate");
        }
        double totalInterest = 0;

        for (BankAccount account : accounts) {
            double balance = account.getBalance();
            if (!account.isClosed() && balance > 0) {
                totalInterest += account.calculateInterest(rate);
            }
        }
        return totalInterest;
    }

    public void applyBatchInterest(double rate) {
        if (!Double.isFinite(rate) || rate <= 0) {
            throw new IllegalArgumentException("Invalid interest rate");
        }

        for (BankAccount account : accounts) {
            if (!account.isClosed() && account.getBalance() > 0) {
                applyInterest(account, rate);
            }
        }
    }
}
