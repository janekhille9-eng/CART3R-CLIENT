package cart3r.client.visuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persists the standalone Pink Sky and Target ESP settings. */
public final class PinkVisualSettings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cart3r-pink-visuals.properties");
    private PinkVisualSettings() {}
    public static void load() {
        if (!Files.isRegularFile(FILE)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
            PinkSkyEffects.enabled = Boolean.parseBoolean(p.getProperty("sky.enabled", Boolean.toString(PinkSkyEffects.enabled)));
            PinkSkyEffects.intensity = clamp(p.getProperty("sky.intensity"), PinkSkyEffects.intensity);
            PinkSkyEffects.volumetricFog = bool(p, "sky.volumetricFog", PinkSkyEffects.volumetricFog);
            PinkSkyEffects.godRays = bool(p, "sky.godRays", PinkSkyEffects.godRays);
            PinkSkyEffects.nebulaParticles = bool(p, "sky.nebulaParticles", PinkSkyEffects.nebulaParticles);
            PinkSkyEffects.liquidFog = bool(p, "sky.liquidFog", PinkSkyEffects.liquidFog);
            PinkSkyEffects.pinkBloom = bool(p, "sky.pinkBloom", PinkSkyEffects.pinkBloom);
            PinkSkyEffects.quality = Math.min(2, clamp(p.getProperty("sky.quality"), PinkSkyEffects.quality));
            TargetESP.enabled = Boolean.parseBoolean(p.getProperty("targetEsp.enabled", Boolean.toString(TargetESP.enabled)));
            TargetESP.showHealth = Boolean.parseBoolean(p.getProperty("targetEsp.health", Boolean.toString(TargetESP.showHealth)));
        } catch (IOException e) {
            System.err.println("[CART3R CLIENT] Could not load pink visual settings: " + e.getMessage());
        }
    }
    public static void save() {
        Properties p = new Properties();
        p.setProperty("sky.enabled", Boolean.toString(PinkSkyEffects.enabled));
        p.setProperty("sky.intensity", Integer.toString(PinkSkyEffects.intensity));
        p.setProperty("sky.volumetricFog", Boolean.toString(PinkSkyEffects.volumetricFog));
        p.setProperty("sky.godRays", Boolean.toString(PinkSkyEffects.godRays));
        p.setProperty("sky.nebulaParticles", Boolean.toString(PinkSkyEffects.nebulaParticles));
        p.setProperty("sky.liquidFog", Boolean.toString(PinkSkyEffects.liquidFog));
        p.setProperty("sky.pinkBloom", Boolean.toString(PinkSkyEffects.pinkBloom));
        p.setProperty("sky.quality", Integer.toString(PinkSkyEffects.quality));
        p.setProperty("targetEsp.enabled", Boolean.toString(TargetESP.enabled));
        p.setProperty("targetEsp.health", Boolean.toString(TargetESP.showHealth));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) { p.store(out, "CART3R Pink Visual settings"); }
        } catch (IOException e) {
            System.err.println("[CART3R CLIENT] Could not save pink visual settings: " + e.getMessage());
        }
    }
    private static boolean bool(Properties p, String key, boolean fallback) { return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(fallback))); }
    private static int clamp(String value, int fallback) {
        try { return Math.max(0, Math.min(100, Integer.parseInt(value))); }
        catch (NumberFormatException ignored) { return fallback; }
    }
}
