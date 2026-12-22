# NEXUS Client

Client-side Minecraft mod for Minecraft Java 1.21.11 + Fabric.

## Milestone 0.1.0

This is the first real Gradle/Fabric project in the repository root.

- Right Shift opens and closes the NEXUS Click GUI.
- Escape closes the GUI.
- The window is centered on first open and can be dragged by its header.
- Dark graphite interface with violet accents and working category navigation.
- The screen does not pause single-player.

This is the UI foundation, not a finished client. Gameplay modules, HUD overlays, sound effects, profiles and the 3D player preview are not claimed as implemented yet. They will be added in separate tested milestones.

## Build

Requirements: Java 21.

Windows: run `./build.ps1` in PowerShell, or run `gradle clean build` if Gradle is on PATH.

The remapped JAR is written to `build/libs/nexus-client-0.1.0.jar`. Install it in the `mods` folder of a Fabric 1.21.11 profile. Fabric API is required.

## GitHub Actions

Every push to main builds the remapped JAR and uploads it as an artifact. Pushing a version tag such as `v0.1.0` also creates a GitHub Release.

NEXUS is an independent community project and is not affiliated with Mojang or Microsoft.
