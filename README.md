# Sodium 1.8.9 (Forge)

A Minecraft 1.8.9 Forge performance and graphics mod with entity, tile-entity, particle, and leaf culling, memory-allocation reductions, frame pacing controls, and a custom video-settings interface.

## Highlights
- Configurable entity, nametag, tile-entity, particle, and leaf culling.
- Reduced allocation pressure in rendering and selected entity, collision, and hopper paths.
- Frame pacing, background FPS limiting, and a performance HUD.
- Searchable video settings with a Liquid Glass-inspired visual theme.

## Download and install
The repository includes the [Sodium 1.8.9 v1.0.4 JAR](Sodium-1.8.9-1.0.4.jar). Use Minecraft 1.8.9 with Forge 11.15.1.1902, copy the JAR into the instance's `mods` folder, then launch that Forge profile. Open Video Settings or press **O** to access the mod settings.

Other archived builds and source snapshots are on the [GitHub Releases page](https://github.com/hhhhhhddddd1727-bot/Sodium-1.8.9/releases). Check assets and release notes to choose a version.

## Build from source
The project targets Java 8. With a compatible JDK and Gradle installed, run `gradle build --no-daemon`. The output JAR is written under `build/libs/`.

OptiFine compatibility is a project goal; test the exact Forge and OptiFine versions you use. Back up your instance before changing mods.