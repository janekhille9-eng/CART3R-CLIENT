package cart3r.client.mixin;

import cart3r.client.visuals.HandShader;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Tints only the arm's vertex stream, leaving held item textures untouched. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @ModifyVariable(method = "renderArm", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private VertexConsumerProvider cart3r$tintFirstPersonArm(VertexConsumerProvider original) {
        return HandShader.enabled ? HandShader.tintProvider(original) : original;
    }
}
