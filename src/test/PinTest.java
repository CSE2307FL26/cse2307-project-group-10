package test;

import main.BankAccount;
import main.Pin;
import main.PinRegistry;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class PinTest {

    @Test
    public void testValidPinMatches() {
        Pin pin = new Pin("1234");
        assertTrue(pin.matches("1234"));
    }

    @Test
    public void testWrongPinDoesNotMatch() {
        Pin pin = new Pin("1234");
        assertFalse(pin.matches("4321"));
        assertFalse(pin.matches(""));
        assertFalse(pin.matches(null));
    }

    @Test
    public void testPinWithLeadingZeroIsAllowed() {
        assertTrue(new Pin("0007").matches("0007"));
    }

    @Test
    public void testPinMustBeFourDigits() {
        assertThrows(IllegalArgumentException.class, () -> new Pin("123"));
        assertThrows(IllegalArgumentException.class, () -> new Pin("12345"));
        assertThrows(IllegalArgumentException.class, () -> new Pin(""));
        assertThrows(IllegalArgumentException.class, () -> new Pin(null));
    }

    @Test
    public void testPinMustBeDigitsOnly() {
        assertThrows(IllegalArgumentException.class, () -> new Pin("12a4"));
        assertThrows(IllegalArgumentException.class, () -> new Pin("12 4"));
        assertThrows(IllegalArgumentException.class, () -> new Pin("-123"));
    }

    @Test
    public void testNewAccountHasNoPin() {
        PinRegistry pins = new PinRegistry();
        assertFalse(pins.hasPin(new BankAccount()));
    }

    @Test
    public void testRegistryChecksPinForAccount() {
        PinRegistry pins = new PinRegistry();
        BankAccount account = new BankAccount();
        pins.setPin(account, new Pin("1234"));
        assertTrue(pins.hasPin(account));
        assertTrue(pins.matches(account, "1234"));
        assertFalse(pins.matches(account, "9999"));
    }

    @Test
    public void testEachAccountHasItsOwnPin() {
        PinRegistry pins = new PinRegistry();
        BankAccount checking = new BankAccount();
        BankAccount savings = new BankAccount();
        pins.setPin(checking, new Pin("1111"));
        pins.setPin(savings, new Pin("2222"));
        assertTrue(pins.matches(checking, "1111"));
        assertFalse(pins.matches(checking, "2222"));
        assertTrue(pins.matches(savings, "2222"));
    }

    @Test
    public void testTwoAccountsMayShareTheSamePin() {
        PinRegistry pins = new PinRegistry();
        BankAccount first = new BankAccount();
        BankAccount second = new BankAccount();
        pins.setPin(first, new Pin("4321"));
        pins.setPin(second, new Pin("4321"));
        assertTrue(pins.matches(first, "4321"));
        assertTrue(pins.matches(second, "4321"));
    }

    @Test
    public void testAccountWithoutPinNeverMatches() {
        PinRegistry pins = new PinRegistry();
        assertFalse(pins.matches(new BankAccount(), "1234"));
    }

    @Test
    public void testChangingPinReplacesOldPin() {
        PinRegistry pins = new PinRegistry();
        BankAccount account = new BankAccount();
        pins.setPin(account, new Pin("1111"));
        pins.setPin(account, new Pin("2222"));
        assertFalse(pins.matches(account, "1111"));
        assertTrue(pins.matches(account, "2222"));
    }

    @Test
    public void testRegistryRejectsMissingValues() {
        PinRegistry pins = new PinRegistry();
        assertThrows(IllegalArgumentException.class, () -> pins.setPin(null, new Pin("1234")));
        assertThrows(IllegalArgumentException.class, () -> pins.setPin(new BankAccount(), null));
    }
}
