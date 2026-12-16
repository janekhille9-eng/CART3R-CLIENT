package cart3r.client.mixin;

import cart3r.client.visuals.AutoSpinModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies the cosmetic Auto Spin to the local player's rendered body only. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void cart3r$autoSpin(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (AutoSpinModule.enabled && entity == MinecraftClient.getInstance().player) {
            state.bodyYaw = AutoSpinModule.modelYaw();
        }
    }
}
