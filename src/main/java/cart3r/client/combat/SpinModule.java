package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

/** Cosmetic third-person body rotation; camera yaw and pitch remain unchanged. */
public final class SpinModule {
    public static boolean enabled = false;
    /** Rotation added to the body yaw per client tick, clamped to 1..45 degrees. */
    public static float speed = 12.0F;
    /** False = clockwise, true = counter-clockwise. */
    public static boolean reverse = false;
    private static float accumulatedAngle;
    private static boolean wasActive;

    private SpinModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SpinModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null) {
            accumulatedAngle = 0.0F;
            wasActive = false;
            return;
        }
        if (!enabled) {
            if (wasActive) client.player.bodyYaw = client.player.getYaw();
            accumulatedAngle = 0.0F;
            wasActive = false;
            return;
        }
        accumulatedAngle = MathHelper.wrapDegrees(accumulatedAngle + (reverse ? -speed : speed));
        client.player.bodyYaw = MathHelper.wrapDegrees(client.player.getYaw() + accumulatedAngle);
        wasActive = true;
    }

    public static void setSpeed(float value) {
        if (Float.isFinite(value)) speed = Math.max(1.0F, Math.min(45.0F, value));
    }
}
