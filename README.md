# Reaper UI (RU) - Minecraft 1.21.11, Fabric

A PvP HUD mod. Client only.

## What it does
- RU tag with fps and ping (top left)
- Target HUD (top middle): name, health, distance. Shows for 10 seconds after you hit someone.
- Armour durability for all four pieces
- Totem icon with the count under it (x1, x3 ...)
- Fog haze (a screen tint, not real world fog)
- Press 0 to open the menu: toggle each piece and drag it where you want it.
  Press 0 again or Esc to close. Layout is saved to config/reaperui.properties.

## Not in this version
- China hat (needs 3D world rendering)
- Potion list

## Build it
1. Install JDK 21.
2. In this folder run:
   - Windows: gradlew.bat build
   - Mac/Linux: ./gradlew build
3. Your mod is build/libs/reaper-ui-1.0.0.jar (not the -sources one).

## Install it
1. Install Fabric Loader for Minecraft 1.21.11.
2. Put reaper-ui-1.0.0.jar AND Fabric API (for 1.21.11) in your mods folder.

This code was checked against Fabric's 1.21.11 source but not run in the game.
If the build shows errors, send them to Claude and it will fix them.
