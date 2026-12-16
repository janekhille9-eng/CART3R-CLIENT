package cart3r.client.mixin;

import cart3r.client.visuals.PurpleFog;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the CART3R purple tint and a world-wide distance fog profile. */
@Mixin(BackgroundRenderer.class)
public abstract class PurpleFogMixin {
    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void cart3r$tintFog(Camera camera, float tickDelta, ClientWorld world,
                                       int clampedViewDistance, float skyDarkness,
                                       CallbackInfoReturnable<Vector4f> cir) {
        if (!PurpleFog.enabled || cir.getReturnValue() == null) return;
        Vector4f color = new Vector4f(cir.getReturnValue());
        float strength = Math.max(0.0f, Math.min(1.0f, PurpleFog.strength));
        color.lerp(new Vector4f(0.66f, 0.40f, 0.88f, color.w), strength);
        cir.setReturnValue(color);
    }
    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void cart3r$extendWorldFog(Camera camera, @Coerce Object fogType,
                                              Vector4f color, float viewDistance,
                                              boolean thickenFog, float tickDelta,
                                              CallbackInfoReturnable<Fog> cir) {
        if (!PurpleFog.enabled || cir.getReturnValue() == null) return;

        Fog original = cir.getReturnValue();
        // Bring the fog into the visible world instead of tinting only the
        // distant vanilla fog boundary. Preserve denser vanilla fluid/status fog.
        float targetEnd = Math.max(24.0f, viewDistance * 0.82f);
        float end = Math.min(original.end(), targetEnd);
        float start = Math.min(original.start(), end * 0.34f);
        if (end < original.end() || start < original.start()) {
            cir.setReturnValue(new Fog(start, end, original.shape(),
                    original.red(), original.green(), original.blue(), original.alpha()));
        }
    }

}
