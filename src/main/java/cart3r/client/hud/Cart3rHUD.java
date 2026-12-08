package cart3r.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Cart3rHUD {
    public static boolean enabled = true;
    public static boolean showCoordinates = true;
    public static boolean showKeystrokes = true;
    public static boolean showPing = true;
    public static boolean showCPS = true;

    private static final int TEXT = 0xFFF4F0FF;
    private static final int MUTED = 0xFFB7A9C9;
    private static final int PURPLE = 0xFF8D55C7;
    private static final int DEEP = 0xE9090810;
    private static final int EDGE = 0xFF39234F;
    private static final Identifier HUD_LAYER = Identifier.of("cart3r", "client_hud");

    private Cart3rHUD() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerBefore(IdentifiedLayer.CHAT, HUD_LAYER, Cart3rHUD::render));
    }

    private static void render(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.world == null || client.options.hudHidden) return;

        int x = 10;
        int y = 10;
        int width = 166;
        int height = 48 + (showCoordinates ? 14 : 0) + (showPing ? 14 : 0) + (showCPS ? 14 : 0);

        context.fill(x + 3, y, x + width - 3, y + height, DEEP);
        context.fill(x + 1, y + 2, x + 3, y + height - 2, DEEP);
        context.fill(x + width - 3, y + 2, x + width - 1, y + height - 2, DEEP);
        context.fill(x + 3, y, x + width - 3, y + 1, PURPLE);
        context.fill(x + 3, y + height - 1, x + width - 3, y + height, EDGE);
        context.fill(x, y + 4, x + 1, y + height - 4, EDGE);
        context.fill(x + width - 1, y + 4, x + width, y + height - 4, EDGE);

        context.drawTextWithShadow(client.textRenderer, Text.literal("CART3R"), x + 9, y + 7, 0xFFC9A3FF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("COSMIC GLASS  /  1.2"), x + 73, y + 7, MUTED);
        context.fill(x + 8, y + 20, x + width - 8, y + 21, EDGE);
        context.drawTextWithShadow(client.textRenderer, Text.literal("FPS  " + client.getCurrentFps()), x + 9, y + 27, TEXT);

        int lineY = y + 42;
        if (showCoordinates) {
            String xyz = String.format("XYZ  %.1f  /  %.1f  /  %.1f",
                    client.player.getX(), client.player.getY(), client.player.getZ());
            context.drawTextWithShadow(client.textRenderer, Text.literal(xyz), x + 9, lineY, MUTED);
            lineY += 14;
        }

        if (showPing) {
            PlayerListEntry entry = client.getNetworkHandler() == null ? null
                    : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            String ping = entry == null ? "PING  --" : "PING  " + entry.getLatency() + " ms";
            context.drawTextWithShadow(client.textRenderer, Text.literal(ping), x + 9, lineY, MUTED);
            lineY += 14;
        }

        if (showCPS) {
            String cps = "CPS  L " + CPSCounter.getLeftCps() + "  /  R " + CPSCounter.getRightCps();
            context.drawTextWithShadow(client.textRenderer, Text.literal(cps), x + 9, lineY, 0xFFD4B2FF);
        }

        if (showKeystrokes) {
            int kx = x + width + 8;
            drawKey(context, client, kx + 18, y, "W", client.options.forwardKey.isPressed());
            drawKey(context, client, kx, y + 18, "A", client.options.leftKey.isPressed());
            drawKey(context, client, kx + 18, y + 18, "S", client.options.backKey.isPressed());
            drawKey(context, client, kx + 36, y + 18, "D", client.options.rightKey.isPressed());
        }
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y, String label, boolean pressed) {
        context.fill(x, y, x + 16, y + 16, pressed ? 0xE94C286B : 0xD90B0912);
        context.fill(x, y, x + 16, y + 1, pressed ? 0xFFD8B5FF : EDGE);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(label), x + 8, y + 4, TEXT);
    }
}
