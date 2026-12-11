package cart3r.client.mixin;

import cart3r.client.combat.NoSlowModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents the local attack animation from leaving sprint disabled. */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityNoSlowMixin {
    @Unique
    private boolean cart3r$wasSprintingBeforeAttack;

    @Inject(method = "attack", at = @At("HEAD"))
    private void cart3r$captureSprintBeforeAttack(Entity target, CallbackInfo ci) {
        if ((Object) this == MinecraftClient.getInstance().player && NoSlowModule.enabled) {
            cart3r$wasSprintingBeforeAttack = ((PlayerEntity) (Object) this).isSprinting();
        } else {
            cart3r$wasSprintingBeforeAttack = false;
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void cart3r$restoreSprintAfterAttack(Entity target, CallbackInfo ci) {
        if (cart3r$wasSprintingBeforeAttack && NoSlowModule.enabled
                && (Object) this == MinecraftClient.getInstance().player) {
            ((PlayerEntity) (Object) this).setSprinting(true);
        }
        cart3r$wasSprintingBeforeAttack = false;
    }
}
