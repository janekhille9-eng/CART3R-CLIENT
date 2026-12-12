package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/**
 * Local-only visual demo. It does not delay, cancel, queue, or modify network packets.
 */
public final class FakeLagSimulator {
    public static boolean enabled = false;
    private static long cycleStartedAt = 0L;
    private static final Identifier HUD_LAYER = Identifier.of("cart3r", "fake_lag_simulator");

    private FakeLagSimulator() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(drawer -> drawer.attachLayerAfter(IdentifiedLayer.CHAT, HUD_LAYER,
                (DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) -> {
            if (!enabled) return;
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;

            long now = System.currentTimeMillis();
            if (cycleStartedAt == 0L) cycleStartedAt = now;
            long phase = (now - cycleStartedAt) % 1600L;
            boolean paused = phase < 450L;
            String label = paused ? "FAKE LAG SIM  •  VISUAL PAUSE" : "FAKE LAG SIM  •  NORMAL";
            int color = paused ? 0xFFFFB45E : 0xFF8FE0B2;
            int x = 8;
            int y = 8;
            int width = client.textRenderer.getWidth(label) + 12;
            context.fill(x, y, x + width, y + 18, 0xB0100C18);
            context.fill(x, y, x + 2, y + 18, color);
            context.drawTextWithShadow(client.textRenderer, Text.literal(label), x + 7, y + 5, color);
        }));
    }
}
