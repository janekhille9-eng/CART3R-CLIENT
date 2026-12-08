# CART3R CLIENT

A client-side Fabric mod for **Minecraft Java 1.21.4**.

## Current features

- Custom dark, violet-accented CART3R HUD.
- Live FPS, player coordinates and server ping display.
- WASD keystrokes display.
- Toggleable ping display in the click menu.
- Clickable settings screen with toggles for the HUD, coordinates and keystrokes.
- Open/close the menu with **Right Shift**.
- Client-side only; it does not require a server-side installation.

## Requirements

- Minecraft Java Edition 1.21.4.
- Java 21.
- Fabric Loader 0.16.10 or newer.
- Fabric API for Minecraft 1.21.4.

## Installation

1. Install Fabric Loader for Minecraft 1.21.4.
2. Install the matching Fabric API version.
3. Download the `CART3R-CLIENT-1.21.4.jar` file from the latest successful build artifact for version 1.2.0.
4. Put the JAR in your Minecraft `.minecraft/mods` folder.
5. Start the game using the Fabric 1.21.4 profile.
6. Press **Right Shift** in-game to open the CART3R menu.

## Build

The GitHub Actions workflow builds the mod with Java 21 and Gradle 8.11.1 on every push to `main`. The resulting JAR is uploaded as the `CART3R-CLIENT-1.21.4` workflow artifact.
