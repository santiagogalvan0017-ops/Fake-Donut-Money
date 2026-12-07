package com.player.fakemoney;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** All persistent fake values. Saved to .minecraft/config/fakemoney.json. */
public class FakeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fakemoney.json");
    private static FakeConfig instance = new FakeConfig();

    // ---- fake stats ----
    public long money = 2_500_000L;
    public long shards = 12_345L;
    public long kills = 150L;
    public long deaths = 42L;
    public long playtimeSeconds = 49L * 86400L + 9L * 3600L; // 49d 9h
    public boolean playtimeTicks = true; // keep counting up while you play

    // ---- rank: "none", "media", "moderator", ... or any custom text ----
    public String rank = "media";

    // ---- toggles ----
    public boolean hudEnabled = true;          // payment popups on the HUD
    public boolean scoreboardEnabled = true;   // fake sidebar replaces the real one
    public boolean leaderboardEnabled = false; // small leaderboard panel on the HUD

    // ---- cosmetics ----
    public String scoreboardTitle = "DonutSMP";
    public String scoreboardFooter = "donutsmp.net";
    public String fallbackName = "Player";

    public static FakeConfig get() {
        return instance;
    }

    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) {
                FakeConfig loaded = GSON.fromJson(r, FakeConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } catch (Exception e) {
                FakeMoneyClient.LOGGER.warn("Could not read fakemoney.json, using defaults", e);
            }
        }
        instance.sanitize();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                GSON.toJson(instance, w);
            }
        } catch (IOException e) {
            FakeMoneyClient.LOGGER.warn("Could not save fakemoney.json", e);
        }
    }

    private void sanitize() {
        money = Math.max(0, money);
        shards = Math.max(0, shards);
        kills = Math.max(0, kills);
        deaths = Math.max(0, deaths);
        playtimeSeconds = Math.max(0, playtimeSeconds);
        if (rank == null) rank = "none";
        if (scoreboardTitle == null) scoreboardTitle = "DonutSMP";
        if (scoreboardFooter == null) scoreboardFooter = "";
        if (fallbackName == null || fallbackName.isBlank()) fallbackName = "Player";
    }
}
