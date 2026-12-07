package com.player.fakemoney;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Entry point. Everything in this mod is client-side and visual only. */
public class FakeMoneyClient implements ClientModInitializer {
    public static final String MOD_ID = "fakemoney";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Screens requested from commands are opened on the next tick (after the chat screen closes). */
    public enum Pending { NONE, GUI, LEADERBOARD }
    public static volatile Pending pending = Pending.NONE;

    private static KeyBinding openGuiKey;
    private int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        FakeConfig.load();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fakemoney.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of(MOD_ID, "main"))));

        FakeCommands.register();
        HudRenderer.register();
        ChatRewriter.register();

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> FakeConfig.save());

        LOGGER.info("Fake Donut Money loaded (client-side only, nothing is sent to the server).");
    }

    private void onTick(MinecraftClient mc) {
        while (openGuiKey.wasPressed()) {
            if (mc.currentScreen == null && mc.player != null) {
                mc.setScreen(new FakeMoneyScreen());
            }
        }

        if (pending != Pending.NONE && mc.currentScreen == null) {
            Pending p = pending;
            pending = Pending.NONE;
            mc.setScreen(p == Pending.GUI ? new FakeMoneyScreen() : new LeaderboardScreen(null));
        }

        // Fake playtime keeps counting up while you are in a world.
        tickCounter++;
        if (tickCounter % 20 == 0 && mc.player != null && FakeConfig.get().playtimeTicks) {
            FakeConfig.get().playtimeSeconds++;
        }
        if (tickCounter % 1200 == 0) {
            FakeConfig.save();
        }
    }
}
