package com.player.fakemoney;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parsing and formatting of money amounts (K / M / B / T and comma formatting). */
public final class Money {
    private static final Pattern AMOUNT =
            Pattern.compile("^\\$?([0-9][0-9,]*(?:\\.[0-9]+)?|\\.[0-9]+)([kmbt]?)$", Pattern.CASE_INSENSITIVE);
    private static final String[] SUFFIXES = {"K", "M", "B", "T"};

    private Money() {}

    /** Parses "2M", "1.5k", "$3,000", "1b", "250000". Returns empty if invalid or too large. */
    public static OptionalLong parse(String input) {
        if (input == null) return OptionalLong.empty();
        Matcher m = AMOUNT.matcher(input.trim().replace("_", ""));
        if (!m.matches()) return OptionalLong.empty();
        try {
            BigDecimal value = new BigDecimal(m.group(1).replace(",", ""));
            value = value.multiply(multiplier(m.group(2)));
            return OptionalLong.of(value.setScale(0, RoundingMode.DOWN).longValueExact());
        } catch (ArithmeticException | NumberFormatException e) {
            return OptionalLong.empty();
        }
    }

    private static BigDecimal multiplier(String suffix) {
        return switch (suffix.toLowerCase(Locale.ROOT)) {
            case "k" -> BigDecimal.valueOf(1_000L);
            case "m" -> BigDecimal.valueOf(1_000_000L);
            case "b" -> BigDecimal.valueOf(1_000_000_000L);
            case "t" -> BigDecimal.valueOf(1_000_000_000_000L);
            default -> BigDecimal.ONE;
        };
    }

    /** 2000000 -> "2M", 40000 -> "40K", 1500000000 -> "1.5B". */
    public static String abbreviate(long n) {
        if (n < 1000) return Long.toString(n);
        double d = n;
        int idx = -1;
        while (d >= 1000 && idx < SUFFIXES.length - 1) {
            d /= 1000.0;
            idx++;
        }
        String num = BigDecimal.valueOf(d).setScale(2, RoundingMode.DOWN).stripTrailingZeros().toPlainString();
        return num + SUFFIXES[idx];
    }

    /** 1234567 -> "1,234,567". */
    public static String comma(long n) {
        return String.format(Locale.US, "%,d", n);
    }

    /** 2000000 -> "$2M". */
    public static String dollars(long n) {
        return "$" + abbreviate(n);
    }
}
