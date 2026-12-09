package cart3r.client.gui;

import cart3r.client.hud.Cart3rHUD;
import cart3r.client.visuals.ChinaHatRenderer;
import cart3r.client.visuals.HitSoundEffects;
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
    private static final int PURPLE = 0xFF9B62D5;
    private static final int TEXT = 0xFFF5F0FF;
    private static final int MUTED = 0xFFB9AFC5;
    private static final int PANEL = 0xF00A0910;
    private static final int EDGE = 0xFF49305F;
    private static final float MIN_ASPECT = 4.0f / 3.0f;
    private static final float MAX_ASPECT = 21.0f / 9.0f;
    private static float aspectRatio = 16.0f / 9.0f;
    private static boolean polishLanguage = false;

    public static String tr(String english, String polish) {
        return polishLanguage ? polish : english;
    }

    private boolean draggingAspectSlider;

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
        ChinaHatRenderer.enabled = readBoolean(properties, "visual.chinaHat", ChinaHatRenderer.enabled);
        HitSoundEffects.enabled = readBoolean(properties, "sound.hit.enabled", HitSoundEffects.enabled);
        HitSoundEffects.soundStyle = Math.max(0, Math.min(HitSoundEffects.STYLES.length - 1,
                readInt(properties, "sound.hit.style", HitSoundEffects.soundStyle)));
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
        properties.setProperty("aspectRatio", Float.toString(aspectRatio));
        properties.setProperty("language.polish", Boolean.toString(polishLanguage));
        properties.setProperty("hud.enabled", Boolean.toString(Cart3rHUD.enabled));
        properties.setProperty("hud.coordinates", Boolean.toString(Cart3rHUD.showCoordinates));
        properties.setProperty("hud.keystrokes", Boolean.toString(Cart3rHUD.showKeystrokes));
        properties.setProperty("hud.ping", Boolean.toString(Cart3rHUD.showPing));
        properties.setProperty("hud.cps", Boolean.toString(Cart3rHUD.showCPS));
        properties.setProperty("hud.armor", Boolean.toString(Cart3rHUD.showArmor));
        properties.setProperty("visual.chinaHat", Boolean.toString(ChinaHatRenderer.enabled));
        properties.setProperty("sound.hit.enabled", Boolean.toString(HitSoundEffects.enabled));
        properties.setProperty("sound.hit.style", Integer.toString(HitSoundEffects.soundStyle));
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

        float uiScale = Math.min(1.0f, Math.min(width / 410.0f, height / 464.0f));
        float offsetX = width * 0.5f * (1.0f - uiScale);
        float offsetY = height * 0.5f * (1.0f - uiScale);
        context.getMatrices().push();
        context.getMatrices().translate(offsetX, offsetY, 0.0f);
        context.getMatrices().scale(uiScale, uiScale, 1.0f);

        int panelW = 390;
        int panelH = 444;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        context.fill(left + 4, top, left + panelW - 4, top + panelH, PANEL);
        context.fill(left, top + 5, left + 4, top + panelH - 5, PANEL);
        context.fill(left + panelW - 4, top + 5, left + panelW, top + panelH - 5, PANEL);
        context.fill(left + 4, top, left + panelW - 4, top + 2, PURPLE);
        context.fill(left + 4, top + panelH - 2, left + panelW - 4, top + panelH, EDGE);
        context.fill(left, top + 5, left + 1, top + panelH - 5, EDGE);
        context.fill(left + panelW - 1, top + 5, left + panelW, top + panelH - 5, EDGE);

        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT"), left + 18, top + 17, 0xFFD4B2FF);
        context.drawTextWithShadow(textRenderer, Text.literal("COSMIC GLASS  •  1.21.4"), left + 18, top + 32, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(polishLanguage ? "JĘZYK: PL" : "LANG: EN"),
                left + panelW - 88, top + 17, 0xFFD4B2FF);
        context.fill(left + 18, top + 51, left + panelW - 18, top + 52, EDGE);

        context.drawTextWithShadow(textRenderer, Text.literal(tr("HUD MODULES", "MODUŁY HUD")), left + 18, top + 66, PURPLE);
        drawOption(context, left + 18, top + 88, tr("Main HUD", "Główny HUD"), Cart3rHUD.enabled);
        drawOption(context, left + 18, top + 116, tr("Coordinates", "Koordynaty"), Cart3rHUD.showCoordinates);
        drawOption(context, left + 18, top + 144, tr("Keystrokes", "Klawisze"), Cart3rHUD.showKeystrokes);
        drawOption(context, left + 18, top + 172, tr("Ping", "Ping"), Cart3rHUD.showPing);
        drawOption(context, left + 18, top + 200, tr("CPS Counter", "Licznik CPS"), Cart3rHUD.showCPS);
        drawOption(context, left + 18, top + 228, tr("Armor HUD", "HUD zbroi"), Cart3rHUD.showArmor);

        context.drawTextWithShadow(textRenderer, Text.literal(tr("VISUALS", "WIZUALNE")), left + 18, top + 256, PURPLE);
        drawOption(context, left + 18, top + 276, tr("China Hat", "Chiński kapelusz"), ChinaHatRenderer.enabled);

        drawOption(context, left + 18, top + 304, tr("Hit Sound", "Dźwięk trafienia"), HitSoundEffects.enabled);
        context.drawTextWithShadow(textRenderer, Text.literal(tr("SOUND STYLE", "RODZAJ DŹWIĘKU")), left + 18, top + 332, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(HitSoundEffects.getStyleName()), left + 285, top + 332, TEXT);

        context.drawTextWithShadow(textRenderer, Text.literal(tr("ASPECT RATIO", "PROPORCJE EKRANU")), left + 18, top + 360, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.2f:1", aspectRatio)),
                left + panelW - 72, top + 360, TEXT);
        int trackLeft = left + 22;
        int trackRight = left + panelW - 22;
        int trackY = top + 382;
        boolean fullscreen = MinecraftClient.getInstance().getWindow().isFullscreen();
        int knobX = trackLeft + Math.round((MAX_ASPECT - aspectRatio) / (MAX_ASPECT - MIN_ASPECT) * (trackRight - trackLeft));
        int sliderColor = fullscreen ? 0xFF51475A : PURPLE;
        context.fill(trackLeft, trackY, trackRight, trackY + 4, 0xFF302638);
        context.fill(trackLeft, trackY, knobX, trackY + 4, sliderColor);
        context.fill(knobX - 4, trackY - 4, knobX + 5, trackY + 8, fullscreen ? 0xFF81758B : 0xFFD8B8FF);
        context.drawTextWithShadow(textRenderer, Text.literal("21:9"), trackLeft, top + 392, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal("4:3"), trackRight - 20, top + 392, MUTED);

        String aspectHint = fullscreen ? tr("EXIT FULLSCREEN TO CHANGE RATIO", "WYŁĄCZ PEŁNY EKRAN, ABY ZMIENIĆ") : tr("WINDOWED MODE  •  DRAG TO ADJUST", "TRYB OKIENKOWY  •  PRZECIĄGNIJ");
        context.drawTextWithShadow(textRenderer, Text.literal(aspectHint), left + 18, top + 416, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(tr("BUILD 1.2.1", "WERSJA 1.2.1")), left + panelW - 100, top + 416, 0xFF806B94);
        context.getMatrices().pop();
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawOption(DrawContext context, int x, int y, String label, boolean enabled) {
        int color = enabled ? 0xFFB98AE8 : 0xFF756D80;
        context.fill(x, y, x + 12, y + 12, enabled ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(enabled ? "✓" : "×"), x + 2, y + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal(label), x + 22, y + 2, enabled ? TEXT : MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(enabled ? tr("ON", "WŁ.") : tr("OFF", "WYŁ.")), x + 285, y + 2, color);
    }

    private float uiScale() {
        return Math.min(1.0f, Math.min(width / 410.0f, height / 464.0f));
    }

    private double[] toMenuCoordinates(double mouseX, double mouseY) {
        float scale = uiScale();
        float offsetX = width * 0.5f * (1.0f - scale);
        float offsetY = height * 0.5f * (1.0f - scale);
        return new double[]{(mouseX - offsetX) / scale, (mouseY - offsetY) / scale};
    }

    private void updateAspectFromMouse(double menuX) {
        int left = (width - 390) / 2;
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
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        double[] menuMouse = toMenuCoordinates(mouseX, mouseY);
        double scaledMouseX = menuMouse[0];
        double scaledMouseY = menuMouse[1];
        int left = (width - 390) / 2;
        int top = (height - 444) / 2;

        if (!MinecraftClient.getInstance().getWindow().isFullscreen()
                && scaledMouseY >= top + 372 && scaledMouseY <= top + 400
                && scaledMouseX >= left + 18 && scaledMouseX <= left + 372) {
            draggingAspectSlider = true;
            updateAspectFromMouse(scaledMouseX);
            return true;
        }

        if (scaledMouseY >= top + 10 && scaledMouseY <= top + 44
                && scaledMouseX >= left + 285 && scaledMouseX <= left + 372) {
            polishLanguage = !polishLanguage;
            saveSettings();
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
            ChinaHatRenderer.enabled = !ChinaHatRenderer.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 300 && scaledMouseY <= top + 322) {
            HitSoundEffects.enabled = !HitSoundEffects.enabled;
            saveSettings();
            return true;
        }
        if (scaledMouseY >= top + 328 && scaledMouseY <= top + 352) {
            HitSoundEffects.nextStyle();
            saveSettings();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingAspectSlider && button == 0) {
            updateAspectFromMouse(toMenuCoordinates(mouseX, mouseY)[0]);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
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
