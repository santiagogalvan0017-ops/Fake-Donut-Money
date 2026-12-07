package com.player.fakemoney;

import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** Fake leaderboard content: you at #1 with your rank prefix, followed by made-up filler players. */
public final class LeaderboardData {
    public record Entry(Text name, String value) {}

    public static final String[] CATEGORIES = {"Money", "Shards", "Kills", "Playtime"};

    private static final String[] FILLER = {
            "CreeperKing", "NetherNomad", "ObsidianOwl", "RedstoneRex", "AxolotlFan",
            "PixelPilot", "GolemGuard", "ShulkerSam", "DeepslateDan"
    };

    private LeaderboardData() {}

    public static long myValue(int category) {
        FakeConfig c = FakeConfig.get();
        return switch (category) {
            case 0 -> c.money;
            case 1 -> c.shards;
            case 2 -> c.kills;
            default -> c.playtimeSeconds;
        };
    }

    public static String format(int category, long v) {
        return switch (category) {
            case 0 -> Money.dollars(v);
            case 1, 2 -> Money.comma(v);
            default -> Playtime.format(v);
        };
    }

    public static List<Entry> top(int category, int count) {
        List<Entry> list = new ArrayList<>();
        long mine = myValue(category);
        Text me = Text.empty()
                .append(Ranks.prefix(FakeConfig.get().rank))
                .append(Text.literal(Ranks.isNone(FakeConfig.get().rank) ? "" : " "))
                .append(Text.literal(FakeEconomy.ownName()).formatted(Formatting.WHITE));
        list.add(new Entry(me, format(category, mine)));
        for (int i = 0; i < count - 1 && i < FILLER.length; i++) {
            long v = (long) (mine * (0.93 - 0.11 * i));
            list.add(new Entry(Text.literal(FILLER[i]).formatted(Formatting.GRAY), format(category, Math.max(0, v))));
        }
        return list;
    }
}
