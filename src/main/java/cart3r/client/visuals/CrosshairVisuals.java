package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Custom purple first-person crosshair styles. */
public final class CrosshairVisuals {
    public static boolean enabled = false;
    public static int style = 0;
    private static final Identifier HUD_LAYER = Identifier.of("cart3r", "custom_crosshair");
    private static final int COLOR = 0xFFE0C4FF;
    private static final int SHADOW = 0xA0100718;

    private CrosshairVisuals() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(drawer ->
                drawer.attachLayerBefore(IdentifiedLayer.CHAT, HUD_LAYER, CrosshairVisuals::render));
    }

    public static String getStyleName() {
        return switch (style) {
            case 1 -> "DOT";
            case 2 -> "CORNERS";
            default -> "PLUS";
        };
    }

    public static void nextStyle() {
        style = (style + 1) % 3;
    }

    private static void render(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.options.hudHidden
                || !client.options.getPerspective().isFirstPerson()) return;

        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2;
        double pulse = (Math.sin(System.currentTimeMillis() / 260.0) + 1.0) * 0.5;
        int color = blend(0xFFC9A3FF, 0xFFFFC5E8, pulse);
        int gap = 3 + (int) Math.round(pulse * 2.0);

        if (style == 1) {
            int radius = 2 + (int) Math.round(pulse);
            fill(context, cx - radius, cy - radius, cx + radius + 1, cy + radius + 1, color);
            return;
        }
        if (style == 2) {
            int length = 5;
            int thickness = 2;
            int left = cx - gap - length;
            int right = cx + gap + 1;
            int top = cy - gap - length;
            int bottom = cy + gap + 1;
            fill(context, left, top, left + length, top + thickness, color);
            fill(context, left, top, left + thickness, top + length, color);
            fill(context, right, top, right + length, top + thickness, color);
            fill(context, right + length - thickness, top, right + length, top + length, color);
            fill(context, left, bottom + length - thickness, left + length, bottom + length, color);
            fill(context, left, bottom, left + thickness, bottom + length, color);
            fill(context, right, bottom + length - thickness, right + length, bottom + length, color);
            fill(context, right + length - thickness, bottom, right + length, bottom + length, color);
            return;
        }

        int length = 5;
        int thickness = 2;
        fill(context, cx - length - gap, cy - thickness / 2, cx - gap, cy + 1 + thickness / 2, color);
        fill(context, cx + gap + 1, cy - thickness / 2, cx + gap + 1 + length, cy + 1 + thickness / 2, color);
        fill(context, cx - thickness / 2, cy - length - gap, cx + 1 + thickness / 2, cy - gap, color);
        fill(context, cx - thickness / 2, cy + gap + 1, cx + 1 + thickness / 2, cy + gap + 1 + length, color);
        fill(context, cx - 1, cy - 1, cx + 2, cy + 2, color);
    }

    private static int blend(int first, int second, double amount) {
        int a = (int) (((first >>> 24) & 255) * (1.0 - amount) + ((second >>> 24) & 255) * amount);
        int r = (int) (((first >>> 16) & 255) * (1.0 - amount) + ((second >>> 16) & 255) * amount);
        int g = (int) (((first >>> 8) & 255) * (1.0 - amount) + ((second >>> 8) & 255) * amount);
        int bl = (int) ((first & 255) * (1.0 - amount) + (second & 255) * amount);
        return (a << 24) | (r << 16) | (g << 8) | bl;
    }

    private static void fill(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        context.fill(x1 - 2, y1 - 2, x2 + 2, y2 + 2, 0x332D1644);
        context.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, SHADOW);
        context.fill(x1, y1, x2, y2, color);
    }


}
