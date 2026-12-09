package cart3r.client.gui;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Small local profile store for independent CART3R visual configurations. */
public final class ProfileManager {
    private static final String[] NAMES = {"DEFAULT", "COMBAT", "VISUAL"};
    private static int activeProfile;

    private ProfileManager() {}

    public static String getActiveName() {
        return NAMES[activeProfile];
    }

    public static void loadInto(Properties settings) {
        activeProfile = clamp(parse(settings.getProperty("profile.active"), activeProfile));
        Path file = profilePath(activeProfile);
        if (Files.isRegularFile(file)) {
            Properties saved = new Properties();
            try (InputStream input = Files.newInputStream(file)) {
                saved.load(input);
                for (String key : saved.stringPropertyNames()) {
                    if (!"profile.active".equals(key)) settings.setProperty(key, saved.getProperty(key));
                }
            } catch (IOException | IllegalArgumentException exception) {
                System.err.println("[CART3R CLIENT] Could not load profile " + getActiveName() + ": " + exception.getMessage());
            }
        } else if (activeProfile != 0) {
            applyPreset(settings, activeProfile);
        }
        settings.setProperty("profile.active", Integer.toString(activeProfile));
    }

    public static void addActiveProperty(Properties settings) {
        settings.setProperty("profile.active", Integer.toString(activeProfile));
    }

    public static void saveSnapshot(Properties settings) {
        settings.setProperty("profile.active", Integer.toString(activeProfile));
        Path file = profilePath(activeProfile);
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                settings.store(output, "CART3R CLIENT profile: " + getActiveName());
            }
        } catch (IOException exception) {
            System.err.println("[CART3R CLIENT] Could not save profile " + getActiveName() + ": " + exception.getMessage());
        }
    }

    public static void cycle() {
        Cart3rClickScreen.saveSettings();
        activeProfile = (activeProfile + 1) % NAMES.length;
        Path config = FabricLoader.getInstance().getConfigDir().resolve("cart3r-client.properties");
        Properties settings = new Properties();
        if (Files.isRegularFile(config)) {
            try (InputStream input = Files.newInputStream(config)) {
                settings.load(input);
            } catch (IOException | IllegalArgumentException exception) {
                System.err.println("[CART3R CLIENT] Could not switch profile: " + exception.getMessage());
            }
        }
        settings.setProperty("profile.active", Integer.toString(activeProfile));
        try {
            Files.createDirectories(config.getParent());
            try (OutputStream output = Files.newOutputStream(config)) {
                settings.store(output, "CART3R CLIENT settings");
            }
        } catch (IOException exception) {
            System.err.println("[CART3R CLIENT] Could not select profile: " + exception.getMessage());
            return;
        }
        Cart3rClickScreen.loadSettings();
        Cart3rClickScreen.saveSettings();
    }

    private static Path profilePath(int index) {
        return FabricLoader.getInstance().getConfigDir()
                .resolve("cart3r-client-profiles")
                .resolve(NAMES[index].toLowerCase() + ".properties");
    }

    private static int parse(String value, int fallback) {
        try { return Integer.parseInt(value); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(NAMES.length - 1, value));
    }

    private static void applyPreset(Properties p, int profile) {
        if (profile == 1) {
            set(p, "hud.enabled", true); set(p, "hud.coordinates", true);
            set(p, "hud.keystrokes", true); set(p, "hud.ping", true);
            set(p, "hud.cps", true); set(p, "hud.armor", true);
            set(p, "visual.chinaHat", true); set(p, "visual.trails", true);
            set(p, "visual.speed", false); set(p, "visual.damage", true);
            set(p, "visual.circle", true); set(p, "visual.jump", true);
            set(p, "visual.landing", true); set(p, "visual.targetRender", true);
            set(p, "visual.pearlTrail", true); set(p, "visual.blockHighlight", true);
            set(p, "visual.targetHighlight", true);
            set(p, "visual.handShader", true);
            set(p, "visual.customCrosshair", true); set(p, "visual.playerList", true);
            set(p, "sound.hit.enabled", true); p.setProperty("sound.hit.style", "1");
            p.setProperty("visual.particles", "75"); p.setProperty("visual.trailLength", "80");
            p.setProperty("visual.circleSize", "55"); p.setProperty("visual.animationSpeed", "65");
            p.setProperty("visual.intensity", "85");
        } else if (profile == 2) {
            set(p, "hud.enabled", true); set(p, "hud.coordinates", true);
            set(p, "hud.keystrokes", false); set(p, "hud.ping", false);
            set(p, "hud.cps", false); set(p, "hud.armor", false);
            set(p, "visual.chinaHat", true); set(p, "visual.trails", true);
            set(p, "visual.speed", true); set(p, "visual.damage", false);
            set(p, "visual.circle", true); set(p, "visual.jump", true);
            set(p, "visual.landing", true); set(p, "visual.targetRender", false);
            set(p, "visual.pearlTrail", true); set(p, "visual.blockHighlight", true);
            set(p, "visual.targetHighlight", true);
            set(p, "visual.handShader", true);
            set(p, "visual.customCrosshair", false); set(p, "visual.playerList", false);
            set(p, "sound.hit.enabled", false);
            p.setProperty("visual.particles", "90"); p.setProperty("visual.trailLength", "90");
            p.setProperty("visual.circleSize", "70"); p.setProperty("visual.animationSpeed", "75");
            p.setProperty("visual.intensity", "90");
        }
    }

    private static void set(Properties properties, String key, boolean value) {
        properties.setProperty(key, Boolean.toString(value));
    }
}
