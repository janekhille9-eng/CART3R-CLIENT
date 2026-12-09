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
        if (style == 1) {
            fill(context, cx - 1, cy - 1, cx + 2, cy + 2);
            return;
        }
        if (style == 2) {
            int length = 5;
            int gap = 3;
            int thickness = 2;
            int left = cx - gap - length;
            int right = cx + gap + 1;
            int top = cy - gap - length;
            int bottom = cy + gap + 1;
            fill(context, left, top, left + length, top + thickness);
            fill(context, left, top, left + thickness, top + length);
            fill(context, right, top, right + length, top + thickness);
            fill(context, right + length - thickness, top, right + length, top + length);
            fill(context, left, bottom + length - thickness, left + length, bottom + length);
            fill(context, left, bottom, left + thickness, bottom + length);
            fill(context, right, bottom + length - thickness, right + length, bottom + length);
            fill(context, right + length - thickness, bottom, right + length, bottom + length);
            return;
        }

        int gap = 3;
        int length = 5;
        int thickness = 2;
        fill(context, cx - length - gap, cy - thickness / 2, cx - gap, cy + 1 + thickness / 2);
        fill(context, cx + gap + 1, cy - thickness / 2, cx + gap + 1 + length, cy + 1 + thickness / 2);
        fill(context, cx - thickness / 2, cy - length - gap, cx + 1 + thickness / 2, cy - gap);
        fill(context, cx - thickness / 2, cy + gap + 1, cx + 1 + thickness / 2, cy + gap + 1 + length);
        fill(context, cx - 1, cy - 1, cx + 2, cy + 2);
    }

    private static void fill(DrawContext context, int x1, int y1, int x2, int y2) {
        context.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, SHADOW);
        context.fill(x1, y1, x2, y2, COLOR);
    }


}
