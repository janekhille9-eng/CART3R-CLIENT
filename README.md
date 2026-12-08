# CART3R CLIENT

A client-side Fabric mod for **Minecraft Java 1.21.4**.

## Current features

- Dark CART3R HUD with FPS, coordinates, server ping and WASD keystrokes.
- Left/right CPS counters with a rolling one-second window.
- Armor HUD with item icons, durability bars, percentages and low-durability warnings.
- Client-side China Hat cosmetic with a movement trail (64-block render range).
- Click GUI with toggles for HUD modules and visuals.
- Open/close the menu with **Right Shift**.
- Client-side only; no server-side installation is required.

## Requirements

- Minecraft Java Edition 1.21.4.
- Java 21.
- Fabric Loader 0.16.10 or newer.
- Fabric API for Minecraft 1.21.4.

## Installation

1. Install Fabric Loader for Minecraft 1.21.4.
2. Install the matching Fabric API version.
3. Download the JAR from the latest successful GitHub Actions build artifact.
4. Put the JAR in your Minecraft `.minecraft/mods` folder.
5. Start the game using the Fabric 1.21.4 profile.
6. Press **Right Shift** in-game to open the CART3R menu.

## Build

The GitHub Actions workflow builds the mod with Java 21 and Gradle 8.11.1 on pushes to `main` and `feature/china-hat`. The resulting JAR is uploaded as a workflow artifact.
