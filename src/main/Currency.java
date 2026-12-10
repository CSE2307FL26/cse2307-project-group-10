package main;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum Currency {
    EUR("Euro", 1.08),
    GBP("British Pound", 1.27),
    JPY("Japanese Yen", 0.0067),
    CNY("Chinese Yuan", 0.14),
    AUD("Australian Dollar", 0.66);

    private final String displayName;
    private final double usdRate;

    Currency(String displayName, double usdRate) {
        this.displayName = displayName;
        this.usdRate = usdRate;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String describeRate() {
        return "1 " + name() + " = $" + BigDecimal.valueOf(usdRate).toPlainString();
    }

    // Converts an amount of this currency to US dollars, rounded half up to the cent.
    public double toUsd(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Amount must be more than 0");
        }
        BigDecimal dollars = BigDecimal.valueOf(amount)
                .multiply(BigDecimal.valueOf(usdRate))
                .setScale(2, RoundingMode.HALF_UP);
        if (dollars.signum() == 0) {
            throw new IllegalArgumentException("Amount is too small to convert to at least $0.01");
        }
        return dollars.doubleValue();
    }
}
