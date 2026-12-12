package cart3r.client.mixin;

import cart3r.client.combat.NoSlowdownModule;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Disables vanilla item-use movement slowdown when the module is enabled. */
@Mixin(ClientPlayerEntity.class)
public abstract class NoSlowdownMixin {
    @Inject(method = "shouldSlowDown", at = @At("HEAD"), cancellable = true)
    private void cart3r$disableItemUseSlowdown(CallbackInfoReturnable<Boolean> cir) {
        if (NoSlowdownModule.enabled) cir.setReturnValue(false);
    }
}
