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
        // Deliberately distinct swing envelopes: each preset changes the timing
        // curve across the complete 0..1 swing instead of applying a barely visible offset.
        return switch (style) {
            case 2 -> 1.0f - (float)Math.pow(1.0f - p, 5.0);       // quick snap
            case 3 -> (float)Math.pow(p, 2.65);                   // weighty follow-through
            case 4 -> clamp(p + (float)Math.sin(p * Math.PI) * 0.22f); // wide arc
            default -> p * p * (3.0f - 2.0f * p);                // smooth ease-in/out
        };
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
