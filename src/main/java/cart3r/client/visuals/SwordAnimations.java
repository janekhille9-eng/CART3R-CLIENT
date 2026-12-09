package cart3r.client.visuals;

/** First-person sword swing profiles and real pivoted item rotations. */
public final class SwordAnimations {
    public static boolean enabled = true;
    /** 0 vanilla, 1 smooth, 2 snap, 3 heavy, 4 arc, 5 roll, 6 flip, 7 twist, 8 double roll, 9 flourish. */
    public static int style = 5;

    private SwordAnimations() {}

    public static String getStyleName() {
        return switch (style) {
            case 0 -> "VANILLA";
            case 2 -> "SNAP";
            case 3 -> "HEAVY";
            case 4 -> "ARC";
            case 5 -> "ROLL";
            case 6 -> "FLIP";
            case 7 -> "TWIST";
            case 8 -> "DOUBLE ROLL";
            case 9 -> "FLOURISH";
            default -> "SMOOTH";
        };
    }

    public static void nextStyle() { style = (style + 1) % 10; }

    public static float transform(float progress) {
        if (!enabled || style == 0) return progress;
        float p = clamp(progress);
        return switch (style) {
            case 2 -> 1.0f - (float)Math.pow(1.0f - p, 5.0);
            case 3 -> (float)Math.pow(p, 2.35);
            case 4 -> clamp(p + (float)Math.sin(p * Math.PI) * 0.24f);
            case 5, 6, 7, 8 -> p * p * (3.0f - 2.0f * p);
            case 9 -> clamp(p + (float)Math.sin(p * Math.PI * 2.0) * 0.10f);
            default -> clamp(p + (float)Math.sin(p * Math.PI) * 0.16f);
        };
    }

    /** Rotation in degrees, applied around the grip so the blade visibly tumbles and settles. */
    public static float rotationDegrees(float progress) {
        if (!enabled || style < 5) return 0.0f;
        float eased = transform(progress);
        return switch (style) {
            case 5 -> 360.0f * eased;       // complete roll, returns to its starting pose
            case 6 -> 360.0f * eased;       // end-over-end flip
            case 7 -> 360.0f * eased;       // side twist
            case 8 -> 720.0f * eased;       // double roll
            case 9 -> 540.0f * eased + (float)Math.sin(progress * Math.PI) * 35.0f;
            default -> 0.0f;
        };
    }

    /** 0 = Z roll, 1 = X flip, 2 = Y twist. */
    public static int rotationAxis() {
        return switch (style) {
            case 6 -> 1;
            case 7 -> 2;
            default -> 0;
        };
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
