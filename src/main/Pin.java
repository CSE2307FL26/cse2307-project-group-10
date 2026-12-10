package main;

// A 4-digit PIN that protects one bank account.
public class Pin {

    private static final String FOUR_DIGITS = "[0-9]{4}";

    private final String digits;

    public Pin(String digits) {
        if (digits == null || !digits.matches(FOUR_DIGITS)) {
            throw new IllegalArgumentException("PIN must be exactly 4 digits");
        }
        this.digits = digits;
    }

    public boolean matches(String attempt) {
        return digits.equals(attempt);
    }
}
