package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

/** Cosmetic body spin. Camera yaw and pitch remain untouched. */
public final class SpinModule {
    public static boolean enabled = false;
    /** Degrees per client tick; clamped to keep the control predictable. */
    public static float speed = 8.0F;

    private SpinModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SpinModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.currentScreen != null) return;
        float step = MathHelper.clamp(speed, 0.5F, 30.0F);
        float bodyYaw = MathHelper.wrapDegrees(client.player.getBodyYaw() + step);
        client.player.setBodyYaw(bodyYaw);
        client.player.setHeadYaw(bodyYaw);
        client.player.setPrevBodyYaw(bodyYaw);
        client.player.setPrevHeadYaw(bodyYaw);
    }
}
