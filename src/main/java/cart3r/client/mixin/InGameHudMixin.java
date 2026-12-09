package cart3r.client.mixin;

import cart3r.client.visuals.CrosshairVisuals;
import cart3r.client.visuals.PlayerListVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the vanilla reticle only while the CART3R reticle is enabled. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    @Inject(method = "renderPlayerList", at = @At("HEAD"), cancellable = true)
    private void cart3r$replacePlayerList(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (PlayerListVisuals.enabled) {
            PlayerListVisuals.render(context);
            ci.cancel();
        }
    }

    private void cart3r$replaceVanillaCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (CrosshairVisuals.enabled && client.player != null && !client.options.hudHidden
                && client.options.getPerspective().isFirstPerson()) {
            ci.cancel();
        }
    }
}
