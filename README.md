# Reaper UI (RU) - Minecraft 1.21.11, Fabric

A visual and HUD mod. Client only. Press 0 to open the menu (tabs: Render, Utility, Theme).

## Render
Fullbright, Crosshair, TargetEsp, ChinaHat (third person), JumpCircle, Trails, Snow,
HitBubbles, DamageParticles, Zoom (hold C), CustomFog (screen haze), ViewModel, SwingAnimation,
AspectRatio, ItemPhysic, PanelOutline. Right-click ViewModel, SwingAnimation or AspectRatio for their settings.

## Utility
Watermark (RU, fps, ping), TargetHUD, ArmorHUD, TotemCounter, Potions,
AutoSprint, HitSound, AutoRespawn, DiscordRPC.

DiscordRPC needs your own Discord Application ID: create an application at
discord.com/developers/applications, copy its Application ID, close Minecraft and put it in
config/reaperui.properties as discordClientId=YOUR_ID, then turn the module on.

## Theme
White, Purple, Emerald, Amethyst, Orange, Blue, Aurora, Neon, Lava, RGB.

Drag any HUD piece (behind the open menu) to move it. Settings save to config/reaperui.properties.
Change the menu key or the zoom key in Options > Controls > Reaper UI.

## Build
JDK 25, then: gradle build  (or let GitHub Actions build it, see .github/workflows/build.yml).
Jar: build/libs/reaper-ui-1.0.0.jar. Install it with Fabric Loader and Fabric API for 1.21.11.
