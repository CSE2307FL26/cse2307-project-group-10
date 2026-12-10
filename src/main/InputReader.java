package main;

import java.math.BigDecimal;
import java.util.Scanner;

public class InputReader {

    private Scanner keyboardInput;

    public InputReader(Scanner keyboardInput) {
        this.keyboardInput = keyboardInput;
    }

    public int readSelection(int max) {
        while (true) {
            System.out.print("Please make a selection: ");
            try {
                return Bank.parseSelection(keyboardInput.nextLine(), max);
            } catch (IllegalArgumentException e) {
                System.out.println("Please enter a number from 1 to " + max + ".");
            }
        }
    }

    public double readAmount() {
        while (true) {
            try {
                return Bank.parseAmount(keyboardInput.nextLine());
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
                return Bank.parseMonths(keyboardInput.nextLine());
            } catch (IllegalArgumentException e) {
                System.out.print("Please enter a valid number of months from 1 to "
                        + Bank.MAX_PROJECTION_MONTHS + ": ");
            }
        }
    }

    public String readText() {
        return keyboardInput.nextLine();
    }
}
