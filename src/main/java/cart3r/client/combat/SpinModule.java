package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

/** Cosmetic local-player spin. Speed is expressed in degrees per second. */
public final class SpinModule {
    public static boolean enabled;
    public static float speed = 720.0F;

    private SpinModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!enabled || client.player == null || client.currentScreen != null
                    || !Float.isFinite(speed)) return;
            float step = Math.max(30.0F, Math.min(1800.0F, speed)) / 20.0F;
            client.player.setYaw(client.player.getYaw() + step);
        });
    }

    public static void setSpeed(float value) {
        if (Float.isFinite(value)) speed = Math.max(30.0F, Math.min(1800.0F, value));
    }
}
