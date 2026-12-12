package cart3r.client.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;

/**
 * Safe fallback for SILVER MIRROR.
 *
 * The 1.21.4 private ShaderProgramKeys registry accessor was being applied
 * during client startup. Avoid touching that internal registry: the trail
 * renderer already has a chrome/pink geometry path which remains available
 * when framebuffer sampling is disabled.
 */
public final class MirrorTrailShader {
    private MirrorTrailShader() {}

    /** Deliberately do not register a private Minecraft shader key at startup. */
    public static void register() {
        // The visual renderer falls back to its built-in chrome ribbon.
    }

    /** Framebuffer capture is disabled until a stable public shader registration API is used. */
    public static boolean capture(MinecraftClient client) {
        return false;
    }

    /** Consume any pending buffer safely if a caller still reaches this method. */
    public static void draw(BufferBuilder builder, MinecraftClient client) {
        builder.endNullable();
    }
}
