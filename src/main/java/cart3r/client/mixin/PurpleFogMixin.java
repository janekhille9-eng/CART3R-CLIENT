package cart3r.client.mixin;

import cart3r.client.visuals.PurpleFog;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies a subtle purple tint to vanilla world fog. */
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
}
