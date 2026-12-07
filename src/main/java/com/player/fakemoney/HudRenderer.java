package com.player.fakemoney;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Fake sidebar scoreboard, payment popups and the small leaderboard panel. */
public final class HudRenderer {
    private HudRenderer() {}

    public static void register() {
        // Replace the vanilla/server sidebar with ours when enabled; otherwise draw the original.
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> (ctx, tickCounter) -> {
            if (FakeConfig.get().scoreboardEnabled) {
                drawSidebar(ctx);
            } else {
                original.render(ctx, tickCounter);
            }
        });

        HudElementRegistry.addLast(Identifier.of(FakeMoneyClient.MOD_ID, "overlay"), (ctx, tickCounter) -> {
            if (FakeConfig.get().leaderboardEnabled) drawLeaderboardPanel(ctx);
            if (FakeConfig.get().hudEnabled) drawPopups(ctx);
        });
    }

    private static void drawSidebar(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        TextRenderer tr = mc.textRenderer;
        FakeConfig c = FakeConfig.get();

        Text title = Text.literal(c.scoreboardTitle).formatted(Formatting.GOLD, Formatting.BOLD);
        List<Text> lines = new ArrayList<>();
        lines.add(Text.empty());
        lines.add(row("$ ", "Money ", Formatting.GREEN, "$" + Money.abbreviate(c.money)));
        lines.add(row("\u25C6 ", "Shards ", Formatting.LIGHT_PURPLE, Money.comma(c.shards)));
        lines.add(row("\u2694 ", "Kills ", Formatting.RED, Money.comma(c.kills)));
        lines.add(row("\u2620 ", "Deaths ", Formatting.DARK_RED, Money.comma(c.deaths)));
        lines.add(row("\u231A ", "Playtime ", Formatting.AQUA, Playtime.format(c.playtimeSeconds)));
        lines.add(Text.empty());
        if (!c.scoreboardFooter.isEmpty()) {
            lines.add(Text.literal(c.scoreboardFooter).formatted(Formatting.YELLOW));
        }

        int lineH = 9;
        int width = tr.getWidth(title);
        for (Text t : lines) width = Math.max(width, tr.getWidth(t));

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int total = lines.size() * lineH;
        int bottom = sh / 2 + total / 3;
        int top = bottom - total;
        int right = sw - 3;
        int left = right - width - 2;

        // Same layout as the vanilla sidebar: darker title strip, then the lines.
        ctx.fill(left - 2, top - lineH - 1, right, top - 1, 0x66000000);
        ctx.fill(left - 2, top - 1, right, bottom, 0x50000000);
        ctx.drawText(tr, title, left - 2 + (right - left + 2 - tr.getWidth(title)) / 2, top - lineH, 0xFFFFFFFF, false);
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawText(tr, lines.get(i), left, top + i * lineH, 0xFFFFFFFF, false);
        }
    }

    private static Text row(String symbol, String label, Formatting color, String value) {
        return Text.literal(symbol).formatted(color)
                .append(Text.literal(label).formatted(Formatting.WHITE))
                .append(Text.literal(value).formatted(color));
    }

    private static void drawPopups(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();
        FakeEconomy.POPUPS.removeIf(p -> now - p.createdMs() > FakeEconomy.POPUP_LIFETIME_MS);

        int cx = ctx.getScaledWindowWidth() / 2;
        int baseY = ctx.getScaledWindowHeight() / 2 - 40;
        int index = 0;
        for (FakeEconomy.Popup p : FakeEconomy.POPUPS) {
            float t = (now - p.createdMs()) / (float) FakeEconomy.POPUP_LIFETIME_MS; // 0..1
            int alpha = (int) (255 * Math.min(1f, (1f - t) * 2f));
            if (alpha < 8) continue;
            int y = baseY - (int) (t * 20) - index * 11;
            int color = (alpha << 24) | 0x55FF55;
            ctx.drawText(tr, p.text(), cx - tr.getWidth(p.text()) / 2, y, color, true);
            index++;
        }
    }

    private static void drawLeaderboardPanel(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        TextRenderer tr = mc.textRenderer;
        List<LeaderboardData.Entry> entries = LeaderboardData.top(0, 5);
        int x = 4, y = 4, lineH = 10, w = 130;
        ctx.fill(x - 2, y - 2, x + w, y + (entries.size() + 1) * lineH + 2, 0x66000000);
        ctx.drawText(tr, Text.literal("Top Money").formatted(Formatting.GOLD, Formatting.BOLD), x, y, 0xFFFFFFFF, false);
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardData.Entry e = entries.get(i);
            Text line = Text.literal("#" + (i + 1) + " ").formatted(Formatting.GRAY).append(e.name());
            ctx.drawText(tr, line, x, y + (i + 1) * lineH, 0xFFFFFFFF, false);
        }
    }
}
