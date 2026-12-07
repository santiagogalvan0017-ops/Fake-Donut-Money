package com.player.fakemoney;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

/** The fake economy. Nothing in here ever touches the network. */
public final class FakeEconomy {
    /** Floating HUD popup created when a fake payment is sent. */
    public record Popup(String text, long createdMs) {}

    public static final List<Popup> POPUPS = new ArrayList<>();
    public static final long POPUP_LIFETIME_MS = 3500L;

    private FakeEconomy() {}

    public static String ownName() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) return mc.player.getName().getString();
        return FakeConfig.get().fallbackName;
    }

    /** Adds a line to the local chat window only. */
    public static void chat(Text text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.inGameHud != null) {
            mc.inGameHud.getChatHud().addMessage(text);
        }
    }

    public static void error(String msg) {
        chat(Text.literal(msg).formatted(Formatting.RED));
    }

    public static void info(String msg) {
        chat(Text.literal(msg).formatted(Formatting.GRAY));
    }

    /** /bal */
    public static void balance() {
        long money = FakeConfig.get().money;
        chat(Text.literal("Balance: ").formatted(Formatting.GRAY)
                .append(Text.literal("$" + Money.comma(money)).formatted(Formatting.GREEN))
                .append(Text.literal(" (" + Money.dollars(money) + ")").formatted(Formatting.DARK_GRAY)));
    }

    /**
     * /pay &lt;player&gt; &lt;amount&gt;. 2% tax is charged on top of the amount.
     * Returns true if the fake payment went through.
     */
    public static boolean pay(String target, String amountText) {
        FakeConfig cfg = FakeConfig.get();
        OptionalLong parsed = Money.parse(amountText);
        if (parsed.isEmpty() || parsed.getAsLong() <= 0) {
            error("Invalid amount: " + amountText + "  (examples: 1500, 2k, 2.5M, 1B)");
            return false;
        }
        long amount = parsed.getAsLong();
        long tax = amount / 50L; // 2%
        long total;
        try {
            total = Math.addExact(amount, tax);
        } catch (ArithmeticException e) {
            error("That amount is too large.");
            return false;
        }
        if (total > cfg.money) {
            error("You don't have enough money! You need $" + Money.comma(total)
                    + " (" + Money.dollars(amount) + " + " + Money.dollars(tax) + " tax).");
            return false;
        }

        cfg.money -= total;
        FakeConfig.save();

        // Sender-side message (style from the request: "You paid PlayerName $2M (+$40K tax)")
        chat(Text.literal("You paid ").formatted(Formatting.GREEN)
                .append(Text.literal(target).formatted(Formatting.YELLOW))
                .append(Text.literal(" " + Money.dollars(amount)).formatted(Formatting.GREEN))
                .append(Text.literal(" (+" + Money.dollars(tax) + " tax)").formatted(Formatting.RED)));

        // Visual "their balance went up" confirmation. Purely local; the other player sees nothing.
        chat(Text.literal(target).formatted(Formatting.YELLOW)
                .append(Text.literal(" received ").formatted(Formatting.GRAY))
                .append(Text.literal(Money.dollars(amount)).formatted(Formatting.GREEN)));

        POPUPS.add(new Popup("+" + Money.dollars(amount) + " \u00BB " + target, System.currentTimeMillis()));
        playPaymentSound();
        return true;
    }

    private static void playPaymentSound() {
        MinecraftClient mc = MinecraftClient.getInstance();
        // master(sound, pitch, volume)
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.3f, 1.0f));
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.6f, 0.35f));
    }
}
