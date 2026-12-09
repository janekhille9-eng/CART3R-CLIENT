package cart3r.client.gui;

import cart3r.client.hud.Cart3rHUD;
import cart3r.client.visuals.ChinaHatRenderer;
import cart3r.client.visuals.CombatVisuals;
import cart3r.client.visuals.CrosshairVisuals;
import cart3r.client.visuals.PlayerListVisuals;
import cart3r.client.visuals.HitSoundEffects;
import cart3r.client.visuals.HandShader;
import cart3r.client.visuals.VisualEffectsRenderer;
import cart3r.client.visuals.Cart3rSkyRenderer;
import cart3r.client.visuals.FriendsManager;
import cart3r.client.visuals.SwordAnimations;
import cart3r.client.spotify.SpotifyScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.Properties;

public final class Cart3rClickScreen extends Screen {
    private static final int PURPLE = 0xFFFF8FC4;
    private static final int TEXT = 0xFFFF72B6;
    private static final int MUTED = 0xFFFFA8CE;
    private static final int PANEL = 0x88FFFFFF;
    private static final int EDGE = 0xCCFFFFFF;
    private static final float MIN_ASPECT = 4.0f / 3.0f;
    private static final float MAX_ASPECT = 21.0f / 9.0f;
    private static float aspectRatio = 16.0f / 9.0f;
    private static boolean polishLanguage = false;

    public static String tr(String english, String polish) {
        return polishLanguage ? polish : english;
    }

    private boolean draggingAspectSlider;
    private int draggingVisualSlider = -1;
    private int renderMouseX;
    private int renderMouseY;

    public Cart3rClickScreen() {
        super(Text.literal("CART3R CLIENT"));
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-client.properties");
    }

    public static void loadSettings() {
        Path path = configPath();
        if (!Files.isRegularFile(path)) return;

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
            ProfileManager.loadInto(properties);
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("[CART3R CLIENT] Could not read settings: " + exception.getMessage());
            return;
        }

        // Read each value independently so one damaged property does not
        // discard every other valid setting in the file.
        aspectRatio = readAspectRatio(properties.getProperty("aspectRatio"), aspectRatio);
        polishLanguage = readBoolean(properties, "language.polish", polishLanguage);
        Cart3rHUD.enabled = readBoolean(properties, "hud.enabled", Cart3rHUD.enabled);
        Cart3rHUD.showCoordinates = readBoolean(properties, "hud.coordinates", Cart3rHUD.showCoordinates);
        Cart3rHUD.showKeystrokes = readBoolean(properties, "hud.keystrokes", Cart3rHUD.showKeystrokes);
        Cart3rHUD.showPing = readBoolean(properties, "hud.ping", Cart3rHUD.showPing);
        Cart3rHUD.showCPS = readBoolean(properties, "hud.cps", Cart3rHUD.showCPS);
        Cart3rHUD.showArmor = readBoolean(properties, "hud.armor", Cart3rHUD.showArmor);
        Cart3rHUD.mainX = readInt(properties, "hud.mainX", Cart3rHUD.mainX);
        Cart3rHUD.mainY = readInt(properties, "hud.mainY", Cart3rHUD.mainY);
        Cart3rHUD.keysX = readInt(properties, "hud.keysX", Cart3rHUD.keysX);
        Cart3rHUD.keysY = readInt(properties, "hud.keysY", Cart3rHUD.keysY);
        Cart3rHUD.armorX = readInt(properties, "hud.armorX", Cart3rHUD.armorX);
        Cart3rHUD.armorY = readInt(properties, "hud.armorY", Cart3rHUD.armorY);
        Cart3rHUD.mainScale = Math.max(75, Math.min(150, readInt(properties, "hud.mainScale", Cart3rHUD.mainScale)));
        Cart3rHUD.keysScale = Math.max(75, Math.min(150, readInt(properties, "hud.keysScale", Cart3rHUD.keysScale)));
        Cart3rHUD.armorScale = Math.max(75, Math.min(150, readInt(properties, "hud.armorScale", Cart3rHUD.armorScale)));
        ChinaHatRenderer.enabled = readBoolean(properties, "visual.chinaHat", ChinaHatRenderer.enabled);
        ChinaHatRenderer.style = Math.max(0, Math.min(5, readInt(properties, "visual.chinaHatStyle", ChinaHatRenderer.style)));
        ChinaHatRenderer.wingsEnabled = readBoolean(properties, "visual.wings", ChinaHatRenderer.wingsEnabled);
        ChinaHatRenderer.wingStyle = Math.max(0, Math.min(2, readInt(properties, "visual.wingStyle", ChinaHatRenderer.wingStyle)));
        ChinaHatRenderer.cosmeticMode = Math.max(0, Math.min(1, readInt(properties, "visual.cosmeticMode", ChinaHatRenderer.cosmeticMode)));
        ChinaHatRenderer.capeStyle = Math.max(0, Math.min(3, readInt(properties, "visual.capeStyle", ChinaHatRenderer.capeStyle)));
        ChinaHatRenderer.colorStyle = Math.max(0, Math.min(5, readInt(properties, "visual.colorStyle", ChinaHatRenderer.colorStyle)));
        SwordAnimations.enabled = readBoolean(properties, "visual.swordAnimations", SwordAnimations.enabled);
        SwordAnimations.style = Math.max(0, Math.min(4, readInt(properties, "visual.swordAnimationStyle", SwordAnimations.style)));
        VisualEffectsRenderer.trailStyle = Math.max(0, Math.min(3, readInt(properties, "visual.trailStyle", VisualEffectsRenderer.trailStyle)));
        VisualEffectsRenderer.jumpStyle = Math.max(0, Math.min(5, readInt(properties, "visual.jumpStyle", VisualEffectsRenderer.jumpStyle)));
        VisualEffectsRenderer.jumpBrightness = Math.max(0, Math.min(100, readInt(properties, "visual.jumpBrightness", VisualEffectsRenderer.jumpBrightness)));
        CombatVisuals.targetRenderEnabled = readBoolean(properties, "visual.targetRender", CombatVisuals.targetRenderEnabled);
        CombatVisuals.hostileMobAuraEnabled = readBoolean(properties, "combat.hostileMobAura", CombatVisuals.hostileMobAuraEnabled);
        CombatVisuals.aimAssistEnabled = readBoolean(properties, "combat.aimAssist", CombatVisuals.aimAssistEnabled);
        CombatVisuals.lowGlideDashEnabled = readBoolean(properties, "movement.lowGlideDash", CombatVisuals.lowGlideDashEnabled);
        CombatVisuals.triggerBotEnabled = readBoolean(properties, "combat.triggerBot", CombatVisuals.triggerBotEnabled);
        CombatVisuals.autoTotemEnabled = readBoolean(properties, "combat.autoTotem", CombatVisuals.autoTotemEnabled);
        CombatVisuals.autoCrystalEnabled = readBoolean(properties, "combat.autoCrystal", CombatVisuals.autoCrystalEnabled);
        CombatVisuals.autoArmorEnabled = readBoolean(properties, "combat.autoArmor", CombatVisuals.autoArmorEnabled);
        CombatVisuals.aimAssistStrength = Math.max(10, Math.min(100, readInt(properties, "combat.aimAssistStrength", CombatVisuals.aimAssistStrength)));
        CombatVisuals.triggerReach = Math.max(2, Math.min(6, readInt(properties, "combat.triggerReach", CombatVisuals.triggerReach)));
        CombatVisuals.crystalDelay = Math.max(1, Math.min(20, readInt(properties, "combat.crystalDelay", CombatVisuals.crystalDelay)));
        CombatVisuals.targetStyle = Math.max(0, Math.min(1, readInt(properties, "visual.targetStyle", CombatVisuals.targetStyle)));
        CombatVisuals.killEffectEnabled = readBoolean(properties, "visual.killEffect", CombatVisuals.killEffectEnabled);
        CombatVisuals.betterGlowEnabled = readBoolean(properties, "visual.betterGlow", CombatVisuals.betterGlowEnabled);
        CombatVisuals.pearlTrailEnabled = readBoolean(properties, "visual.pearlTrail", CombatVisuals.pearlTrailEnabled);
        CombatVisuals.blockHighlightEnabled = readBoolean(properties, "visual.blockHighlight", CombatVisuals.blockHighlightEnabled);
        CombatVisuals.targetHighlightEnabled = readBoolean(properties, "visual.targetHighlight", CombatVisuals.targetHighlightEnabled);
        HandShader.enabled = readBoolean(properties, "visual.handShader", HandShader.enabled);
        HandShader.style = Math.max(0, Math.min(2, readInt(properties, "visual.handShaderStyle", HandShader.style)));
        Cart3rSkyRenderer.enabled = readBoolean(properties, "visual.worldSky", Cart3rSkyRenderer.enabled);
        Cart3rSkyRenderer.style = Math.max(0, Math.min(8, readInt(properties, "visual.worldSkyStyle", Cart3rSkyRenderer.style)));
        FriendsManager.load(properties.getProperty("friends.uuids", ""));
        CrosshairVisuals.enabled = readBoolean(properties, "visual.customCrosshair", CrosshairVisuals.enabled);
        CrosshairVisuals.style = Math.max(0, Math.min(2, readInt(properties, "visual.crosshairStyle", CrosshairVisuals.style)));
        PlayerListVisuals.enabled = readBoolean(properties, "visual.playerList", PlayerListVisuals.enabled);
        HitSoundEffects.enabled = readBoolean(properties, "sound.hit.enabled", HitSoundEffects.enabled);
        HitSoundEffects.soundStyle = Math.max(0, Math.min(HitSoundEffects.STYLES.length - 1,
                readInt(properties, "sound.hit.style", HitSoundEffects.soundStyle)));
        VisualEffectsRenderer.trailsEnabled = readBoolean(properties, "visual.trails", VisualEffectsRenderer.trailsEnabled);
        VisualEffectsRenderer.speedEnabled = readBoolean(properties, "visual.speed", VisualEffectsRenderer.speedEnabled);
        VisualEffectsRenderer.damageEnabled = readBoolean(properties, "visual.damage", VisualEffectsRenderer.damageEnabled);
        VisualEffectsRenderer.circleEnabled = readBoolean(properties, "visual.circle", VisualEffectsRenderer.circleEnabled);
        VisualEffectsRenderer.jumpEnabled = readBoolean(properties, "visual.jump", VisualEffectsRenderer.jumpEnabled);
        VisualEffectsRenderer.landingEnabled = readBoolean(properties, "visual.landing", VisualEffectsRenderer.landingEnabled);
        VisualEffectsRenderer.ambientEnabled = readBoolean(properties, "visual.ambient", VisualEffectsRenderer.ambientEnabled);
        VisualEffectsRenderer.particleStyle = Math.max(0, Math.min(3, readInt(properties, "visual.particleStyle", VisualEffectsRenderer.particleStyle)));
        VisualEffectsRenderer.particleAmount = Math.max(0, Math.min(100, readInt(properties, "visual.particles", VisualEffectsRenderer.particleAmount)));
        VisualEffectsRenderer.trailLength = Math.max(0, Math.min(100, readInt(properties, "visual.trailLength", VisualEffectsRenderer.trailLength)));
        VisualEffectsRenderer.circleSize = Math.max(0, Math.min(100, readInt(properties, "visual.circleSize", VisualEffectsRenderer.circleSize)));
        VisualEffectsRenderer.animationSpeed = Math.max(0, Math.min(100, readInt(properties, "visual.animationSpeed", VisualEffectsRenderer.animationSpeed)));
        VisualEffectsRenderer.effectIntensity = Math.max(0, Math.min(100, readInt(properties, "visual.intensity", VisualEffectsRenderer.effectIntensity)));
    }

    private static float readAspectRatio(String value, float fallback) {
        if (value == null) return fallback;
        try {
            float parsed = Float.parseFloat(value);
            return Float.isFinite(parsed)
                    ? Math.max(MIN_ASPECT, Math.min(MAX_ASPECT, parsed))
                    : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int readInt(Properties properties, String key, int fallback) {
        try { return Integer.parseInt(properties.getProperty(key, Integer.toString(fallback)).trim()); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private static boolean readBoolean(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if (value == null) return fallback;
        if ("true".equalsIgnoreCase(value.trim())) return true;
        if ("false".equalsIgnoreCase(value.trim())) return false;
        return fallback;
    }

    public static void saveSettings() {
        Properties properties = new Properties();
        ProfileManager.addActiveProperty(properties);
        properties.setProperty("aspectRatio", Float.toString(aspectRatio));
        properties.setProperty("language.polish", Boolean.toString(polishLanguage));
        properties.setProperty("hud.enabled", Boolean.toString(Cart3rHUD.enabled));
        properties.setProperty("hud.coordinates", Boolean.toString(Cart3rHUD.showCoordinates));
        properties.setProperty("hud.keystrokes", Boolean.toString(Cart3rHUD.showKeystrokes));
        properties.setProperty("hud.ping", Boolean.toString(Cart3rHUD.showPing));
        properties.setProperty("hud.cps", Boolean.toString(Cart3rHUD.showCPS));
        properties.setProperty("hud.armor", Boolean.toString(Cart3rHUD.showArmor));
        properties.setProperty("hud.mainX", Integer.toString(Cart3rHUD.mainX));
        properties.setProperty("hud.mainY", Integer.toString(Cart3rHUD.mainY));
        properties.setProperty("hud.keysX", Integer.toString(Cart3rHUD.keysX));
        properties.setProperty("hud.keysY", Integer.toString(Cart3rHUD.keysY));
        properties.setProperty("hud.armorX", Integer.toString(Cart3rHUD.armorX));
        properties.setProperty("hud.armorY", Integer.toString(Cart3rHUD.armorY));
        properties.setProperty("hud.mainScale", Integer.toString(Cart3rHUD.mainScale));
        properties.setProperty("hud.keysScale", Integer.toString(Cart3rHUD.keysScale));
        properties.setProperty("hud.armorScale", Integer.toString(Cart3rHUD.armorScale));
        properties.setProperty("visual.chinaHat", Boolean.toString(ChinaHatRenderer.enabled));
        properties.setProperty("visual.chinaHatStyle", Integer.toString(ChinaHatRenderer.style));
        properties.setProperty("visual.wings", Boolean.toString(ChinaHatRenderer.wingsEnabled));
        properties.setProperty("visual.wingStyle", Integer.toString(ChinaHatRenderer.wingStyle));
        properties.setProperty("visual.cosmeticMode", Integer.toString(ChinaHatRenderer.cosmeticMode));
        properties.setProperty("visual.capeStyle", Integer.toString(ChinaHatRenderer.capeStyle));
        properties.setProperty("visual.colorStyle", Integer.toString(ChinaHatRenderer.colorStyle));
        properties.setProperty("visual.swordAnimations", Boolean.toString(SwordAnimations.enabled));
        properties.setProperty("visual.swordAnimationStyle", Integer.toString(SwordAnimations.style));
        properties.setProperty("visual.trailStyle", Integer.toString(VisualEffectsRenderer.trailStyle));
        properties.setProperty("visual.jumpStyle", Integer.toString(VisualEffectsRenderer.jumpStyle));
        properties.setProperty("visual.jumpBrightness", Integer.toString(VisualEffectsRenderer.jumpBrightness));
        properties.setProperty("visual.targetRender", Boolean.toString(CombatVisuals.targetRenderEnabled));
        properties.setProperty("combat.hostileMobAura", Boolean.toString(CombatVisuals.hostileMobAuraEnabled));
        properties.setProperty("combat.aimAssist", Boolean.toString(CombatVisuals.aimAssistEnabled));
        properties.setProperty("movement.lowGlideDash", Boolean.toString(CombatVisuals.lowGlideDashEnabled));
        properties.setProperty("combat.triggerBot", Boolean.toString(CombatVisuals.triggerBotEnabled));
        properties.setProperty("combat.autoTotem", Boolean.toString(CombatVisuals.autoTotemEnabled));
        properties.setProperty("combat.autoCrystal", Boolean.toString(CombatVisuals.autoCrystalEnabled));
        properties.setProperty("combat.autoArmor", Boolean.toString(CombatVisuals.autoArmorEnabled));
        properties.setProperty("combat.aimAssistStrength", Integer.toString(CombatVisuals.aimAssistStrength));
        properties.setProperty("combat.triggerReach", Integer.toString(CombatVisuals.triggerReach));
        properties.setProperty("combat.crystalDelay", Integer.toString(CombatVisuals.crystalDelay));
        properties.setProperty("visual.targetStyle", Integer.toString(CombatVisuals.targetStyle));
        properties.setProperty("visual.killEffect", Boolean.toString(CombatVisuals.killEffectEnabled));
        properties.setProperty("visual.betterGlow", Boolean.toString(CombatVisuals.betterGlowEnabled));
        properties.setProperty("visual.pearlTrail", Boolean.toString(CombatVisuals.pearlTrailEnabled));
        properties.setProperty("visual.blockHighlight", Boolean.toString(CombatVisuals.blockHighlightEnabled));
        properties.setProperty("visual.targetHighlight", Boolean.toString(CombatVisuals.targetHighlightEnabled));
        properties.setProperty("visual.handShader", Boolean.toString(HandShader.enabled));
        properties.setProperty("visual.handShaderStyle", Integer.toString(HandShader.style));
        properties.setProperty("visual.worldSky", Boolean.toString(Cart3rSkyRenderer.enabled));
        properties.setProperty("visual.worldSkyStyle", Integer.toString(Cart3rSkyRenderer.style));
        properties.setProperty("friends.uuids", FriendsManager.serialize());
        properties.setProperty("visual.customCrosshair", Boolean.toString(CrosshairVisuals.enabled));
        properties.setProperty("visual.crosshairStyle", Integer.toString(CrosshairVisuals.style));
        properties.setProperty("visual.playerList", Boolean.toString(PlayerListVisuals.enabled));
        properties.setProperty("sound.hit.enabled", Boolean.toString(HitSoundEffects.enabled));
        properties.setProperty("sound.hit.style", Integer.toString(HitSoundEffects.soundStyle));
        properties.setProperty("visual.trails", Boolean.toString(VisualEffectsRenderer.trailsEnabled));
        properties.setProperty("visual.speed", Boolean.toString(VisualEffectsRenderer.speedEnabled));
        properties.setProperty("visual.damage", Boolean.toString(VisualEffectsRenderer.damageEnabled));
        properties.setProperty("visual.circle", Boolean.toString(VisualEffectsRenderer.circleEnabled));
        properties.setProperty("visual.jump", Boolean.toString(VisualEffectsRenderer.jumpEnabled));
        properties.setProperty("visual.landing", Boolean.toString(VisualEffectsRenderer.landingEnabled));
        properties.setProperty("visual.ambient", Boolean.toString(VisualEffectsRenderer.ambientEnabled));
        properties.setProperty("visual.particleStyle", Integer.toString(VisualEffectsRenderer.particleStyle));
        properties.setProperty("visual.particles", Integer.toString(VisualEffectsRenderer.particleAmount));
        properties.setProperty("visual.trailLength", Integer.toString(VisualEffectsRenderer.trailLength));
        properties.setProperty("visual.circleSize", Integer.toString(VisualEffectsRenderer.circleSize));
        properties.setProperty("visual.animationSpeed", Integer.toString(VisualEffectsRenderer.animationSpeed));
        properties.setProperty("visual.intensity", Integer.toString(VisualEffectsRenderer.effectIntensity));
        Path path = configPath();
        Path temporaryPath = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream output = Files.newOutputStream(temporaryPath)) {
                properties.store(output, "CART3R CLIENT settings");
            }
            try {
                Files.move(temporaryPath, path, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporaryPath, path, StandardCopyOption.REPLACE_EXISTING);
            }
            ProfileManager.saveSnapshot(properties);
        } catch (IOException exception) {
            System.err.println("[CART3R CLIENT] Could not save settings: " + exception.getMessage());
            try {
                Files.deleteIfExists(temporaryPath);
            } catch (IOException ignored) {
                // Keep the original settings file untouched.
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Draw vanilla's dimmed world/background FIRST. Calling super.render at
        // the end covers every custom pixel and was the cause of the black menu.
        super.render(context, mouseX, mouseY, delta);
        double[] menuMouse = toMenuCoordinates(mouseX, mouseY);
        renderMouseX = (int) menuMouse[0];
        renderMouseY = (int) menuMouse[1];
        context.fill(0, 0, width, height, 0xB9000000);

        // Subtle animated starfield: deterministic positions avoid per-frame
        // allocations while slow drift and twinkle keep the menu feeling alive.
        long animationTime = System.currentTimeMillis();
        for (int i = 0; i < 72; i++) {
            int sx = Math.floorMod(i * 97 + 31 + (int) (animationTime / (i % 3 == 0 ? 180L : 320L)), Math.max(1, width));
            int sy = Math.floorMod(i * 53 + 17 + (int) (animationTime / (i % 4 == 0 ? 520L : 900L)), Math.max(1, height));
            int size = (i % 9 == 0) ? 2 : 1;
            double pulse = (Math.sin(animationTime / 420.0 + i * 1.7) + 1.0) * 0.5;
            int alpha = 55 + (int) (105 * pulse);
            int rgb = i % 4 == 0 ? 0x7D58A8 : 0x7F6A99;
            context.fill(sx, sy, sx + size, sy + size, (alpha << 24) | rgb);
        }

        float uiScale = Math.min(1.0f, Math.min(width / 410.0f, height / 1020.0f));
        float offsetX = (width - 410.0f * uiScale) * 0.5f;
        float offsetY = (height - 1020.0f * uiScale) * 0.5f;
        context.getMatrices().push();
        context.getMatrices().translate(offsetX, offsetY, 0.0f);
        context.getMatrices().scale(uiScale, uiScale, 1.0f);

        int panelW = 390;
        int panelH = 1000;
        int left = 10;
        int top = 10;

        context.fill(left + 4, top, left + panelW - 4, top + panelH, PANEL);
        context.fill(left, top + 5, left + 4, top + panelH - 5, PANEL);
        context.fill(left + panelW - 4, top + 5, left + panelW, top + panelH - 5, PANEL);
        context.fill(left + 4, top, left + panelW - 4, top + 2, PURPLE);
        context.fill(left + 4, top + panelH - 2, left + panelW - 4, top + panelH, EDGE);
        context.fill(left, top + 5, left + 1, top + panelH - 5, EDGE);
        context.fill(left + panelW - 1, top + 5, left + panelW, top + panelH - 5, EDGE);

        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT"), left + 18, top + 17, 0xFFD4B2FF);
        drawGlassCard(context, left + 252, top + 39, 58, 17, 0x4A7D58A8);
        drawGlassCard(context, left + 314, top + 39, 58, 17, 0x4A7D58A8);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("HUD ↗"), left + 281, top + 44, 0xFFE7D7FF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("♫ SPOT"), left + 343, top + 44, 0xFFE7D7FF);
        context.drawTextWithShadow(textRenderer, Text.literal("COSMIC GLASS  •  1.21.4"), left + 18, top + 32, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(polishLanguage ? "JĘZYK: PL" : "LANG: EN"),
                left + panelW - 88, top + 17, 0xFFD4B2FF);
        context.drawTextWithShadow(textRenderer, Text.literal("PROFILE: " + ProfileManager.getActiveName()), left + 145, top + 32, 0xFFD4B2FF);
        context.fill(left + 18, top + 51, left + panelW - 18, top + 52, EDGE);

        // Layered glass cards visually separate the module groups without changing click coordinates.
        drawGlassCard(context, left + 12, top + 60, panelW - 24, 190, 0x321C1428);
        drawGlassCard(context, left + 12, top + 252, panelW - 24, 378, 0x28160F20);
        drawGlassCard(context, left + 12, top + 632, panelW - 24, 294, 0x321C1428);

        context.drawTextWithShadow(textRenderer, Text.literal(tr("HUD MODULES", "MODUŁY HUD")), left + 18, top + 66, PURPLE);
        drawOption(context, left + 18, top + 88, tr("Main HUD", "Główny HUD"), Cart3rHUD.enabled);
        drawOption(context, left + 18, top + 116, tr("Coordinates", "Koordynaty"), Cart3rHUD.showCoordinates);
        drawOption(context, left + 18, top + 144, tr("Keystrokes", "Klawisze"), Cart3rHUD.showKeystrokes);
        drawOption(context, left + 18, top + 172, tr("Ping", "Ping"), Cart3rHUD.showPing);
        drawOption(context, left + 18, top + 200, tr("CPS Counter", "Licznik CPS"), Cart3rHUD.showCPS);
        drawOption(context, left + 18, top + 228, tr("Armor HUD", "HUD zbroi"), Cart3rHUD.showArmor);

        context.drawTextWithShadow(textRenderer, Text.literal(tr("VISUALS", "WIZUALNE")), left + 18, top + 256, PURPLE);
        drawOptionCompact(context, left + 18, top + 276, tr("China Hat", "Chiński kapelusz"), ChinaHatRenderer.enabled);
        String cosmeticModeLabel = ChinaHatRenderer.cosmeticMode == 1 ? "CAPE" : "WINGS";
        context.drawTextWithShadow(textRenderer, Text.literal("HAT " + ChinaHatRenderer.getStyleName()), left + 210, top + 278, 0xFFD8B8FF);
        context.drawTextWithShadow(textRenderer, Text.literal("MODE: " + cosmeticModeLabel), left + 270, top + 278, 0xFFE4C8FF);
        drawOption(context, left + 18, top + 302, tr("Player Trails", "Smugi gracza"), VisualEffectsRenderer.trailsEnabled);
        context.drawTextWithShadow(textRenderer, Text.literal(VisualEffectsRenderer.getTrailStyleName()), left + 222, top + 304, 0xFFD8B8FF);
        drawOption(context, left + 18, top + 328, tr("Speed Effect", "Efekt prędkości"), VisualEffectsRenderer.speedEnabled);
        drawOption(context, left + 18, top + 354, tr("Damage Effect", "Efekt obrażeń"), VisualEffectsRenderer.damageEnabled);
        drawOption(context, left + 18, top + 380, tr("Circle Effect", "Okrąg pod graczem"), VisualEffectsRenderer.circleEnabled);
        drawOption(context, left + 18, top + 406, tr("Jump Effect", "Efekt skoku"), VisualEffectsRenderer.jumpEnabled);
        context.drawTextWithShadow(textRenderer, Text.literal(VisualEffectsRenderer.getJumpStyleName()), left + 285, top + 408, 0xFFD8B8FF);
        drawOption(context, left + 18, top + 432, tr("Landing Effect", "Efekt lądowania"), VisualEffectsRenderer.landingEnabled);
        context.drawTextWithShadow(textRenderer, Text.literal(tr("AIR FX: ", "EFEKTY POWIETRZNE: ")
                + VisualEffectsRenderer.getParticleStyleName()
                + (VisualEffectsRenderer.ambientEnabled ? "  ON" : "  OFF")), left + 18, top + 454, 0xFFBFA6E8);
        drawVisualSlider(context, left, top + 466, tr("PARTICLE AMOUNT", "ILOŚĆ CZĄSTECZEK"), VisualEffectsRenderer.particleAmount);
        drawVisualSlider(context, left, top + 502, tr("TRAIL LENGTH", "DŁUGOŚĆ SMUGI"), VisualEffectsRenderer.trailLength);
        drawVisualSlider(context, left, top + 538, tr("CIRCLE SIZE", "ROZMIAR OKRĘGU"), VisualEffectsRenderer.circleSize);
        drawVisualSlider(context, left, top + 574, tr("ANIMATION SPEED", "SZYBKOŚĆ ANIMACJI"), VisualEffectsRenderer.animationSpeed);
        drawVisualSlider(context, left, top + 610, tr("EFFECT INTENSITY", "INTENSYWNOŚĆ EFEKTÓW"), VisualEffectsRenderer.effectIntensity);
        context.drawTextWithShadow(textRenderer, Text.literal(tr("COMBAT & CUSTOMIZATION", "WALKA I PERSONALIZACJA")), left + 18, top + 632, PURPLE);
        drawOption(context, left + 18, top + 644, tr("Target Render", "Podgląd celu"), CombatVisuals.targetRenderEnabled);
        drawOption(context, left + 18, top + 672, tr("Ender Pearl Trail", "Smuga perły kresu"), CombatVisuals.pearlTrailEnabled);
        drawOption(context, left + 18, top + 700, tr("Block Highlight", "Podświetlenie bloku"), CombatVisuals.blockHighlightEnabled);
        drawOption(context, left + 18, top + 728, tr("Hit Sound", "Dźwięk trafienia"), HitSoundEffects.enabled);
        context.drawTextWithShadow(textRenderer, Text.literal(CrosshairVisuals.getStyleName()), left + 285, top + 814, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal(tr("SOUND STYLE", "RODZAJ DŹWIĘKU")), left + 18, top + 756, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(HitSoundEffects.getStyleName()), left + 285, top + 756, TEXT);
        drawOptionCompact(context, left + 18, top + 784, tr("Sword Animations", "Animacje miecza"), SwordAnimations.enabled);
        context.drawTextWithShadow(textRenderer, Text.literal(SwordAnimations.getStyleName()), left + 285, top + 786, TEXT);
        drawOptionCompact(context, left + 18, top + 812, tr("Custom Crosshair", "Własny celownik"), CrosshairVisuals.enabled);
        drawOption(context, left + 18, top + 840, tr("Player List", "Lista graczy"), PlayerListVisuals.enabled);
        drawOption(context, left + 18, top + 868, tr("Target Highlight", "Podświetlenie celu"), CombatVisuals.targetHighlightEnabled);
        drawOption(context, left + 18, top + 896, tr("Hand Shader", "Shader dłoni"), HandShader.enabled);
        context.drawTextWithShadow(textRenderer, Text.literal(tr("ASPECT RATIO", "PROPORCJE EKRANU")), left + 18, top + 924, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.2f:1", aspectRatio)),
                left + panelW - 72, top + 924, TEXT);
        int trackLeft = left + 22;
        int trackRight = left + panelW - 22;
        int trackY = top + 946;
        boolean fullscreen = MinecraftClient.getInstance().getWindow().isFullscreen();
        int knobX = trackLeft + Math.round((MAX_ASPECT - aspectRatio) / (MAX_ASPECT - MIN_ASPECT) * (trackRight - trackLeft));
        int sliderColor = fullscreen ? 0xFF51475A : PURPLE;
        context.fill(trackLeft, trackY, trackRight, trackY + 4, 0xFF302638);
        context.fill(trackLeft, trackY, knobX, trackY + 4, sliderColor);
        context.fill(knobX - 4, trackY - 4, knobX + 5, trackY + 8, fullscreen ? 0xFF81758B : 0xFFD8B8FF);
        context.drawTextWithShadow(textRenderer, Text.literal("21:9"), trackLeft, top + 956, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal("4:3"), trackRight - 20, top + 956, MUTED);

        String aspectHint = fullscreen ? tr("EXIT FULLSCREEN TO CHANGE RATIO", "WYŁĄCZ PEŁNY EKRAN, ABY ZMIENIĆ") : tr("WINDOWED MODE  •  DRAG TO ADJUST", "TRYB OKIENKOWY  •  PRZECIĄGNIJ");
        context.drawTextWithShadow(textRenderer, Text.literal(aspectHint), left + 18, top + 978, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(tr("BUILD " + cart3r.client.Cart3rClient.VERSION, "WERSJA " + cart3r.client.Cart3rClient.VERSION)), left + panelW - 100, top + 978, 0xFF806B94);
        context.getMatrices().pop();
    }

    private void drawVisualSlider(DrawContext context, int left, int y, String label, int value) {
        boolean hovered = renderMouseX >= left + 12 && renderMouseX <= left + 378
                && renderMouseY >= y - 4 && renderMouseY <= y + 22;
        if (hovered) context.fill(left + 12, y - 4, left + 378, y + 25, 0x3D9B62D5);
        context.drawTextWithShadow(textRenderer, Text.literal(label), left + 18, y, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(value + "%"), left + 340, y, TEXT);
        int x0 = left + 170, x1 = left + 330, yy = y + 15;
        int knob = x0 + Math.round((x1 - x0) * value / 100.0f);
        context.fill(x0, yy, x1, yy + 3, 0xFF302638);
        context.fill(x0, yy, knob, yy + 3, PURPLE);
        context.fill(knob - 3, yy - 3, knob + 4, yy + 6, 0xFFD8B8FF);
    }
    private int visualSliderAt(double x, double y, int left, int top) {
        int[] rows = {466, 502, 538, 574, 610};
        if (x < left + 160 || x > left + 340) return -1;
        for (int i = 0; i < rows.length; i++) if (y >= top + rows[i] - 3 && y <= top + rows[i] + 25) return i;
        return -1;
    }
    private void updateVisualSlider(double x, int slider, int left) {
        int value = Math.max(0, Math.min(100, Math.round((float)((x - (left + 170)) / 160.0) * 100)));
        switch (slider) {
            case 0 -> VisualEffectsRenderer.particleAmount = value;
            case 1 -> VisualEffectsRenderer.trailLength = value;
            case 2 -> VisualEffectsRenderer.circleSize = value;
            case 3 -> VisualEffectsRenderer.animationSpeed = value;
            case 4 -> VisualEffectsRenderer.effectIntensity = value;
        }
    }

    private void drawOption(DrawContext context, int x, int y, String label, boolean enabled) {
        boolean hovered = renderMouseX >= x - 6 && renderMouseX <= x + 360
                && renderMouseY >= y - 4 && renderMouseY <= y + 17;
        if (hovered) {
            context.fill(x - 6, y - 4, x + 360, y + 17, 0x559B62D5);
            context.fill(x - 6, y - 4, x - 4, y + 17, 0xFFD8B8FF);
        }
        int color = enabled ? 0xFFB98AE8 : 0xFF756D80;
        context.fill(x, y, x + 12, y + 12, enabled ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(enabled ? "✓" : "×"), x + 2, y + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal(label), x + 22, y + 2, enabled ? TEXT : MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(enabled ? tr("ON", "WŁ.") : tr("OFF", "WYŁ.")), x + 285, y + 2, color);
    }

    private void drawOptionCompact(DrawContext context, int x, int y, String label, boolean enabled) {
        boolean hovered = renderMouseX >= x - 6 && renderMouseX <= x + 360
                && renderMouseY >= y - 4 && renderMouseY <= y + 17;
        if (hovered) {
            context.fill(x - 6, y - 4, x + 360, y + 17, 0x559B62D5);
            context.fill(x - 6, y - 4, x - 4, y + 17, 0xFFD8B8FF);
        }
        context.fill(x, y, x + 12, y + 12, enabled ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(enabled ? "✓" : "×"), x + 2, y + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal(label), x + 22, y + 2, enabled ? TEXT : MUTED);
    }

    private void drawGlassCard(DrawContext context, int x, int y, int cardWidth, int cardHeight, int fill) {
        context.fill(x + 3, y, x + cardWidth - 3, y + cardHeight, fill);
        context.fill(x, y + 3, x + 3, y + cardHeight - 3, fill);
        context.fill(x + cardWidth - 3, y + 3, x + cardWidth, y + cardHeight - 3, fill);
        // Glass specular highlight, soft inner reflection and a crisp lavender rim.
        context.fill(x + 4, y + 1, x + cardWidth - 4, y + 2, 0x66D9C5FF);
        context.fill(x + 4, y + 2, x + cardWidth - 4, y + 5, 0x1EFFFFFF);
        context.fill(x + 4, y + 6, x + cardWidth - 4, y + 7, 0x147D58A8);
        context.fill(x + 3, y + cardHeight - 2, x + cardWidth - 3, y + cardHeight - 1, 0x443D2856);
        context.fill(x + 1, y + 4, x + 2, y + cardHeight - 4, 0x448F68C8);
        context.fill(x + cardWidth - 2, y + 4, x + cardWidth - 1, y + cardHeight - 4, 0x337F6AB0);
    }

    private float uiScale() {
        return Math.min(1.0f, Math.min(width / 410.0f, height / 1020.0f));
    }

    private double[] toMenuCoordinates(double mouseX, double mouseY) {
        float scale = uiScale();
        float offsetX = (width - 410.0f * scale) * 0.5f;
        float offsetY = (height - 1020.0f * scale) * 0.5f;
        return new double[]{(mouseX - offsetX) / scale, (mouseY - offsetY) / scale};
    }

    private void updateAspectFromMouse(double menuX) {
        int left = 10;
        float trackLeft = left + 22;
        float trackRight = left + 390 - 22;
        float amount = (float) ((menuX - trackLeft) / (trackRight - trackLeft));
        amount = Math.max(0.0f, Math.min(1.0f, amount));
        aspectRatio = MAX_ASPECT - amount * (MAX_ASPECT - MIN_ASPECT);
    }

    private void applyWindowAspect() {
        MinecraftClient minecraft = MinecraftClient.getInstance();
        Window window = minecraft.getWindow();
        if (window.isFullscreen()) return;

        int maxWidth = 1920;
        int maxHeight = 1080;
        long monitor = GLFW.glfwGetPrimaryMonitor();
        GLFWVidMode mode = monitor == 0L ? null : GLFW.glfwGetVideoMode(monitor);
        if (mode != null) {
            maxWidth = mode.width();
            maxHeight = mode.height();
        }

        // Leave room for the native window frame and preserve the selected ratio
        // when fitting the requested size to the monitor.
        int availableWidth = Math.max(1, maxWidth - 80);
        int availableHeight = Math.max(1, maxHeight - 100);
        double scale = Math.min(1.0,
                Math.min((double) availableWidth / (window.getHeight() * aspectRatio),
                        (double) availableHeight / window.getHeight()));
        int targetHeight = Math.max(1, (int) Math.round(window.getHeight() * scale));
        int targetWidth = Math.max(1, (int) Math.round(targetHeight * aspectRatio));

        // On very small displays, prioritize fitting the monitor over a fixed minimum size.
        if (targetWidth > availableWidth || targetHeight > availableHeight) {
            double fitScale = Math.min((double) availableWidth / aspectRatio, availableHeight);
            targetHeight = Math.max(1, (int) Math.floor(fitScale));
            targetWidth = Math.max(1, (int) Math.round(targetHeight * aspectRatio));
        }
        window.setWindowedSize(targetWidth, targetHeight);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double[] menuMouse = toMenuCoordinates(mouseX, mouseY);
        if (button == 1) {
            double rx = menuMouse[0], ry = menuMouse[1];
            if (ry >= 282 && ry <= 304 && rx >= 28 && rx <= 382) {
                if (ChinaHatRenderer.cosmeticMode == 1) ChinaHatRenderer.nextCapeStyle();
                else ChinaHatRenderer.nextWingStyle();
                saveSettings(); return true;
            }
            if (ry >= 460 && ry <= 476 && rx >= 18 && rx <= 150) {
                VisualEffectsRenderer.nextParticleStyle(); saveSettings(); return true;
            }
            if (ry >= 402 && ry <= 424 && rx >= 270 && rx <= 382) {
                VisualEffectsRenderer.nextJumpStyle(); saveSettings(); return true;
            }
            if (ry >= 790 && ry <= 816 && rx >= 270 && rx <= 382) {
                SwordAnimations.nextStyle(); saveSettings(); return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        double scaledMouseX = menuMouse[0];
        double scaledMouseY = menuMouse[1];
        int left = 10;
        int top = 10;

        if (!MinecraftClient.getInstance().getWindow().isFullscreen()
                && scaledMouseY >= top + 942 && scaledMouseY <= top + 970
                && scaledMouseX >= left + 18 && scaledMouseX <= left + 372) {
            draggingAspectSlider = true;
            updateAspectFromMouse(scaledMouseX);
            return true;
        }

        if (scaledMouseY >= top + 39 && scaledMouseY <= top + 57 && scaledMouseX >= left + 252 && scaledMouseX <= left + 310) {
            MinecraftClient.getInstance().setScreen(new HudEditorScreen());
            return true;
        }
        if (scaledMouseY >= top + 39 && scaledMouseY <= top + 57 && scaledMouseX >= left + 314 && scaledMouseX <= left + 372) {
            MinecraftClient.getInstance().setScreen(new SpotifyScreen(this));
            return true;
        }

        if (scaledMouseY >= top + 10 && scaledMouseY <= top + 27
                && scaledMouseX >= left + 285 && scaledMouseX <= left + 372) {
            polishLanguage = !polishLanguage;
            saveSettings();
            return true;
        }

        if (scaledMouseY >= top + 28 && scaledMouseY <= top + 48
                && scaledMouseX >= left + 140 && scaledMouseX <= left + 245) {
            ProfileManager.cycle();
            return true;
        }

        if (scaledMouseX < left + 18 || scaledMouseX > left + 372)
            return super.mouseClicked(mouseX, mouseY, button);

        if (scaledMouseY >= top + 84 && scaledMouseY <= top + 106) {
            Cart3rHUD.enabled = !Cart3rHUD.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 112 && scaledMouseY <= top + 134) {
            Cart3rHUD.showCoordinates = !Cart3rHUD.showCoordinates;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 140 && scaledMouseY <= top + 162) {
            Cart3rHUD.showKeystrokes = !Cart3rHUD.showKeystrokes;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 168 && scaledMouseY <= top + 190) {
            Cart3rHUD.showPing = !Cart3rHUD.showPing;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 196 && scaledMouseY <= top + 218) {
            Cart3rHUD.showCPS = !Cart3rHUD.showCPS;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 224 && scaledMouseY <= top + 246) {
            Cart3rHUD.showArmor = !Cart3rHUD.showArmor;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 272 && scaledMouseY <= top + 294) {
            if (scaledMouseX >= left + 315) ChinaHatRenderer.wingsEnabled = !ChinaHatRenderer.wingsEnabled;
            else if (scaledMouseX >= left + 265) ChinaHatRenderer.nextCosmeticMode();
            else if (scaledMouseX >= left + 210) ChinaHatRenderer.nextStyle();
            else ChinaHatRenderer.enabled = !ChinaHatRenderer.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 298 && scaledMouseY <= top + 320) {
            if (scaledMouseX >= left + 210) VisualEffectsRenderer.nextTrailStyle();
            else VisualEffectsRenderer.trailsEnabled = !VisualEffectsRenderer.trailsEnabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 324 && scaledMouseY <= top + 346) { VisualEffectsRenderer.speedEnabled = !VisualEffectsRenderer.speedEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 350 && scaledMouseY <= top + 372) { VisualEffectsRenderer.damageEnabled = !VisualEffectsRenderer.damageEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 376 && scaledMouseY <= top + 398) { VisualEffectsRenderer.circleEnabled = !VisualEffectsRenderer.circleEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 402 && scaledMouseY <= top + 424) { VisualEffectsRenderer.jumpEnabled = !VisualEffectsRenderer.jumpEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 428 && scaledMouseY <= top + 450) { VisualEffectsRenderer.landingEnabled = !VisualEffectsRenderer.landingEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 450 && scaledMouseY <= top + 466 && scaledMouseX >= left + 18 && scaledMouseX <= left + 150) {
            VisualEffectsRenderer.ambientEnabled = !VisualEffectsRenderer.ambientEnabled; saveSettings(); return true;
        }
        int slider = visualSliderAt(scaledMouseX, scaledMouseY, left, top);
        if (slider >= 0) { draggingVisualSlider = slider; updateVisualSlider(scaledMouseX, slider, left); saveSettings(); return true; }
        if (scaledMouseY >= top + 640 && scaledMouseY <= top + 666) { CombatVisuals.targetRenderEnabled = !CombatVisuals.targetRenderEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 668 && scaledMouseY <= top + 694) { CombatVisuals.pearlTrailEnabled = !CombatVisuals.pearlTrailEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 696 && scaledMouseY <= top + 722) { CombatVisuals.blockHighlightEnabled = !CombatVisuals.blockHighlightEnabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 724 && scaledMouseY <= top + 750) { HitSoundEffects.enabled = !HitSoundEffects.enabled; saveSettings(); return true; }
        if (scaledMouseY >= top + 752 && scaledMouseY <= top + 776) {
            HitSoundEffects.nextStyle();
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 780 && scaledMouseY <= top + 806) {
            SwordAnimations.enabled = !SwordAnimations.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 808 && scaledMouseY <= top + 834) {
            if (scaledMouseX >= left + 260) CrosshairVisuals.nextStyle();
            else CrosshairVisuals.enabled = !CrosshairVisuals.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 836 && scaledMouseY <= top + 862) {
            PlayerListVisuals.enabled = !PlayerListVisuals.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 864 && scaledMouseY <= top + 890) {
            CombatVisuals.targetHighlightEnabled = !CombatVisuals.targetHighlightEnabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 892 && scaledMouseY <= top + 918) {
            HandShader.enabled = !HandShader.enabled;
            saveSettings();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingVisualSlider >= 0 && button == 0) {
            updateVisualSlider(toMenuCoordinates(mouseX, mouseY)[0], draggingVisualSlider, 10);
            return true;
        }
        if (draggingAspectSlider && button == 0) {
            updateAspectFromMouse(toMenuCoordinates(mouseX, mouseY)[0]);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingVisualSlider >= 0) { draggingVisualSlider = -1; saveSettings(); return true; }
        if (button == 0 && draggingAspectSlider) {
            draggingAspectSlider = false;
            saveSettings();
            applyWindowAspect();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
