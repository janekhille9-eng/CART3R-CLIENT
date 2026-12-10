package cart3r.client.mixin;

import cart3r.client.hud.GlassHud;
import cart3r.client.visuals.CrosshairVisuals;
import cart3r.client.visuals.PlayerListVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces selected vanilla HUD elements with CART3R visual modules. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void cart3r$replaceVanillaCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (CrosshairVisuals.enabled && client.player != null && !client.options.hudHidden
                && client.options.getPerspective().isFirstPerson()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderPlayerList", at = @At("HEAD"), cancellable = true)
    private void cart3r$replacePlayerList(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (PlayerListVisuals.enabled) {
            PlayerListVisuals.render(context);
            ci.cancel();
        }
    }

    // Hide vanilla hearts/armor/hunger and the XP bar when GlassHud draws its own bars.
    // require = 0: if a method name differs in your mappings the mod still loads
    // (the vanilla bars then simply stay visible instead of crashing the game).
    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true, require = 0)
    private void cart3r$hideVanillaStatusBars(DrawContext context, CallbackInfo ci) {
        if (GlassHud.replacesStatusBars()) ci.cancel();
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true, require = 0)
    private void cart3r$hideVanillaXpBar(DrawContext context, int x, CallbackInfo ci) {
        if (GlassHud.replacesStatusBars()) ci.cancel();
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void cart3r$hideVanillaXpLevel(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (GlassHud.replacesStatusBars()) ci.cancel();
    }
}
