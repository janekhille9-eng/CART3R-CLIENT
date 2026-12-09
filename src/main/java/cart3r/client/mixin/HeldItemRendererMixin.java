package cart3r.client.mixin;

import cart3r.client.visuals.HandShader;
import cart3r.client.visuals.SwordAnimations;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Optional first-person cosmetic hooks. Sword timing is adjusted through the
 * vanilla swing path only; no extra matrix transform can rotate the arm/camera.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @ModifyVariable(method = "renderArm", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private VertexConsumerProvider cart3r$tintFirstPersonArm(VertexConsumerProvider original) {
        return HandShader.enabled ? HandShader.tintProvider(original) : original;
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private float cart3r$animateSwordSwing(float original, net.minecraft.client.network.AbstractClientPlayerEntity player,
            float tickProgress, float pitch, net.minecraft.util.Hand hand, float swingProgress, ItemStack stack,
            float equipProgress, net.minecraft.client.util.math.MatrixStack matrices,
            VertexConsumerProvider consumers, int light) {
        return stack.getItem() instanceof SwordItem ? SwordAnimations.transform(original) : original;
    }
}
