package cart3r.client.visuals;

/** Client-side first-person sword swing timing presets. */
public final class SwordAnimations {
    public static boolean enabled = true;
    /** 0 vanilla, 1 smooth, 2 quick snap, 3 heavy, 4 arc. */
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

    public static float transform(float progress) {
        if (!enabled || style == 0) return progress;
        float p = Math.max(0.0f, Math.min(1.0f, progress));
        return switch (style) {
            case 2 -> 1.0f - (float)Math.pow(1.0f - p, 3.0);
            case 3 -> (float)Math.pow(p, 1.65);
            case 4 -> Math.max(0.0f, Math.min(1.0f, p + (float)Math.sin(p * Math.PI) * 0.12f));
            default -> p * p * (3.0f - 2.0f * p);
        };
    }
}
