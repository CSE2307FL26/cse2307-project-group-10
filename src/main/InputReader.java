package main;

import java.math.BigDecimal;
import java.util.Scanner;

public class InputReader {

    // Longest projection a user can ask for
    public static final int MAX_PROJECTION_MONTHS = 600;
    private Scanner keyboardInput;

    public InputReader(Scanner keyboardInput) {
        this.keyboardInput = keyboardInput;
    }

    public int readSelection(int max) {
        while (true) {
            System.out.print("Please make a selection: ");
            try {
                return parseSelection(keyboardInput.nextLine(), max);
            } catch (IllegalArgumentException e) {
                System.out.println("Please enter a number from 1 to " + max + ".");
            }
        }
    }

    public double readAmount() {
        while (true) {
            try {
                return parseAmount(keyboardInput.nextLine());
            } catch (IllegalArgumentException e) {
                System.out.print("Please enter a valid number: ");
            }
        }
    }

     public double readRate() {
        return BigDecimal.valueOf(readAmount()).movePointLeft(2).doubleValue();
    }

    public int readMonths() {
        while (true) {
            try {
                return parseMonths(keyboardInput.nextLine());
            } catch (IllegalArgumentException e) {
                System.out.print("Please enter a valid number of months from 1 to "
                        + MAX_PROJECTION_MONTHS + ": ");
            }
        }
    }

    public String readText() {
        return keyboardInput.nextLine();
    }
   // Converts typed text into a number, else throws
    public static double parseAmount(String text) {
        try {
            double amount = Double.parseDouble(text.trim());
            if (!Double.isFinite(amount)) {
                throw new IllegalArgumentException();
            }
            return amount;
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException();
        }
    }

    // Converts typed text into a menu choice from 1 to max, else throws
    public static int parseSelection(String text, int max) {
        try {
            int selection = Integer.parseInt(text.trim());
            if (selection < 1 || selection > max) {
                throw new IllegalArgumentException();
            }
            return selection;
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException();
        }
    }

    // Converts typed text into a month count from 1 to MAX_PROJECTION_MONTHS, else
    // throws
    public static int parseMonths(String text) {
        return parseSelection(text, MAX_PROJECTION_MONTHS);
    }
}

