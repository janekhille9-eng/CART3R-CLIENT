package cart3r.client.visuals;

import cart3r.client.mixin.GameRendererAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

/** Keeps the complete CART3R post-processing chain enabled while in a world. */
public final class ShaderEffects {
    private static boolean applied;

    private ShaderEffects() {}

    public static void tick(MinecraftClient client) {
        if (client.world == null) {
            applied = false;
            return;
        }
        if (applied) return;

        ((GameRendererAccessor) (Object) client.gameRenderer)
                .cart3r$setPostProcessor(Identifier.of("cart3r", "cart3r_visuals"));
        applied = true;
    }
}
