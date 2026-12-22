# NEXUS VISUAL

A client-side visual enhancement mod for Minecraft Java 1.21.11 on Fabric.

## Features

- Visual HUD: FPS, coordinates and enabled-module list.
- Player cosmetics: adjustable ChinaHat.
- Target visuals: Ghosts, Circle, Square, Orbit, Rings, Ribbons and Scanner.
- Hit effects: Hit Bubble, Hit Particles and Hit Color.
- World visuals: Jump Circles, World Particles and Block Overlay.
- Interface effects: animated tab list, chat and hotbar.
- Client-only dropped-item presentation (ItemPhysic visual mode).
- Dark rounded Click GUI with themes, module keybinds and scrollable lists.
- Chat-open HUD editor for moving HUD groups and adjusting first-person hand offsets.

Target ESP uses Minecraft's normal crosshair-selected entity; it does not search for entities through walls. World and hit particles have fixed limits to keep rendering overhead bounded.

ItemPhysic in this project is a client-side visual rotation only. It does not alter server physics, item pickup, buoyancy or burning rules.

## Controls

- **Right Shift** opens or closes the NEXUS VISUAL menu.
- Press **T** to open chat and edit HUD positions.
- **Left click** drags HUD groups or the hand-position pad.
- **Mouse wheel** over the hand pad changes hand depth.

Settings and keybinds are saved in the Fabric config directory.

## Build

Requirements: Java 21 and Gradle 9.9.4.

Run:

```bash
gradle --no-daemon clean build
```

The remapped Fabric mod is written to `build/libs/nexus-visual-0.1.0.jar`.

Install the JAR into the `mods` folder of a Fabric 1.21.11 profile. Fabric API is required.

## GitHub Actions

Every push to `main` builds the remapped JAR, verifies key classes and uploads a `nexus-visual-<commit>` artifact. Version tags also create a GitHub Release.

NEXUS VISUAL is an independent community project and is not affiliated with Mojang or Microsoft.
