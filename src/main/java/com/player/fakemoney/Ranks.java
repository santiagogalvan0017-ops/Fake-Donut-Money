package com.player.fakemoney;

import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.Locale;

/**
 * Rank definitions. Colors and symbols are my best guess at the DonutSMP look and are NOT verified;
 * edit this list to match what you see on the real server. Any other text typed as a rank is shown
 * as a gray [text] tag.
 */
public final class Ranks {
    public record Rank(String id, String label, Formatting color, String symbol) {}

    public static final List<Rank> ALL = List.of(
            new Rank("none", "None", Formatting.GRAY, ""),
            new Rank("media", "Media", Formatting.RED, "\u25B6"),
            new Rank("helper", "Helper", Formatting.AQUA, "\u271A"),
            new Rank("moderator", "Moderator", Formatting.GREEN, "\u2714"),
            new Rank("admin", "Admin", Formatting.DARK_RED, "\u2605"),
            new Rank("owner", "Owner", Formatting.GOLD, "\u265B"),
            new Rank("vip", "VIP", Formatting.YELLOW, "\u2726"),
            new Rank("mvp", "MVP", Formatting.LIGHT_PURPLE, "\u2726")
    );

    private Ranks() {}

    public static Rank find(String id) {
        if (id == null) return ALL.get(0);
        String key = id.toLowerCase(Locale.ROOT);
        for (Rank r : ALL) {
            if (r.id().equals(key)) return r;
        }
        return null;
    }

    public static boolean isNone(String id) {
        return id == null || id.isBlank() || id.equalsIgnoreCase("none");
    }

    /** The colored prefix shown in chat, e.g. "▶ Media". Empty text for no rank. */
    public static Text prefix(String id) {
        if (isNone(id)) return Text.empty();
        Rank r = find(id);
        if (r == null) {
            return Text.literal("[" + id + "]").formatted(Formatting.GRAY);
        }
        String s = r.symbol().isEmpty() ? r.label() : r.symbol() + " " + r.label();
        return Text.literal(s).formatted(r.color(), Formatting.BOLD);
    }

    /** Next known rank in the list (used by the GUI button). Unknown/custom ranks jump back to the start. */
    public static String next(String id) {
        Rank cur = find(id);
        int idx = cur == null ? -1 : ALL.indexOf(cur);
        return ALL.get((idx + 1) % ALL.size()).id();
    }

    public static String displayName(String id) {
        if (isNone(id)) return "None";
        Rank r = find(id);
        return r == null ? id : r.label();
    }
}
