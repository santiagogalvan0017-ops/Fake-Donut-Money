FAKE DONUT MONEY  (Fabric, Minecraft 1.21.11)   -- SOURCE PROJECT, NOT COMPILED OR TESTED IN-GAME

BUILD (needs JDK 21 and Gradle 9.x installed, internet access):
  1. Open a terminal in this folder.
  2. Run:  gradle build
  3. Your mod is build/libs/fakemoney-1.0.0.jar  (NOT the -sources or -dev jar)
  4. Put it in .minecraft/mods together with Fabric API, launch 1.21.11 with Fabric.

If Gradle complains a version doesn't exist, open https://fabricmc.net/develop/ , choose 1.21.11,
and copy the yarn_mappings / loader_version / loom_version / fabric_version into gradle.properties.

USING IT
  Right Shift ........ open the GUI
  /bal, /balance ..... fake balance (local only)
  /pay <player> <amt>  fake payment, 2% tax, accepts 2k / 2.5M / 1B / 1,000,000
  /fakemoney (or /fm) . GUI. Subcommands: money|shards|kills|deaths <n>, playtime <49d 9h>,
                        rank <name|none>, leaderboard, toggle hud|scoreboard|leaderboard
  Config file: .minecraft/config/fakemoney.json

While this mod is loaded, /pay, /bal and /balance are NEVER sent to the server (even malformed ones).
