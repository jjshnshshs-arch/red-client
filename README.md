# Red Client (Fabric, Minecraft 1.21.11)

Client-side utility mod. Press **Right Shift** in a world to open the menu.
The title screen shows "RED CLIENT" above the Singleplayer / Multiplayer buttons.

Menu controls: left click toggles a module, right click steps its setting (Range, Speed...), Right Shift or Esc closes.
Settings and on/off states are saved to `config/redclient.properties` (Movement modules always start off).

## Build

Needs JDK 21.

Easiest route: generate the official template for 1.21.11 at https://fabricmc.net/develop/template,
then copy this project's `src/`, `build.gradle`, `gradle.properties` and `settings.gradle` over it
(this gives you the Gradle wrapper). Then:

    ./gradlew build        (Windows: gradlew.bat build)

The jar ends up in `build/libs/redclient-1.0.0.jar`. Put it in `.minecraft/mods/` together with Fabric API.
If Gradle says a version in `gradle.properties` doesn't exist, copy the current numbers from fabricmc.net/develop.

## Modules (46)

**Movement**: Freelook, Freecam, Sprint, AutoWalk, Speed, Flight, Glide, Bhop, HighJump, Spider, FastPlace, FastXP, Sneak
**Base Find**: BaseFinder, BaseTracers, ChunkScore, BaseLogger, SpawnerFinder, BedFinder, BeaconFinder, SignFinder, FurnaceFinder, HopperFinder, PlayerTracker
**ESP**: ChestESP, EnderChestESP, ShulkerESP, BarrelESP, StorageESP, PlayerESP, MobESP, ItemESP, ItemFrameESP, Tracers, NameTags, PlayerGlow
**UI**: Watermark, Coordinates, FPS, Speedometer, Clock, ModuleList, ArmorHUD, Radar, Fullbright, Zoom (hold C)

## How it works

* ESP is drawn as a 2D box overlay by projecting positions to the screen (see `View.java`), so it never touches Minecraft's 3D rendering.
* Base Find scans block entities in loaded chunks only. It cannot see anything outside your render distance.
  Chests, barrels, shulkers, beds, furnaces, hoppers, brewing stands, enchanting tables and beacons add to a chunk's score;
  neighbouring scored chunks merge into one base. Villages and strongholds also score, so raise MinScore if you get false hits.
* BaseLogger writes found bases to `.minecraft/redclient/bases.txt`.
* FastXP removes the use delay while you hold an XP bottle, so Mending armor repairs much faster.

## Heads up

* Flight, Speed, Spider, etc. will get you flagged or kicked by an anticheat plugin. Fine on a vanilla server your friends know about.
* Written against Yarn mappings for 1.21.11 and not compiled by the author. If the build shows errors, paste them to Claude to get them fixed.
