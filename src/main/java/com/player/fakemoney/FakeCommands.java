package com.player.fakemoney;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.BiConsumer;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 * Client-side commands. Fabric runs client commands locally and does not send them to the server.
 *
 * Two layers protect the real DonutSMP economy:
 *  1. /pay, /bal and /balance are registered as client commands (handled locally).
 *  2. A send-message safety net below catches any /pay, /bal, /balance that would still be sent
 *     (for example a malformed /pay) and handles it locally instead.
 */
public final class FakeCommands {
    /** Commands that must never reach the server while this mod is loaded. */
    private static final Set<String> GUARDED = Set.of("pay", "bal", "balance");

    private FakeCommands() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("bal").executes(ctx -> {
                FakeEconomy.balance();
                return 1;
            }));
            dispatcher.register(literal("balance").executes(ctx -> {
                FakeEconomy.balance();
                return 1;
            }));

            // /pay <player> <amount>  -- every branch has an executor so it is never "unknown" and never forwarded
            dispatcher.register(literal("pay")
                    .executes(ctx -> usage())
                    .then(argument("player", StringArgumentType.word())
                            .suggests((ctx, builder) -> CommandSource.suggestMatching(onlinePlayerNames(), builder))
                            .executes(ctx -> usage())
                            .then(argument("amount", StringArgumentType.greedyString())
                                    .executes(ctx -> {
                                        String player = StringArgumentType.getString(ctx, "player");
                                        String amount = StringArgumentType.getString(ctx, "amount").trim();
                                        FakeEconomy.pay(player, amount);
                                        return 1;
                                    }))));

            LiteralCommandNode<FabricClientCommandSource> main = dispatcher.register(buildMainCommand("fakemoney"));
            dispatcher.register(literal("fm").executes(ctx -> {
                FakeMoneyClient.pending = FakeMoneyClient.Pending.GUI;
                return 1;
            }).redirect(main));
        });

        // Safety net (layer 2).
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if (handleRaw(command)) {
                return false; // cancel: do NOT send to the server
            }
            return true;
        });
    }

    /** Handles a raw command string (without the slash). Returns true if it was one of the guarded commands. */
    public static boolean handleRaw(String raw) {
        String[] t = raw.trim().split("\\s+");
        if (t.length == 0) return false;
        String cmd = t[0].toLowerCase(Locale.ROOT);
        if (!GUARDED.contains(cmd)) return false;
        if (cmd.equals("pay")) {
            if (t.length != 3) {
                usage();
            } else {
                FakeEconomy.pay(t[1], t[2]);
            }
        } else {
            FakeEconomy.balance();
        }
        return true;
    }

    private static int usage() {
        FakeEconomy.chat(Text.literal("Usage: /pay <player> <amount>  (e.g. /pay Steve 2M)").formatted(Formatting.RED));
        return 0;
    }

    private static Collection<String> onlinePlayerNames() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler() != null) {
            return mc.getNetworkHandler().getCommandSource().getPlayerNames();
        }
        return List.of();
    }

    /** /fakemoney ... settings command (alias /fm). */
    private static LiteralArgumentBuilder<FabricClientCommandSource> buildMainCommand(String name) {
        return literal(name)
                .executes(ctx -> {
                    FakeMoneyClient.pending = FakeMoneyClient.Pending.GUI;
                    return 1;
                })
                .then(literal("gui").executes(ctx -> {
                    FakeMoneyClient.pending = FakeMoneyClient.Pending.GUI;
                    return 1;
                }))
                .then(literal("leaderboard").executes(ctx -> {
                    FakeMoneyClient.pending = FakeMoneyClient.Pending.LEADERBOARD;
                    return 1;
                }))
                .then(numeric("money", (c, v) -> c.money = v))
                .then(numeric("shards", (c, v) -> c.shards = v))
                .then(numeric("kills", (c, v) -> c.kills = v))
                .then(numeric("deaths", (c, v) -> c.deaths = v))
                .then(literal("playtime").then(argument("value", StringArgumentType.greedyString()).executes(ctx -> {
                    String s = StringArgumentType.getString(ctx, "value");
                    OptionalLong v = Playtime.parse(s);
                    if (v.isEmpty()) {
                        FakeEconomy.error("Invalid playtime: " + s + "  (example: 49d 9h)");
                        return 0;
                    }
                    FakeConfig.get().playtimeSeconds = v.getAsLong();
                    FakeConfig.save();
                    FakeEconomy.info("Playtime set to " + Playtime.format(v.getAsLong()) + ".");
                    return 1;
                })))
                .then(literal("rank").then(argument("rank", StringArgumentType.greedyString()).executes(ctx -> {
                    String r = StringArgumentType.getString(ctx, "rank").trim();
                    FakeConfig.get().rank = r.toLowerCase(Locale.ROOT).equals("none") ? "none" : r;
                    FakeConfig.save();
                    FakeEconomy.info("Rank set to " + Ranks.displayName(FakeConfig.get().rank) + ".");
                    return 1;
                })))
                .then(literal("toggle")
                        .then(literal("hud").executes(ctx -> toggle("HUD popups", () -> FakeConfig.get().hudEnabled = !FakeConfig.get().hudEnabled)))
                        .then(literal("scoreboard").executes(ctx -> toggle("Scoreboard", () -> FakeConfig.get().scoreboardEnabled = !FakeConfig.get().scoreboardEnabled)))
                        .then(literal("leaderboard").executes(ctx -> toggle("Leaderboard panel", () -> FakeConfig.get().leaderboardEnabled = !FakeConfig.get().leaderboardEnabled))));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> numeric(String name, BiConsumer<FakeConfig, Long> setter) {
        return literal(name).then(argument("value", StringArgumentType.greedyString()).executes(ctx -> {
            String s = StringArgumentType.getString(ctx, "value");
            OptionalLong v = Money.parse(s);
            if (v.isEmpty()) {
                FakeEconomy.error("Invalid number: " + s);
                return 0;
            }
            setter.accept(FakeConfig.get(), v.getAsLong());
            FakeConfig.save();
            FakeEconomy.info(name + " updated.");
            return 1;
        }));
    }

    private static int toggle(String label, java.util.function.BooleanSupplier flip) {
        boolean now = flip.getAsBoolean();
        FakeConfig.save();
        FakeEconomy.info(label + ": " + (now ? "ON" : "OFF"));
        return 1;
    }
}
