package com.player.fakemoney;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Fake leaderboard: you at #1 with your rank prefix. Purely visual. */
public class LeaderboardScreen extends Screen {
    private final Screen parent;
    private int category = 0;

    public LeaderboardScreen(Screen parent) {
        super(Text.literal("Leaderboard"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int bw = 70;
        for (int i = 0; i < LeaderboardData.CATEGORIES.length; i++) {
            final int idx = i;
            addDrawableChild(ButtonWidget.builder(Text.literal(LeaderboardData.CATEGORIES[i]), b -> category = idx)
                    .dimensions(cx - 2 * bw - 6 + i * (bw + 4), 24, bw, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close())
                .dimensions(cx - 50, this.height - 30, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = this.width / 2;
        Text heading = Text.literal("Top " + LeaderboardData.CATEGORIES[category]).formatted(Formatting.GOLD, Formatting.BOLD);
        ctx.drawText(this.textRenderer, heading, cx - this.textRenderer.getWidth(heading) / 2, 10, 0xFFFFFFFF, true);

        List<LeaderboardData.Entry> entries = LeaderboardData.top(category, 10);
        int left = cx - 130, right = cx + 130, y = 54;
        ctx.fill(left - 6, y - 4, right + 6, y + entries.size() * 14 + 2, 0x80000000);
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardData.Entry e = entries.get(i);
            int ry = y + i * 14;
            ctx.drawText(this.textRenderer, Text.literal("#" + (i + 1)).formatted(Formatting.GRAY), left, ry, 0xFFFFFFFF, false);
            ctx.drawText(this.textRenderer, e.name(), left + 26, ry, 0xFFFFFFFF, false);
            ctx.drawText(this.textRenderer, e.value(), right - this.textRenderer.getWidth(e.value()), ry, 0xFF55FF55, false);
        }
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
