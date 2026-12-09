package cart3r.client.mixin;

import cart3r.client.visuals.HandShader;
import cart3r.client.visuals.SwordAnimations;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tints only the arm's vertex stream, leaving held item textures untouched. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    /** Hide only the first-person skin arm; held items are rendered separately. */
    public static boolean hideFirstPersonArm = true;

    @Inject(method = "renderArm", at = @At("HEAD"), cancellable = true)
    private void cart3r$hideFirstPersonArm(CallbackInfo ci) {
        if (hideFirstPersonArm) ci.cancel();
    }

    @ModifyVariable(method = "renderArm", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private VertexConsumerProvider cart3r$tintFirstPersonArm(VertexConsumerProvider original) {
        return HandShader.enabled ? HandShader.tintProvider(original) : original;
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float cart3r$animateSwordSwing(float original, AbstractClientPlayerEntity player,
            float tickProgress, float pitch, Hand hand, float swingProgress, ItemStack stack,
            float equipProgress, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        return stack.getItem() instanceof SwordItem ? SwordAnimations.transform(original) : original;
    }
}
