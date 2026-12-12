package cart3r.client.mixin;

import cart3r.client.combat.KillAuraModule;
import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Corrects keyboard movement after KillAura changes the client yaw in MoveFix mode. */
@Mixin(Input.class)
public abstract class InputMoveFixMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void cart3r$correctMovementForAuraRotation(CallbackInfo ci) {
        KillAuraModule.applyMovementFix((Input) (Object) this);
    }
}
