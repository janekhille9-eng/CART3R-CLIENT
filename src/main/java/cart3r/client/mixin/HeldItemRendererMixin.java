package cart3r.client.mixin;

import cart3r.client.visuals.HandShader;
import cart3r.client.visuals.SwordAnimations;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First-person cosmetic rendering hooks. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    /** Hide only the first-person skin arm; held items are rendered separately. */
    private static boolean hideFirstPersonArm = true;

    @Inject(method = "renderArm", at = @At("HEAD"), cancellable = true, require = 0)
    private void cart3r$hideFirstPersonArm(CallbackInfo ci) {
        if (hideFirstPersonArm) ci.cancel();
    }

    @ModifyVariable(method = "renderArm", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private VertexConsumerProvider cart3r$tintFirstPersonArm(VertexConsumerProvider original) {
        return HandShader.enabled ? HandShader.tintProvider(original) : original;
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), require = 0)
    private void cart3r$rollSword(AbstractClientPlayerEntity player, float tickProgress, float pitch,
            Hand hand, float swingProgress, ItemStack stack, float equipProgress,
            MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (!SwordAnimations.enabled || !(stack.getItem() instanceof SwordItem) || SwordAnimations.style < 5) return;

        float degrees = SwordAnimations.rotationDegrees(swingProgress);
        if (Math.abs(degrees) < 0.01f) return;

        // Keep this transform scoped to the held-item render call.
        matrices.push();
        // Pivot near the grip instead of spinning around the camera origin.
        matrices.translate(0.48f, -0.34f, 0.0f);
        switch (SwordAnimations.rotationAxis()) {
            case 1 -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(degrees));
            case 2 -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(degrees));
            default -> matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
        }
        matrices.translate(-0.48f, 0.34f, 0.0f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"), require = 0)
    private void cart3r$restoreSwordMatrix(AbstractClientPlayerEntity player, float tickProgress, float pitch,
            Hand hand, float swingProgress, ItemStack stack, float equipProgress,
            MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (SwordAnimations.enabled && stack.getItem() instanceof SwordItem && SwordAnimations.style >= 5
                && Math.abs(SwordAnimations.rotationDegrees(swingProgress)) >= 0.01f) {
            matrices.pop();
        }
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private float cart3r$animateSwordSwing(float original, AbstractClientPlayerEntity player,
            float tickProgress, float pitch, Hand hand, float swingProgress, ItemStack stack,
            float equipProgress, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        return stack.getItem() instanceof SwordItem ? SwordAnimations.transform(original) : original;
    }
}
