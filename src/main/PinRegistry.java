package main;

import java.util.HashMap;
import java.util.Map;

// Stores one PIN per account. Different accounts may use the same PIN if the customer chooses.
public class PinRegistry {

    private final Map<BankAccount, Pin> pins = new HashMap<>();

    public void setPin(BankAccount account, Pin pin) {
        if (account == null || pin == null) {
            throw new IllegalArgumentException("Account and PIN are required");
        }
        pins.put(account, pin);
    }

    public boolean hasPin(BankAccount account) {
        return pins.containsKey(account);
    }

    public boolean matches(BankAccount account, String attempt) {
        Pin pin = pins.get(account);
        if (pin == null) {
            return false;
        }
        return pin.matches(attempt);
    }
}
