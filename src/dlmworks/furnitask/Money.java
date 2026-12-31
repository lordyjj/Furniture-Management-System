package dlmworks.furnitask;

import java.util.Locale;

public final class Money {
    private Money() {}

    // --- Converts cents (e.g. 150000) to "₱1,500.00" ---
    public static String format(long cents) {
        String sign = cents < 0 ? "-" : "";
        long abs = Math.abs(cents);
        return String.format(Locale.US, "%s₱%,d.%02d", sign, abs / 100, abs % 100);
    }
}
