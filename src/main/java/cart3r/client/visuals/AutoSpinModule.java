package cart3r.client.visuals;

/**
 * Cosmetic "auto spin": rotates the local player's rendered body. The value is only used by
 * the renderer on this client; it is never written to the player entity or sent to a server.
 */
public final class AutoSpinModule {
    public static boolean enabled = false;
    /** Spin speed in degrees per tick. */
    public static float speed = 18.0F;

    private AutoSpinModule() {}

    public static void setSpeed(float value) {
        if (!Float.isFinite(value)) return;
        speed = Math.max(2.0F, Math.min(45.0F, value));
    }

    /** Body yaw in degrees used for the local player's model while the module is on. */
    public static float modelYaw() {
        double ticks = System.currentTimeMillis() / 50.0;
        return (float) ((ticks * speed) % 360.0);
    }
}
