package com.player.fakemoney;

import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses and formats playtime like "49d 9h". */
public final class Playtime {
    private static final Pattern TOKEN = Pattern.compile("(\\d+)\\s*([dhms])", Pattern.CASE_INSENSITIVE);

    private Playtime() {}

    /** "49d 9h", "3h 20m", "90m", or a bare number (treated as hours). Returns seconds. */
    public static OptionalLong parse(String input) {
        if (input == null) return OptionalLong.empty();
        String t = input.trim();
        try {
            Matcher m = TOKEN.matcher(t);
            long total = 0;
            boolean any = false;
            while (m.find()) {
                any = true;
                long n = Long.parseLong(m.group(1));
                switch (Character.toLowerCase(m.group(2).charAt(0))) {
                    case 'd' -> total += n * 86400L;
                    case 'h' -> total += n * 3600L;
                    case 'm' -> total += n * 60L;
                    default -> total += n;
                }
            }
            if (any) return OptionalLong.of(total);
            if (t.matches("\\d+")) return OptionalLong.of(Long.parseLong(t) * 3600L);
        } catch (NumberFormatException ignored) {
            // fall through
        }
        return OptionalLong.empty();
    }

    /** Seconds -> "49d 9h" / "9h 12m" / "12m". */
    public static String format(long seconds) {
        long d = seconds / 86400L;
        long h = (seconds % 86400L) / 3600L;
        long m = (seconds % 3600L) / 60L;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        return m + "m";
    }
}
