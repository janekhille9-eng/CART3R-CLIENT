#!/usr/bin/env python3
"""Fail-fast packaging smoke checks for the CART3R CLIENT Fabric JAR."""
import json
import sys
import zipfile
from pathlib import Path

candidates = sorted(
    (p for p in Path("build/libs").glob("*.jar") if not p.name.endswith("-sources.jar")),
    key=lambda p: p.stat().st_mtime,
    reverse=True,
)
if not candidates:
    raise SystemExit("ERROR: no distributable JAR found in build/libs")

jar_path = candidates[0]
if jar_path.stat().st_size < 10_000:
    raise SystemExit(f"ERROR: JAR looks unexpectedly small: {jar_path.stat().st_size} bytes")

required_entries = {
    "fabric.mod.json",
    "cart3r/client/Cart3rClient.class",
    "cart3r/client/spotify/SpotifyManager.class",
    "cart3r/client/spotify/SpotifyScreen.class",
    "cart3r/client/gui/Cart3rClickScreen.class",
    "cart3r/client/hud/Cart3rHUD.class",
    "cart3r/client/hud/CPSCounter.class",
    "cart3r/client/visuals/ChinaHatRenderer.class",
    "cart3r/client/visuals/HitSoundEffects.class",
    "cart3r/client/visuals/VisualEffectsRenderer.class",
    "cart3r/client/visuals/PinkSkyEffects.class",
    "cart3r/client/visuals/MirrorTrailShader.class",
    "cart3r/client/visuals/CombatVisuals.class",
    "cart3r/client/visuals/CrosshairVisuals.class",
    "cart3r/client/visuals/PlayerListVisuals.class",
    "cart3r/client/gui/ProfileManager.class",
    "cart3r/client/visuals/HandShader.class",
    "cart3r/client/visuals/HandShader$TintingConsumer.class",
    "cart3r/client/mixin/HeldItemRendererMixin.class",
    "cart3r/client/mixin/InGameHudMixin.class",
    "cart3r.mixins.json",
    "assets/cart3r/shaders/core/mirror_trail.json",
    "assets/cart3r/shaders/core/mirror_trail.fsh",
    "assets/cart3r/shaders/core/mirror_trail.vsh",
    "assets/cart3r/lang/en_us.json",
    "assets/cart3r/lang/pl_pl.json",
}
with zipfile.ZipFile(jar_path) as archive:
    entries = set(archive.namelist())
    missing = sorted(required_entries - entries)
    if missing:
        raise SystemExit("ERROR: missing JAR entries: " + ", ".join(missing))

    metadata = json.loads(archive.read("fabric.mod.json"))
    if metadata.get("id") != "cart3r":
        raise SystemExit("ERROR: unexpected Fabric mod id")
    if metadata.get("environment") != "client":
        raise SystemExit("ERROR: mod must be client-only")
    depends = metadata.get("depends", {})
    properties = {}
    for line in Path("gradle.properties").read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            properties[key.strip()] = value.strip()
    expected_version = properties.get("mod_version")
    if expected_version and metadata.get("version") != expected_version:
        raise SystemExit(f"ERROR: JAR version {metadata.get('version')} does not match gradle.properties {expected_version}")
    if depends.get("minecraft") != "1.21.4":
        raise SystemExit("ERROR: JAR metadata does not target Minecraft 1.21.4")
    if depends.get("java") != ">=21":
        raise SystemExit("ERROR: JAR metadata does not require Java 21+")
    if "cart3r.client.Cart3rClient" not in metadata.get("entrypoints", {}).get("client", []):
        raise SystemExit("ERROR: client entrypoint is missing")

    en = json.loads(archive.read("assets/cart3r/lang/en_us.json"))
    pl = json.loads(archive.read("assets/cart3r/lang/pl_pl.json"))
    if set(en) != set(pl):
        missing_pl = sorted(set(en) - set(pl))
        missing_en = sorted(set(pl) - set(en))
        raise SystemExit(
            f"ERROR: translation keys differ (missing PL: {missing_pl}; missing EN: {missing_en})"
        )

print(f"PASS: {jar_path} ({jar_path.stat().st_size:,} bytes)")
print(f"PASS: {len(required_entries)} required entries present")
print(f"PASS: Fabric metadata targets client-side Minecraft {depends['minecraft']}")
print(f"PASS: packaged version matches Gradle ({expected_version})")
print(f"PASS: EN/PL translation keys match ({len(en)} keys)")
