package cart3r.client.gui;

import cart3r.client.hud.Cart3rHUD;
import cart3r.client.visuals.ChinaHatRenderer;
import cart3r.client.visuals.CombatVisuals;
import cart3r.client.visuals.CrosshairVisuals;
import cart3r.client.visuals.PlayerListVisuals;
import cart3r.client.visuals.HitSoundEffects;
import cart3r.client.visuals.HandShader;
import cart3r.client.visuals.VisualEffectsRenderer;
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
    private static final int ACCENT = 0xFFFF78A9;
    private static final int TEXT = 0xFF3B3440;
    private static final int MUTED = 0xFF987A89;
    private static final int PANEL = 0x83F8F5FA;
    private static final int EDGE = 0xFFFFB8D0;
    private static final float MIN_ASPECT = 4.0f / 3.0f;
    private static final float MAX_ASPECT = 21.0f / 9.0f;
    private static float aspectRatio = 16.0f / 9.0f;
    private static boolean polishLanguage = false;

    private static Text menuText(String value) {
        return Text.literal(value).styled(style -> style.withBold(true).withItalic(false).withColor(0xFF3B3440));
    }

    public static String tr(String english, String polish) {
        return polishLanguage ? polish : english;
    }

    private boolean draggingAspectSlider;
    private int draggingVisualSlider = -1;
    private int renderMouseX;
    private int renderMouseY;

    public Cart3rClickScreen() {
        super(menuText("CART3R CLIENT"));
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
        ChinaHatRenderer.enabled = readBoolean(properties, "visual.chinaHat", ChinaHatRenderer.enabled);
        ChinaHatRenderer.style = Math.max(0, Math.min(5, readInt(properties, "visual.chinaHatStyle", ChinaHatRenderer.style)));
        ChinaHatRenderer.wingsEnabled = readBoolean(properties, "visual.wings", ChinaHatRenderer.wingsEnabled);
        ChinaHatRenderer.wingStyle = Math.max(0, Math.min(2, readInt(properties, "visual.wingStyle", ChinaHatRenderer.wingStyle)));
        VisualEffectsRenderer.trailStyle = Math.max(0, Math.min(3, readInt(properties, "visual.trailStyle", VisualEffectsRenderer.trailStyle)));
        CombatVisuals.targetRenderEnabled = readBoolean(properties, "visual.targetRender", CombatVisuals.targetRenderEnabled);
        CombatVisuals.pearlTrailEnabled = readBoolean(properties, "visual.pearlTrail", CombatVisuals.pearlTrailEnabled);
        CombatVisuals.blockHighlightEnabled = readBoolean(properties, "visual.blockHighlight", CombatVisuals.blockHighlightEnabled);
        CombatVisuals.targetHighlightEnabled = readBoolean(properties, "visual.targetHighlight", CombatVisuals.targetHighlightEnabled);
        HandShader.enabled = readBoolean(properties, "visual.handShader", HandShader.enabled);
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
        VisualEffectsRenderer.pinkMistEnabled = readBoolean(properties, "visual.sky_sakura", VisualEffectsRenderer.pinkMistEnabled);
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
        properties.setProperty("visual.chinaHat", Boolean.toString(ChinaHatRenderer.enabled));
        properties.setProperty("visual.chinaHatStyle", Integer.toString(ChinaHatRenderer.style));
        properties.setProperty("visual.wings", Boolean.toString(ChinaHatRenderer.wingsEnabled));
        properties.setProperty("visual.wingStyle", Integer.toString(ChinaHatRenderer.wingStyle));
        properties.setProperty("visual.trailStyle", Integer.toString(VisualEffectsRenderer.trailStyle));
        properties.setProperty("visual.targetRender", Boolean.toString(CombatVisuals.targetRenderEnabled));
        properties.setProperty("visual.pearlTrail", Boolean.toString(CombatVisuals.pearlTrailEnabled));
        properties.setProperty("visual.blockHighlight", Boolean.toString(CombatVisuals.blockHighlightEnabled));
        properties.setProperty("visual.targetHighlight", Boolean.toString(CombatVisuals.targetHighlightEnabled));
        properties.setProperty("visual.handShader", Boolean.toString(HandShader.enabled));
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
        properties.setProperty("visual.sky_sakura", Boolean.toString(VisualEffectsRenderer.pinkMistEnabled));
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
        // Keep the live world visible through the menu; only add a light cinematic dim.
        context.fill(0, 0, width, height, 0x160A0710);
        drawSakuraBackdrop(context, System.currentTimeMillis());

        // Subtle animated starfield: deterministic positions avoid per-frame
        // allocations while slow drift and twinkle keep the menu feeling alive.
        long animationTime = System.currentTimeMillis();
        for (int i = 0; i < 72; i++) {
            int sx = Math.floorMod(i * 97 + 31 + (int) (animationTime / (i % 3 == 0 ? 180L : 320L)), Math.max(1, width));
            int sy = Math.floorMod(i * 53 + 17 + (int) (animationTime / (i % 4 == 0 ? 520L : 900L)), Math.max(1, height));
            int size = (i % 9 == 0) ? 2 : 1;
            double pulse = (Math.sin(animationTime / 420.0 + i * 1.7) + 1.0) * 0.5;
            int alpha = 55 + (int) (105 * pulse);
            int rgb = i % 4 == 0 ? 0xE7A8BD : 0xD8AFC0;
            context.fill(sx, sy, sx + size, sy + size, (alpha << 24) | rgb);
        }

        float uiScale = Math.min(1.0f, Math.min(width / 410.0f, height / 992.0f));
        float offsetX = (width - 410.0f * uiScale) * 0.5f;
        float offsetY = (height - 992.0f * uiScale) * 0.5f;
        context.getMatrices().push();
        context.getMatrices().translate(offsetX, offsetY, 0.0f);
        context.getMatrices().scale(uiScale, uiScale, 1.0f);

        int panelW = 390;
        int panelH = 972;
        int left = 10;
        int top = 10;

        context.fill(left + 4, top, left + panelW - 4, top + panelH, PANEL);
        context.fill(left, top + 5, left + 4, top + panelH - 5, PANEL);
        context.fill(left + panelW - 4, top + 5, left + panelW, top + panelH - 5, PANEL);
        context.fill(left + 4, top, left + panelW - 4, top + 2, ACCENT);
        context.fill(left + 4, top + panelH - 2, left + panelW - 4, top + panelH, EDGE);
        context.fill(left, top + 5, left + 1, top + panelH - 5, EDGE);
        context.fill(left + panelW - 1, top + 5, left + panelW, top + panelH - 5, EDGE);

        context.drawTextWithShadow(textRenderer, menuText("CART3R CLIENT"), left + 18, top + 17, 0xFFFF78A9);
        drawGlassCard(context, left + 252, top + 39, 58, 17, 0xFFE9EDF2);
        drawGlassCard(context, left + 314, top + 39, 58, 17, 0x4A7D58A8);
        context.drawCenteredTextWithShadow(textRenderer, menuText("HUD ↗"), left + 281, top + 44, 0xFF414B56);
        context.drawCenteredTextWithShadow(textRenderer, menuText("CHEAT ↗"), left + 343, top + 44, 0xFFFF78A9);
        context.drawTextWithShadow(textRenderer, menuText("COSMIC GLASS  •  1.21.4"), left + 18, top + 32, MUTED);
        context.drawTextWithShadow(textRenderer, menuText(polishLanguage ? "JĘZYK: PL" : "LANG: EN"),
                left + panelW - 88, top + 17, 0xFFFF72B6);
        context.drawTextWithShadow(textRenderer, menuText("PROFILE: " + ProfileManager.getActiveName()), left + 218, top + 32, 0xFFFFB8D0);
        context.fill(left + 18, top + 51, left + panelW - 18, top + 52, EDGE);

        // Layered glass cards visually separate the module groups without changing click coordinates.
        drawGlassCard(context, left + 12, top + 60, panelW - 24, 190, 0x83FBF8FC);
        drawGlassCard(context, left + 12, top + 252, panelW - 24, 378, 0x7EF9F3F8);
        drawGlassCard(context, left + 12, top + 632, panelW - 24, 258, 0x82FBF8FC);

        context.drawTextWithShadow(textRenderer, menuText(tr("HUD MODULES", "MODUŁY HUD")), left + 18, top + 66, ACCENT);
        drawOption(context, left + 18, top + 88, tr("Main HUD", "Główny HUD"), Cart3rHUD.enabled);
        drawOption(context, left + 18, top + 116, tr("Coordinates", "Koordynaty"), Cart3rHUD.showCoordinates);
        drawOption(context, left + 18, top + 144, tr("Keystrokes", "Klawisze"), Cart3rHUD.showKeystrokes);
        drawOption(context, left + 18, top + 172, tr("Ping", "Ping"), Cart3rHUD.showPing);
        drawOption(context, left + 18, top + 200, tr("CPS Counter", "Licznik CPS"), Cart3rHUD.showCPS);
        drawOption(context, left + 18, top + 228, tr("Armor HUD", "HUD zbroi"), Cart3rHUD.showArmor);

        context.drawTextWithShadow(textRenderer, menuText(tr("VISUALS", "WIZUALNE")), left + 18, top + 256, ACCENT);
        drawOption(context, left + 18, top + 276, tr("China Hat", "Chiński kapelusz"), ChinaHatRenderer.enabled);
        context.drawTextWithShadow(textRenderer, menuText(ChinaHatRenderer.getStyleName() + "  •  " + ChinaHatRenderer.getWingStyleName()), left + 222, top + 278, 0xFFE45A9D);
        drawOption(context, left + 18, top + 302, tr("Player Trails", "Smugi gracza"), VisualEffectsRenderer.trailsEnabled);
        context.drawTextWithShadow(textRenderer, menuText(VisualEffectsRenderer.getTrailStyleName()), left + 222, top + 304, 0xFFFF9DBF);
        drawOption(context, left + 18, top + 328, tr("Speed Effect", "Efekt prędkości"), VisualEffectsRenderer.speedEnabled);
        drawOption(context, left + 18, top + 354, tr("Damage Effect", "Efekt obrażeń"), VisualEffectsRenderer.damageEnabled);
        drawOption(context, left + 18, top + 380, tr("Circle Effect", "Okrąg pod graczem"), VisualEffectsRenderer.circleEnabled);
        drawOption(context, left + 18, top + 406, tr("Jump Effect", "Efekt skoku"), VisualEffectsRenderer.jumpEnabled);
        drawOption(context, left + 18, top + 432, tr("Landing Effect", "Efekt lądowania"), VisualEffectsRenderer.landingEnabled);
        context.drawTextWithShadow(textRenderer, menuText("SKY + SAKURA: " + (VisualEffectsRenderer.pinkMistEnabled ? "ON" : "OFF")), left + 222, top + 434, 0xFFE45A9D);
        drawVisualSlider(context, left, top + 466, tr("PARTICLE AMOUNT", "ILOŚĆ CZĄSTECZEK"), VisualEffectsRenderer.particleAmount);
        drawVisualSlider(context, left, top + 502, tr("TRAIL LENGTH", "DŁUGOŚĆ SMUGI"), VisualEffectsRenderer.trailLength);
        drawVisualSlider(context, left, top + 538, tr("CIRCLE SIZE", "ROZMIAR OKRĘGU"), VisualEffectsRenderer.circleSize);
        drawVisualSlider(context, left, top + 574, tr("ANIMATION SPEED", "SZYBKOŚĆ ANIMACJI"), VisualEffectsRenderer.animationSpeed);
        drawVisualSlider(context, left, top + 610, tr("EFFECT INTENSITY", "INTENSYWNOŚĆ EFEKTÓW"), VisualEffectsRenderer.effectIntensity);
        context.drawTextWithShadow(textRenderer, menuText(tr("COMBAT & CUSTOMIZATION", "WALKA I PERSONALIZACJA")), left + 18, top + 632, ACCENT);
        drawOption(context, left + 18, top + 644, tr("Target Render", "Podgląd celu"), CombatVisuals.targetRenderEnabled);
        drawOption(context, left + 18, top + 672, tr("Ender Pearl Trail", "Smuga perły kresu"), CombatVisuals.pearlTrailEnabled);
        drawOption(context, left + 18, top + 700, tr("Block Highlight", "Podświetlenie bloku"), CombatVisuals.blockHighlightEnabled);
        drawOption(context, left + 18, top + 728, tr("Hit Sound", "Dźwięk trafienia"), HitSoundEffects.enabled);
        drawOption(context, left + 18, top + 784, tr("Custom Crosshair", "Własny celownik"), CrosshairVisuals.enabled);
        drawOption(context, left + 18, top + 812, tr("Player List", "Lista graczy"), PlayerListVisuals.enabled);
        drawOption(context, left + 18, top + 840, tr("Target Highlight", "Podświetlenie celu"), CombatVisuals.targetHighlightEnabled);
        drawOption(context, left + 18, top + 868, tr("Hand Shader", "Shader dłoni"), HandShader.enabled);
        context.drawTextWithShadow(textRenderer, menuText(CrosshairVisuals.getStyleName()), left + 285, top + 786, TEXT);
        context.drawTextWithShadow(textRenderer, menuText(tr("SOUND STYLE", "RODZAJ DŹWIĘKU")), left + 18, top + 756, ACCENT);
        context.drawTextWithShadow(textRenderer, menuText(HitSoundEffects.getStyleName()), left + 285, top + 756, TEXT);
        context.drawTextWithShadow(textRenderer, menuText(tr("ASPECT RATIO", "PROPORCJE EKRANU")), left + 18, top + 894, ACCENT);
        context.drawTextWithShadow(textRenderer, menuText(String.format(java.util.Locale.ROOT, "%.2f:1", aspectRatio)),
                left + panelW - 72, top + 894, TEXT);
        int trackLeft = left + 22;
        int trackRight = left + panelW - 22;
        int trackY = top + 916;
        boolean fullscreen = MinecraftClient.getInstance().getWindow().isFullscreen();
        int knobX = trackLeft + Math.round((MAX_ASPECT - aspectRatio) / (MAX_ASPECT - MIN_ASPECT) * (trackRight - trackLeft));
        int sliderColor = fullscreen ? 0xFF51475A : ACCENT;
        context.fill(trackLeft, trackY, trackRight, trackY + 4, 0xFFE3E7EC);
        context.fill(trackLeft, trackY, knobX, trackY + 4, sliderColor);
        context.fill(knobX - 4, trackY - 4, knobX + 5, trackY + 8, fullscreen ? 0xFF81758B : 0xFFFFC5D9);
        context.drawTextWithShadow(textRenderer, menuText("21:9"), trackLeft, top + 926, MUTED);
        context.drawTextWithShadow(textRenderer, menuText("4:3"), trackRight - 20, top + 926, MUTED);

        String aspectHint = fullscreen ? tr("EXIT FULLSCREEN TO CHANGE RATIO", "WYŁĄCZ PEŁNY EKRAN, ABY ZMIENIĆ") : tr("WINDOWED MODE  •  DRAG TO ADJUST", "TRYB OKIENKOWY  •  PRZECIĄGNIJ");
        context.drawTextWithShadow(textRenderer, menuText(aspectHint), left + 18, top + 948, MUTED);
        context.drawTextWithShadow(textRenderer, menuText(tr("BUILD " + cart3r.client.Cart3rClient.VERSION, "WERSJA " + cart3r.client.Cart3rClient.VERSION)), left + panelW - 100, top + 948, 0xFFE45A9D);
        context.getMatrices().pop();
    }


    /** Animated sakura branches and drifting petals around the white menu. */
    /**
     * Premium Sakura garden backdrop. The trees are deliberately kept at the
     * outer edges so the glass menu remains readable while the blossoms sway.
     */
    private void drawSakuraBackdrop(DrawContext context, long now) {
        // Soft atmospheric halos behind each tree.
        for (int side : new int[]{-1, 1}) {
            int anchorX = side < 0 ? Math.max(12, width / 13) : width - Math.max(12, width / 13);
            int baseY = height + 8;
            int treeHeight = Math.max(150, (int) (height * 0.72f));
            int trunkWidth = Math.max(5, width / 260);

            // A soft rose-moon halo gives the silhouette depth without
            // painting over the readable center of the glass menu.
            int haloWidth = Math.max(18, width / 24);
            for (int layer = 4; layer >= 1; layer--) {
                int halfWidth = haloWidth * layer;
                int haloAlpha = 7 + (5 - layer) * 3;
                context.fill(anchorX - halfWidth, baseY - treeHeight - 28,
                        anchorX + halfWidth, baseY + 2,
                        (haloAlpha << 24) | 0x00F3AFC8);
            }

            // A layered, gently tapered trunk.
            for (int segment = 0; segment < 18; segment++) {
                double t = segment / 18.0;
                int y = baseY - (int) (treeHeight * t);
                int drift = (int) Math.round(Math.sin(now / 1700.0 + t * 2.4 + side) * (3 + 8 * t));
                int x = anchorX + drift;
                int thickness = Math.max(2, trunkWidth - (int) (t * trunkWidth * 0.72));
                context.fill(x - thickness, y - 5, x + thickness + 1, y + 5,
                        segment % 3 == 0 ? 0x806F5660 : 0x996E5960);
                context.fill(x - 1, y - 4, x + 1, y + 4, 0x557F6870);
            }

            // Five sweeping branches create a recognizable Sakura silhouette.
            for (int branch = 0; branch < 5; branch++) {
                double t = 0.34 + branch * 0.125;
                int rootY = baseY - (int) (treeHeight * t);
                int rootX = anchorX + (int) Math.round(Math.sin(now / 1900.0 + branch) * 5);
                int reach = Math.max(34, (int) (width * (0.045 + branch * 0.006)));
                int direction = side < 0 ? 1 : -1;
                for (int step = 0; step < 12; step++) {
                    double p = step / 12.0;
                    int bx = rootX + direction * (int) (reach * p);
                    int by = rootY - (int) (treeHeight * (0.09 * p + 0.045 * Math.sin(p * Math.PI)));
                    int thickness = Math.max(1, trunkWidth / 2 - step / 5);
                    context.fill(bx - thickness, by - thickness, bx + thickness + 1, by + thickness + 1,
                            0xA77B626B);
                }

                // Blossom clusters follow each branch, with a slow natural sway.
                for (int cluster = 0; cluster < 4; cluster++) {
                    double p = 0.28 + cluster * 0.22;
                    double sway = Math.sin(now / 1250.0 + branch * 0.8 + cluster) * 4.0;
                    int cx = rootX + direction * (int) (reach * p) + (int) sway;
                    int cy = rootY - (int) (treeHeight * (0.09 * p + 0.045 * Math.sin(p * Math.PI)));
                    drawSakuraBloom(context, cx, cy, 0.72 + 0.12 * ((branch + cluster) % 3), now, branch * 7 + cluster);
                }
            }

            // Crown blossoms soften the top of the tree.
            int crownY = baseY - treeHeight;
            for (int bloom = 0; bloom < 13; bloom++) {
                double angle = bloom * Math.PI * 2.0 / 13.0;
                int radiusX = Math.max(22, (int) (width * 0.035));
                int radiusY = Math.max(15, (int) (height * 0.055));
                int cx = anchorX + (int) (Math.cos(angle) * radiusX);
                int cy = crownY + (int) (Math.sin(angle) * radiusY);
                drawSakuraBloom(context, cx, cy, 0.85, now, bloom + (side < 0 ? 0 : 20));
            }
        }

        // Floating petals drift diagonally with varied speeds and subtle rotation-like offsets.
        for (int i = 0; i < 34; i++) {
            int speed = 16 + i % 9;
            int x = Math.floorMod(i * 83 + (int) (now / speed), Math.max(1, width));
            int y = Math.floorMod(i * 47 + (int) (now / (speed + 11)), Math.max(1, height));
            double flutter = Math.sin(now / 430.0 + i * 1.37) * (3.0 + i % 4);
            int px = x + (int) Math.round(flutter);
            int alpha = 95 + (int) (65 * ((Math.sin(now / 700.0 + i) + 1.0) * 0.5));
            int color = i % 3 == 0 ? 0x00F5C4D5 : i % 3 == 1 ? 0x00EBAAC2 : 0x00FFF0F5;
            context.fill(px, y, px + 4, y + 2, (alpha << 24) | color);
            context.fill(px + 1, y - 1, px + 3, y + 3, (Math.max(35, alpha - 35) << 24) | color);
        }
    }

    private void drawSakuraBloom(DrawContext context, int centerX, int centerY,
                                  double scale, long now, int seed) {
        int radius = Math.max(2, (int) Math.round(5 * scale));
        int sway = (int) Math.round(Math.sin(now / 1050.0 + seed * 0.73) * 2.0);
        int x = centerX + sway;
        int y = centerY;
        int petal = seed % 4 == 0 ? 0xBFFFEAF1 : seed % 3 == 0 ? 0xCFF4B5C9 : 0xBFE99DB8;
        // Five soft petals and a warm center read as blossoms even at small GUI scales.
        context.fill(x - radius, y - radius / 2, x + 1, y + radius / 2 + 1, petal);
        context.fill(x + 1, y - radius / 2, x + radius + 1, y + radius / 2 + 1, petal);
        context.fill(x - radius / 2, y - radius, x + radius / 2 + 1, y + 1, petal);
        context.fill(x - radius / 2, y + 1, x + radius / 2 + 1, y + radius + 1, petal);
        context.fill(x - 1, y - 1, x + 2, y + 2, 0xDFFFF4D9);
        context.fill(x, y, x + 1, y + 1, 0xFFFFF8E8);
        // A tiny moving glint makes dense blossom clusters feel alive.
        double glint = (Math.sin(now / 560.0 + seed * 1.91) + 1.0) * 0.5;
        if (glint > 0.82) {
            int glintAlpha = (int) (90 + (glint - 0.82) * 450);
            context.fill(x + radius + 1, y - radius, x + radius + 2, y - radius + 1,
                    (Math.min(190, glintAlpha) << 24) | 0x00FFFFFF);
        }
    }

    private void drawVisualSlider(DrawContext context, int left, int y, String label, int value) {
        boolean hovered = renderMouseX >= left + 12 && renderMouseX <= left + 378
                && renderMouseY >= y - 4 && renderMouseY <= y + 22;
        if (hovered) context.fill(left + 12, y - 4, left + 378, y + 25, 0x24E58EAF);
        context.drawTextWithShadow(textRenderer, menuText(label), left + 18, y, ACCENT);
        context.drawTextWithShadow(textRenderer, menuText(value + "%"), left + 340, y, TEXT);
        int x0 = left + 170, x1 = left + 330, yy = y + 15;
        int knob = x0 + Math.round((x1 - x0) * value / 100.0f);
        context.fill(x0, yy, x1, yy + 3, 0xFF59434F);
        context.fill(x0, yy, knob, yy + 3, ACCENT);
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
            context.fill(x - 6, y - 4, x + 360, y + 17, 0x22D68AA6);
            context.fill(x - 6, y - 4, x - 4, y + 17, 0xFFD8B8FF);
        }
        int color = enabled ? 0xFF46515C : 0xFF9AA4AE;
        context.fill(x, y, x + 12, y + 12, enabled ? 0xFFFFA9C8 : 0xFFEDE5EA);
        context.drawTextWithShadow(textRenderer, menuText(enabled ? "✓" : "×"), x + 2, y + 2, TEXT);
        context.drawTextWithShadow(textRenderer, menuText(label), x + 22, y + 2, enabled ? TEXT : MUTED);
        context.drawTextWithShadow(textRenderer, menuText(enabled ? tr("ON", "WŁ.") : tr("OFF", "WYŁ.")), x + 285, y + 2, color);
    }

    private void drawGlassCard(DrawContext context, int x, int y, int cardWidth, int cardHeight, int fill) {
        context.fill(x + 3, y, x + cardWidth - 3, y + cardHeight, fill);
        context.fill(x, y + 3, x + 3, y + cardHeight - 3, fill);
        context.fill(x + cardWidth - 3, y + 3, x + cardWidth, y + cardHeight - 3, fill);
        // Frosted-glass reflections: a bright top edge, a soft inner reflection,
        // a rose-tinted lower rim and a slow highlight travelling across the card.
        context.fill(x + 4, y + 1, x + cardWidth - 4, y + 2, 0x88FFFFFF);
        context.fill(x + 4, y + 2, x + cardWidth - 4, y + 5, 0x1AFFFFFF);
        context.fill(x + 4, y + 6, x + cardWidth - 4, y + 7, 0x14FFB8D0);
        context.fill(x + 3, y + cardHeight - 2, x + cardWidth - 3, y + cardHeight - 1, 0x33FF9DBF);
        context.fill(x + 1, y + 4, x + 2, y + cardHeight - 4, 0x22FFB8D0);
        context.fill(x + cardWidth - 2, y + 4, x + cardWidth - 1, y + cardHeight - 4, 0x22FFB8D0);
        if (cardWidth > 40) {
            long now = System.currentTimeMillis();
            double phase = (now % 5200L) / 5200.0;
            int sweepX = x + 5 + (int) Math.round(phase * (cardWidth - 16));
            context.fill(sweepX, y + 3, Math.min(x + cardWidth - 5, sweepX + 2),
                    y + cardHeight - 3, 0x12FFFFFF);
        }
    }

    private float uiScale() {
        return Math.min(1.0f, Math.min(width / 410.0f, height / 992.0f));
    }

    private double[] toMenuCoordinates(double mouseX, double mouseY) {
        float scale = uiScale();
        float offsetX = (width - 410.0f * scale) * 0.5f;
        float offsetY = (height - 992.0f * scale) * 0.5f;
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
            if (ry >= 282 && ry <= 304 && rx >= 325 && rx <= 382) {
                ChinaHatRenderer.nextWingStyle(); saveSettings(); return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        double scaledMouseX = menuMouse[0];
        double scaledMouseY = menuMouse[1];
        int left = 10;
        int top = 10;

        if (!MinecraftClient.getInstance().getWindow().isFullscreen()
                && scaledMouseY >= top + 912 && scaledMouseY <= top + 940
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
            MinecraftClient.getInstance().setScreen(new Cart3rCheatScreen());
            return true;
        }

        if (scaledMouseY >= top + 10 && scaledMouseY <= top + 27
                && scaledMouseX >= left + 285 && scaledMouseX <= left + 372) {
            polishLanguage = !polishLanguage;
            saveSettings();
            return true;
        }

        if (scaledMouseY >= top + 28 && scaledMouseY <= top + 48
                && scaledMouseX >= left + 210 && scaledMouseX <= left + 372) {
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
        if (scaledMouseY >= top + 428 && scaledMouseY <= top + 450) { if (scaledMouseX >= left + 210) VisualEffectsRenderer.pinkMistEnabled = !VisualEffectsRenderer.pinkMistEnabled; else VisualEffectsRenderer.landingEnabled = !VisualEffectsRenderer.landingEnabled; saveSettings(); return true; }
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
            if (scaledMouseX >= left + 260) CrosshairVisuals.nextStyle();
            else CrosshairVisuals.enabled = !CrosshairVisuals.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 808 && scaledMouseY <= top + 834) {
            PlayerListVisuals.enabled = !PlayerListVisuals.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 836 && scaledMouseY <= top + 862) {
            CombatVisuals.targetHighlightEnabled = !CombatVisuals.targetHighlightEnabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 864 && scaledMouseY <= top + 890) {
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
