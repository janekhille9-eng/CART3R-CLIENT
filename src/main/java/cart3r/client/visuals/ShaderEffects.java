package cart3r.client.visuals;

import cart3r.client.mixin.GameRendererAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

/** Client-side selector for the bundled 1.21.4 post-processing chains. */
public final class ShaderEffects {
    private static final String[] EFFECTS = { "purple_grade", "bloom", "chromatic" };
    private static int active = -1;

    private ShaderEffects() {}

    public static void cycle() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        active = (active + 1) % EFFECTS.length;
        ((GameRendererAccessor) (Object) client.gameRenderer)
                .cart3r$setPostProcessor(Identifier.of("cart3r", EFFECTS[active]));
    }

    public static void disable() {
        MinecraftClient client = MinecraftClient.getInstance();
        client.gameRenderer.clearPostProcessor();
        active = -1;
    }
}
