package main;

import java.util.HashSet;
import java.util.Set;

// Asks for an account's PIN before it can be used, or has the customer create one if it has none.
public class PinMenu {

    private static final int MAX_ATTEMPTS = 3;

    private final InputReader input;
    private final PinRegistry pins;
    private final Set<BankAccount> unlockedAccounts = new HashSet<>();

    public PinMenu(InputReader input, PinRegistry pins) {
        this.input = input;
        this.pins = pins;
    }

    // Returns true if the account may be used now. Already-unlocked accounts are not asked again.
    public boolean unlock(BankAccount account) {
        if (unlockedAccounts.contains(account)) {
            return true;
        }
        if (!pins.hasPin(account)) {
            createPin(account);
            unlockedAccounts.add(account);
            return true;
        }
        return unlockWithPin(account);
    }

    private boolean unlockWithPin(BankAccount account){
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            System.out.printf("Enter the 4-digit PIN for %s (Account ID: %d): ",
                    account.getAccountName(), account.getAccountId());
            if (pins.matches(account, input.readText().trim())) {
                System.out.println("PIN accepted.");
                unlockedAccounts.add(account);
                return true;
            }
            System.out.println("Incorrect PIN.");
        }
        System.out.println("Too many incorrect attempts. Access denied.");
        return false;
    }

    private void createPin(BankAccount account) {
        System.out.printf("Set a 4-digit PIN for %s (Account ID: %d).%n",
                account.getAccountName(), account.getAccountId());
        while (true) {
            System.out.print("Enter new PIN: ");
            String first = input.readText().trim();
            System.out.print("Confirm PIN: ");
            String second = input.readText().trim();
            try {
                if (!first.equals(second)) {
                    throw new IllegalArgumentException("PINs do not match");
                }
                pins.setPin(account, new Pin(first));
                System.out.println("PIN set.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage() + ". Please try again.");
            }
        }
    }
    boolean isUnlocked(BankAccount account){
        return unlockedAccounts.contains(account);
    }
    // Called when a new customer session starts, so every account must be unlocked again.
    public void lockAll() {
        unlockedAccounts.clear();
    }
}
