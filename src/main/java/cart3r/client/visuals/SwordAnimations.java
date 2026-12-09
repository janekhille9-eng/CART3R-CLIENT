package cart3r.client.visuals;

/**
 * First-person sword swing curves. The mixin only changes the vanilla swing
 * progress for sword stacks; it never rotates the player arm or the camera.
 */
public final class SwordAnimations {
    public static boolean enabled = true;
    /** 0 vanilla, 1 smooth, 2 snap, 3 heavy, 4 arc. */
    public static int style = 1;

    private SwordAnimations() {}

    public static String getStyleName() {
        return switch (style) {
            case 0 -> "VANILLA";
            case 2 -> "SNAP";
            case 3 -> "HEAVY";
            case 4 -> "ARC";
            default -> "SMOOTH";
        };
    }

    public static void nextStyle() { style = (style + 1) % 5; }

    /** Eases only the sword's vanilla swing phase; no matrix rotation is applied. */
    public static float transform(float progress) {
        if (!enabled || style == 0) return progress;
        float p = clamp(progress);
        return switch (style) {
            case 2 -> 1.0f - (float)Math.pow(1.0f - p, 4.0);
            case 3 -> (float)Math.pow(p, 2.1);
            case 4 -> clamp(p + (float)Math.sin(p * Math.PI) * 0.12f);
            default -> clamp(p + (float)Math.sin(p * Math.PI) * 0.08f);
        };
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
