package cart3r.client.mixin;

import cart3r.client.combat.BacktrackModule;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Inject(method = "onEntity", at = @At("HEAD"), cancellable = true)
    private void cart3r$backtrackRelative(EntityS2CPacket packet, CallbackInfo ci) {
        if (BacktrackModule.shouldDelay(packet)) ci.cancel();
    }

    @Inject(method = "onEntityPositionSync", at = @At("HEAD"), cancellable = true)
    private void cart3r$backtrackAbsolute(EntityPositionSyncS2CPacket packet, CallbackInfo ci) {
        if (BacktrackModule.shouldDelay(packet)) ci.cancel();
    }
}
