# CART3R CLIENT

A client-side Fabric mod for **Minecraft Java 1.21.4** (CART3R 2.6.0).

## Current features

- Dark CART3R HUD with FPS, coordinates, server ping and WASD keystrokes; FPS and latency use at-a-glance status colors.
- Left/right CPS counters with a rolling one-second window.
- Armor HUD with item icons, durability bars, percentages and low-durability warnings.
- Expanded China Hat with six shapes and six color palettes (VIOLET, ICE, ROSE, GOLD, EMERALD, RAINBOW); lowered head placement for improved third-person visibility.
- Larger animated cosmetic wings with 11 feather panels per side, velocity-responsive spring/flap motion and ANGEL, ETHEREAL and CYBER styles.
- Liquid-glass Click GUI with translucent layered cards, responsive hover feedback, slider highlighting, resolution-safe scaling, direct Spotify access and persistent cosmetic controls.
- Wider multi-layer player trails, brighter moving ground rings and close-range target auras with rotating squares and twin spirals when aiming at a mob or player.
- Five first-person sword swing timing presets: VANILLA, SMOOTH, SNAP, HEAVY and ARC.
- Drag-and-drop HUD layout editor: click HUD LAYOUT in the P menu or press F6, then drag the main HUD, keystrokes and armor widgets anywhere on screen; positions persist between launches.
- Draggable aspect-ratio slider from 21:9 through 16:9 to 4:3; resizes the game window in windowed mode. HUD toggles, visual toggles and the selected ratio are saved in `config/cart3r-client.properties` and loaded on startup.
- English and Polish keybinding labels are included; the in-menu language switch controls the HUD and Click GUI text.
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
6. Press **P** in-game to open the CART3R menu. The **♫ SPOT** glass button opens Spotify. Press **H** to toggle the HUD, **V** to toggle the China Hat, **B** to toggle wings, **F8** to open Spotify directly, or **K** to toggle the Keystrokes HUD.

## Controls

| Key | Action |
| --- | --- |
| **P** | Open or close the CART3R Click GUI |
| **H** | Toggle the main HUD |
| **V** | Toggle the China Hat cosmetic |
| **K** | Toggle the Keystrokes HUD |
| **F6** | Open the drag-and-drop HUD layout editor |
| **B** | Toggle cosmetic wings |
| **F8** | Open the Spotify player |

All keybinds can also be changed in Minecraft's Controls menu under the CART3R CLIENT category.

## Aspect ratio

Open the Click GUI and drag the **ASPECT RATIO** slider. The left end is 21:9 (widest) and the right end is 4:3. The setting changes the Minecraft window size, not the monitor's native display mode. Switch out of fullscreen before applying it; supported dimensions are limited by the primary monitor. Your selected ratio is saved automatically.

## Build

The GitHub Actions workflow builds the mod with Java 21 and Gradle 8.11.1 on pushes to `main` and `feature/**`. The resulting JAR is uploaded as a workflow artifact.


### Hit sound effects

Client-side hit feedback with selectable POP, PLING, CHIME, SLIME, and CLICK sounds. Configure the effect and sound style in the CART3R Click GUI. This is cosmetic only and does not change combat mechanics.


## CART3R Visual & Combat Suite 2.4.0

- Player Trails: fading purple movement ribbons that smoothly disappear after movement stops; choose RIBBON, PULSE, DASH or AURORA rendering styles in the Click GUI.
- Speed Effect: layered animated speed rings and motion streaks.
- Damage Effect: hit flash and floating particles when player health decreases.
- Circle Effect: rotating ring beneath players.
- Jump and Landing Effects: expanding rings and particle bursts.
- Visual controls: particle amount, trail length, circle size, animation speed and effect intensity.

All effects are rendered client-side and do not alter movement, combat, hitboxes, packets or server state. Render animations use frame-time timing for smoother motion; inactive player trails and departed-player render state are cleaned up automatically, and particle amount zero fully suppresses particle bursts. Trail points are only retained for nearby players, particle bursts are hard-capped, and pearl trail tracking is bounded to 64 entities. Settings are saved in `config/cart3r-client.properties`.


### Combat, HUD and customization modules

- Target Render: a compact purple target card with the entity name, health bar, current health and distance while aiming at a living entity.
- Ender Pearl Trail: a fading purple ribbon that follows nearby ender pearls and fades briefly after impact or despawn.
- Block Highlight: a purple outline around the block currently targeted by the crosshair.
- Target Highlight: a purple 3D bounding-box outline around the living entity under the crosshair.
- Hand Shader: tint the first-person arm model with a lavender/purple color treatment without changing held item textures.
- Custom Crosshair: replace the vanilla reticle with purple PLUS, DOT or CORNERS styles.
- Player List: replace the vanilla Tab list with a compact CART3R panel showing online players and ping.
- Profiles: switch between independent DEFAULT, COMBAT and VISUAL settings profiles from the Click GUI header. Each profile saves its own toggles and sliders.
All visual modules are client-side and independently configurable in the Click GUI. HUD and visual settings persist in `config/cart3r-client.properties`; named profile snapshots are stored in `config/cart3r-client-profiles/`.


## Spotify Connect (2.6.0)

CART3R includes an in-game Spotify player opened with **F8**. It supports current track/artist/album, refresh, previous, play/pause, next and disconnect. Playback control uses Spotify Connect, so Spotify must be open on an active device (desktop, mobile, console or web player).

### One-time Spotify setup

1. Create a Spotify app in the [Spotify Developer Dashboard](https://developer.spotify.com/dashboard).
2. In the app settings, add this exact Redirect URI: `http://127.0.0.1:8888/callback`.
3. Copy the app's Client ID.
4. Launch Minecraft with CART3R installed, press **F8**, paste the Client ID and select **CONNECT**.
5. Approve access in the browser. Return to Minecraft; the refresh token is stored locally in `.minecraft/config/cart3r-spotify.properties`.

CART3R uses Authorization Code with PKCE and does not ask for or store a Spotify client secret. Keep the local config file private because it contains an account refresh token. The Spotify app and account must be eligible to use Spotify's Web API. If Spotify reports no active device, start playback in the Spotify app and press **REFRESH** in CART3R.


## CART3R 2.6.0 visual upgrades

- Player Trails use a broader, brighter ribbon core with a wider soft glow; trail style remains selectable as RIBBON, PULSE, DASH or AURORA.
- Ground circles now use thicker layered rings with animated height and rotation pulses for stronger visibility.
- Crosshair target aura: when the crosshair is on a living mob or player, three rotating square outlines and two close-fitting animated spirals wrap around its hitbox. This is a visual indicator only and does not automate attacks.
- China Hat is positioned closer to the top of the player model for improved visibility in third-person front view (F5). Choose six hat shapes and six color palettes in the P menu: click the left side to toggle the hat, the middle label to cycle shape, and the color label to cycle palette.
- Wings are larger and built from 11 broad feather panels per side. Their procedural spring motion responds to horizontal and vertical player velocity. Click the W:ON/W:OFF indicator to toggle; right-click the China Hat row to cycle ANGEL, ETHEREAL and CYBER wing styles. Press B for the quick toggle.
- Sword animation presets apply only to sword items in first person. Click Sword Animations to enable/disable; right-click its style label to cycle VANILLA, SMOOTH, SNAP, HEAVY and ARC.
- Click the **♫ SPOT** glass button in the main CART3R menu to open Spotify Connect; F8 remains available as a shortcut.

All these effects are client-side cosmetics. Actual visual quality and frame pacing should still be checked in a running Minecraft 1.21.4 client.
