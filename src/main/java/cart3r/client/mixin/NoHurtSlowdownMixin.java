package cart3r.client.mixin;

import cart3r.client.combat.NoHurtSlowdownModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents the vanilla sprint reset on damage from making the local player lose
 * sprint speed. Normal knockback is intentionally left untouched.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class NoHurtSlowdownMixin {
    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void cart3r$keepSprintAfterDamage(CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;

        if (!NoHurtSlowdownModule.enabled || client.player != player || player.hurtTime <= 0) {
            return;
        }

        if (client.options.sprintKey.isPressed()
                && client.options.forwardKey.isPressed()
                && !player.isSneaking()
                && !player.isUsingItem()) {
            player.setSprinting(true);
        }
    }
}
