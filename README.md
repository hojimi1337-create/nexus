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
- In-menu Account Switcher: add and switch Microsoft accounts without restarting Minecraft.

Target ESP uses Minecraft's normal crosshair-selected entity; it does not search for entities through walls. World and hit particles have fixed limits to keep rendering overhead bounded.

ItemPhysic in this project is a client-side visual rotation only. It does not alter server physics, item pickup, buoyancy or burning rules.

## Controls

- **Right Shift** opens or closes the NEXUS VISUAL menu.
- **Left click** toggles a module.
- **Right click** opens its settings.
- **Mouse wheel** scrolls the module list, keybind list or theme list under the cursor.

Settings and keybinds are saved in the Fabric config directory.

## Account switcher

The menu's N-logo button opens the bundled In-Game Account Switcher (IAS) for Minecraft 1.21.11. It provides Microsoft sign-in, saved-account selection and account switching. NEXUS does not collect or store passwords itself.

IAS is an unmodified nested Fabric mod, distributed under LGPL-3.0-or-later. Its source is available at [The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher](https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher). The corresponding license and notice are included in `licenses/`.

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
