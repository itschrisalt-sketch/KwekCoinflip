package xyz.kweknation.bounty;

import java.util.Locale;
import java.util.OptionalLong;

public final class MoneyUtil {
    private MoneyUtil() {}

    /** Parses 5000, 250k, 1.5m, 2b. Returns empty if invalid. */
    public static OptionalLong parse(String input) {
        if (input == null) return OptionalLong.empty();
        String s = input.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("_", "");
        if (s.isEmpty()) return OptionalLong.empty();

        double mult = 1;
        char last = s.charAt(s.length() - 1);
        if (last == 'k') mult = 1_000;
        else if (last == 'm') mult = 1_000_000;
        else if (last == 'b') mult = 1_000_000_000;
        if (mult != 1) s = s.substring(0, s.length() - 1);

        if (!s.matches("[0-9]+(\\.[0-9]+)?")) return OptionalLong.empty();
        try {
            double v = Double.parseDouble(s) * mult;
            if (Double.isNaN(v) || Double.isInfinite(v) || v < 1 || v > 1e15) return OptionalLong.empty();
            return OptionalLong.of((long) Math.floor(v));
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }

    /** 250000 -> 250k, 1500000 -> 1.5M */
    public static String compact(long v) {
        if (v >= 1_000_000_000L) return trim(v / 1e9) + "B";
        if (v >= 1_000_000L) return trim(v / 1e6) + "M";
        if (v >= 1_000L) return trim(v / 1e3) + "k";
        return Long.toString(v);
    }

    private static String trim(double d) {
        String s = String.format(Locale.US, "%.2f", d);
        s = s.replaceAll("0+$", "");
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        return s;
    }
}
