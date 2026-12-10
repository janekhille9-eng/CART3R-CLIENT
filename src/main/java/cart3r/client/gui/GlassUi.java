package cart3r.client.gui;

import net.minecraft.client.gui.DrawContext;

/** Shared purple "glass" drawing helpers used by the HUD and every CART3R screen. */
public final class GlassUi {
    public static final int ACCENT = 0xFFA66BFF;
    public static final int TEXT = 0xFFF4F0FF;
    public static final int MUTED = 0xFFB59CE0;
    public static final int DIM = 0xFF8A7AA8;
    public static final int FILL = 0xD0130B24;
    public static final int TRACK = 0xFF2A1B45;

    private GlassUi() {}

    /** Glass panel: soft purple glow, dark translucent body, faint top highlight, light rim. */
    public static void glass(DrawContext c, int x, int y, int w, int h, int r) {
        rounded(c, x - 3, y - 3, w + 6, h + 6, r + 3, 0x0C9B5CFF);
        rounded(c, x - 2, y - 2, w + 4, h + 4, r + 2, 0x149B5CFF);
        rounded(c, x - 1, y - 1, w + 2, h + 2, r + 1, 0x289B5CFF);
        rounded(c, x, y, w, h, r, FILL);
        rounded(c, x + 2, y + 2, w - 4, Math.max(2, (h - 4) / 2), Math.max(1, r - 2), 0x12FFFFFF);
        outline(c, x, y, w, h, r, 0xB0B07BFF);
    }

    /** Smaller inner card (no glow) used to group rows inside a panel. */
    public static void card(DrawContext c, int x, int y, int w, int h, int fill) {
        rounded(c, x, y, w, h, 5, fill);
        outline(c, x, y, w, h, 5, 0x55A66BFF);
    }

    /** Horizontal slider with gradient fill and a round-ish knob. */
    public static void slider(DrawContext c, int x0, int x1, int y, float amount) {
        float a = Math.max(0.0F, Math.min(1.0F, amount));
        int knob = x0 + Math.round((x1 - x0) * a);
        c.fill(x0, y, x1, y + 4, TRACK);
        if (knob > x0) c.fillGradient(x0, y, knob, y + 4, 0xFFC9A3FF, 0xFF7A3DD8);
        c.fill(knob - 3, y - 3, knob + 4, y + 7, 0x40A66BFF);
        c.fill(knob - 2, y - 2, knob + 3, y + 6, 0xFFE6D4FF);
    }

    /** Dark violet gradient with slowly drifting, twinkling particles. */
    public static void backdrop(DrawContext c, int w, int h, long now) {
        c.fillGradient(0, 0, w, h, 0xF0160A2A, 0xF005020D);
        for (int i = 0; i < 64; i++) {
            int sx = Math.floorMod(i * 97 + 31 + (int) (now / (i % 3 == 0 ? 180L : 320L)), Math.max(1, w));
            int sy = Math.floorMod(i * 53 + 17 + (int) (now / (i % 4 == 0 ? 520L : 900L)), Math.max(1, h));
            int size = (i % 9 == 0) ? 2 : 1;
            double pulse = (Math.sin(now / 420.0 + i * 1.7) + 1.0) * 0.5;
            int alpha = 45 + (int) (110 * pulse);
            int rgb = i % 4 == 0 ? 0xC9A3FF : 0x8F5BE0;
            c.fill(sx, sy, sx + size, sy + size, (alpha << 24) | rgb);
        }
    }

    /** Filled rectangle with rounded corners built from horizontal strips. */
    public static void rounded(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int inset = inset(r, i);
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    /** 1px outline following the same rounded shape as {@link #rounded}. */
    public static void outline(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            c.fill(x, y, x + w, y + 1, color);
            c.fill(x, y + h - 1, x + w, y + h, color);
            c.fill(x, y + 1, x + 1, y + h - 1, color);
            c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
            return;
        }
        int top = inset(r, 0);
        c.fill(x + top, y, x + w - top, y + 1, color);
        c.fill(x + top, y + h - 1, x + w - top, y + h, color);
        c.fill(x, y + r, x + 1, y + h - r, color);
        c.fill(x + w - 1, y + r, x + w, y + h - r, color);
        for (int i = 1; i < r; i++) {
            int in = inset(r, i);
            int span = Math.max(1, inset(r, i - 1) - in);
            c.fill(x + in, y + i, x + in + span, y + i + 1, color);
            c.fill(x + w - in - span, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - 1 - i, x + in + span, y + h - i, color);
            c.fill(x + w - in - span, y + h - 1 - i, x + w - in, y + h - i, color);
        }
    }

    private static int inset(int r, int row) {
        double d = r - row - 0.5;
        return r - (int) Math.round(Math.sqrt(r * r - d * d));
    }
}
