package main;

import java.util.Map;

public class TransferRecipients {
    private final Map<BankAccount, Customer> accountOwners;

    TransferRecipients(Map<BankAccount, Customer> accountOwners) {
        this.accountOwners = accountOwners;
    }

    BankAccount find(int senderCustomerId, int accountId) {
        for (Map.Entry<BankAccount, Customer> entry : accountOwners.entrySet()) {
            BankAccount account = entry.getKey();
            Customer owner = entry.getValue();
            if (account.getAccountId() == accountId && owner.getId() != senderCustomerId) {
                return account;
            }
        }
        throw new IllegalArgumentException("No matching recipient account.");
    }
}
