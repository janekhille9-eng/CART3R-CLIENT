package cart3r.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public class Cart3rHUD {

    private static final int PURPLE = 0xFFB44CFF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int PANEL = 0xB010101A;

    public static void register() {
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            render(drawContext);
        });
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        int x = 10;
        int y = 10;
        int width = 112;
        int height = 55;

        // Cosmic Glass panel
        context.fill(x, y, x + width, y + height, PANEL);
        context.fill(x, y, x + width, y + 2, PURPLE);
        context.fill(x, y, x + 2, y + height, PURPLE);

        // Client name
        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("CART3R CLIENT"),
                x + 8,
                y + 7,
                PURPLE
        );

        // FPS
        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("FPS: " + MinecraftClient.getCurrentFps()),
                x + 8,
                y + 22,
                WHITE
        );

        // Coordinates
        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("XYZ: " +
                        (int) client.player.getX() + " " +
                        (int) client.player.getY() + " " +
                        (int) client.player.getZ()),
                x + 8,
                y + 37,
                WHITE
        );
    }
}
