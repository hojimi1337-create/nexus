# NEXUS Client

Client-side visual and quality-of-life mod for **Minecraft Java 1.21.11 + Fabric**.

## Download the working mod

Open the repository's **Actions** tab, choose the latest successful **Build NEXUS** run, then download the `nexus-client-<commit>` artifact. The archive contains the remapped mod JAR and SHA-256 checksum. Install the JAR in the `mods` folder of a Fabric 1.21.11 profile. Fabric API is required too.

## Source

The complete Gradle project is currently packaged in [nexus-client-source-0.3.0.zip](./nexus-client-source-0.3.0.zip). GitHub Actions extracts that bundle and builds it automatically. The archive contains the Java sources, Gradle configuration, build script, translations and the source README.

## Click GUI and implemented features

The Right Shift key opens and closes the six-column NEXUS menu. Escape closes it. Current implemented client-side features are AutoSprint, hold-to-zoom, FullBright, FPS, coordinates, Keystrokes, direction HUD, click sounds and seven accent themes.

Some displayed module entries are layout placeholders and are explicitly marked as not implemented. The Combat column is reserved and contains no automated attack feature.

## Build locally on Windows

Download the source bundle, extract it, then run `.uild.ps1` from the extracted project root. Requirements: Java 21, Gradle 9.9.4 (or use the included script with your local Gradle installation), Minecraft 1.21.11 mappings and Fabric API.

## Project integrity

- The mod performs no background network requests.
- It does not collect account credentials or authentication tokens.
- Normal GitHub Actions builds use read-only repository permissions; release publication is restricted to version tags.
- NEXUS is an independent community project and is not affiliated with Mojang or Microsoft.
