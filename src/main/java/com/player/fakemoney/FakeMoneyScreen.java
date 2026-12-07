package com.player.fakemoney;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.OptionalLong;

/** Main GUI (Right Shift): edit fake stats, pick a rank, toggle displays, send fake payments. */
public class FakeMoneyScreen extends Screen {
    private static final int MONEY = 0, SHARDS = 1, PLAYTIME = 2, KILLS = 3, DEATHS = 4, PAY_NAME = 5, PAY_AMOUNT = 6;

    private final String[] saved = new String[7]; // keeps typed text if the window is resized
    private TextFieldWidget fMoney, fShards, fPlaytime, fKills, fDeaths;
    private ButtonWidget bRank, bHud, bScoreboard, bLeaderboard;
    private Text status = Text.empty();
    private int top;

    public FakeMoneyScreen() {
        super(Text.literal("Fake Donut Money"));
        loadSavedFromConfig();
        saved[PAY_NAME] = "";
        saved[PAY_AMOUNT] = "";
    }

    private void loadSavedFromConfig() {
        FakeConfig c = FakeConfig.get();
        saved[MONEY] = Money.comma(c.money);
        saved[SHARDS] = Money.comma(c.shards);
        saved[PLAYTIME] = Playtime.format(c.playtimeSeconds);
        saved[KILLS] = Money.comma(c.kills);
        saved[DEATHS] = Money.comma(c.deaths);
    }

    private TextFieldWidget field(int idx, int x, int y, int w) {
        TextFieldWidget f = new TextFieldWidget(this.textRenderer, x, y, w, 20, Text.empty());
        f.setMaxLength(48);
        f.setText(saved[idx]);
        f.setChangedListener(s -> saved[idx] = s);
        return addDrawableChild(f);
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        top = Math.max(24, (this.height - 210) / 2);
        int lx = cx - 160;       // left column x
        int fx = lx + 58;        // left column field x
        int rx = cx + 10;        // right column x
        int rw = 150;

        fMoney = field(MONEY, fx, top, 100);
        fShards = field(SHARDS, fx, top + 24, 100);
        fPlaytime = field(PLAYTIME, fx, top + 48, 100);
        fKills = field(KILLS, fx, top + 72, 100);
        fDeaths = field(DEATHS, fx, top + 96, 100);

        addDrawableChild(ButtonWidget.builder(Text.literal("Apply values"), b -> apply())
                .dimensions(lx, top + 120, 158, 20).build());

        bRank = addDrawableChild(ButtonWidget.builder(rankLabel(), b -> {
            FakeConfig.get().rank = Ranks.next(FakeConfig.get().rank);
            FakeConfig.save();
            b.setMessage(rankLabel());
        }).dimensions(rx, top, rw, 20).build());

        bHud = addDrawableChild(ButtonWidget.builder(toggleLabel("HUD popups", FakeConfig.get().hudEnabled), b -> {
            FakeConfig.get().hudEnabled = !FakeConfig.get().hudEnabled;
            FakeConfig.save();
            b.setMessage(toggleLabel("HUD popups", FakeConfig.get().hudEnabled));
        }).dimensions(rx, top + 24, rw, 20).build());

        bScoreboard = addDrawableChild(ButtonWidget.builder(toggleLabel("Scoreboard", FakeConfig.get().scoreboardEnabled), b -> {
            FakeConfig.get().scoreboardEnabled = !FakeConfig.get().scoreboardEnabled;
            FakeConfig.save();
            b.setMessage(toggleLabel("Scoreboard", FakeConfig.get().scoreboardEnabled));
        }).dimensions(rx, top + 48, rw, 20).build());

        bLeaderboard = addDrawableChild(ButtonWidget.builder(toggleLabel("Leaderboard panel", FakeConfig.get().leaderboardEnabled), b -> {
            FakeConfig.get().leaderboardEnabled = !FakeConfig.get().leaderboardEnabled;
            FakeConfig.save();
            b.setMessage(toggleLabel("Leaderboard panel", FakeConfig.get().leaderboardEnabled));
        }).dimensions(rx, top + 72, rw, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Open leaderboard"), b ->
                this.client.setScreen(new LeaderboardScreen(this)))
                .dimensions(rx, top + 96, rw, 20).build());

        // Fake payment row
        int py = top + 156;
        field(PAY_NAME, cx - 160, py, 105);
        field(PAY_AMOUNT, cx - 50, py, 105);
        addDrawableChild(ButtonWidget.builder(Text.literal("Send fake pay"), b -> sendPay())
                .dimensions(cx + 60, py, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(cx - 60, top + 184, 120, 20).build());
    }

    private Text rankLabel() {
        return Text.literal("Rank: ").append(Ranks.isNone(FakeConfig.get().rank)
                ? Text.literal("None")
                : Ranks.prefix(FakeConfig.get().rank));
    }

    private static Text toggleLabel(String name, boolean on) {
        return Text.literal(name + ": ").append(on
                ? Text.literal("ON").formatted(Formatting.GREEN)
                : Text.literal("OFF").formatted(Formatting.RED));
    }

    /** Reads the five stat fields into the config. */
    private boolean apply() {
        FakeConfig c = FakeConfig.get();
        StringBuilder bad = new StringBuilder();

        OptionalLong v = Money.parse(saved[MONEY]);
        if (v.isPresent()) c.money = v.getAsLong(); else bad.append("money ");
        v = Money.parse(saved[SHARDS]);
        if (v.isPresent()) c.shards = v.getAsLong(); else bad.append("shards ");
        v = Playtime.parse(saved[PLAYTIME]);
        if (v.isPresent()) c.playtimeSeconds = v.getAsLong(); else bad.append("playtime ");
        v = Money.parse(saved[KILLS]);
        if (v.isPresent()) c.kills = v.getAsLong(); else bad.append("kills ");
        v = Money.parse(saved[DEATHS]);
        if (v.isPresent()) c.deaths = v.getAsLong(); else bad.append("deaths ");

        FakeConfig.save();
        refreshFields();
        if (bad.length() == 0) {
            status = Text.literal("Saved.").formatted(Formatting.GREEN);
            return true;
        }
        status = Text.literal("Invalid: " + bad.toString().trim()).formatted(Formatting.RED);
        return false;
    }

    private void sendPay() {
        if (!apply()) return;
        String name = saved[PAY_NAME].trim();
        if (name.isEmpty()) {
            status = Text.literal("Enter a player name.").formatted(Formatting.RED);
            return;
        }
        boolean ok = FakeEconomy.pay(name, saved[PAY_AMOUNT].trim());
        refreshFields();
        status = ok
                ? Text.literal("Fake payment sent (see chat).").formatted(Formatting.GREEN)
                : Text.literal("Payment failed (see chat).").formatted(Formatting.RED);
    }

    /** Re-writes the stat fields from the config so they show normalized values. */
    private void refreshFields() {
        loadSavedFromConfig();
        fMoney.setText(saved[MONEY]);
        fShards.setText(saved[SHARDS]);
        fPlaytime.setText(saved[PLAYTIME]);
        fKills.setText(saved[KILLS]);
        fDeaths.setText(saved[DEATHS]);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int lx = cx - 160;
        ctx.drawText(this.textRenderer, this.title, cx - this.textRenderer.getWidth(this.title) / 2, top - 14, 0xFFFFFFFF, true);
        ctx.drawText(this.textRenderer, "Money", lx, top + 6, 0xFFAAAAAA, false);
        ctx.drawText(this.textRenderer, "Shards", lx, top + 30, 0xFFAAAAAA, false);
        ctx.drawText(this.textRenderer, "Playtime", lx, top + 54, 0xFFAAAAAA, false);
        ctx.drawText(this.textRenderer, "Kills", lx, top + 78, 0xFFAAAAAA, false);
        ctx.drawText(this.textRenderer, "Deaths", lx, top + 102, 0xFFAAAAAA, false);
        ctx.drawText(this.textRenderer, "Fake pay: player", cx - 160, top + 145, 0xFFAAAAAA, false);
        ctx.drawText(this.textRenderer, "amount (2% tax)", cx - 50, top + 145, 0xFFAAAAAA, false);
        ctx.drawText(this.textRenderer, status, cx - this.textRenderer.getWidth(status) / 2, top + 210, 0xFFFFFFFF, true);
    }

    @Override
    public void close() {
        FakeConfig.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
