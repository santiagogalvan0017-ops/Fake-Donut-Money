package com.player.fakemoney;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.message.MessageType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows your fake rank on your own chat messages (client-side only).
 *
 * When the server echoes one of YOUR chat messages back, the original is dropped and replaced with
 * a local copy that has the fake rank prefix. Other players still see your real rank.
 * No mixins: uses Fabric's receive-message events.
 *
 * Because every server formats chat differently, the match is a best-effort guess:
 * "<anything short> YourName: message" (or "YourName » message").
 */
public final class ChatRewriter {
    private ChatRewriter() {}

    public static void register() {
        // System/game messages (how many plugin-formatted servers send chat)
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !rewriteGame(message));
        // Regular signed player chat
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, receivedAt) -> !rewriteChat(message, params));
    }

    private static boolean rewriteGame(Text message) {
        FakeConfig cfg = FakeConfig.get();
        if (Ranks.isNone(cfg.rank)) return false;
        String own = FakeEconomy.ownName();
        Pattern p = Pattern.compile("^([^:]{0,30}?)\\b" + Pattern.quote(own) + "\\b>?\\s*[:\u00BB]\\s*(.+)$", Pattern.DOTALL);
        Matcher m = p.matcher(message.getString());
        if (!m.matches()) return false;
        show(own, m.group(2));
        return true;
    }

    private static boolean rewriteChat(Text message, MessageType.Parameters params) {
        FakeConfig cfg = FakeConfig.get();
        if (Ranks.isNone(cfg.rank)) return false;
        String own = FakeEconomy.ownName();
        if (!params.name().getString().contains(own)) return false;
        show(own, message.getString());
        return true;
    }

    private static void show(String name, String body) {
        Text line = Text.empty()
                .append(Ranks.prefix(FakeConfig.get().rank))
                .append(Text.literal(" "))
                .append(Text.literal(name).formatted(Formatting.WHITE))
                .append(Text.literal(": ").formatted(Formatting.GRAY))
                .append(Text.literal(body).formatted(Formatting.WHITE));
        FakeEconomy.chat(line);
    }
}
