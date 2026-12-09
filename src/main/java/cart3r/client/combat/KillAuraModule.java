package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Basic Kill Aura for private/test environments where automated attacks are permitted.
 * Targets players and, when enabled, hostile mobs. Uses normal client interaction APIs.
 */
public final class KillAuraModule {
    public static boolean enabled = false;
    public static boolean hostileMobs = true;
    /** Disables the client-side visibility filter; the server may still reject attacks through blocks. */
    public static boolean throughWalls = false;
    public static float reach = 3.0F;
    public static float rotationSmoothing = 0.24F;

    private KillAuraModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(KillAuraModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;

        PlayerEntity self = client.player;
        double range = Math.max(3.0, Math.min(6.0, reach));
        Box search = self.getBoundingBox().expand(range);
        LivingEntity target = null;
        double nearest = range * range;

        for (LivingEntity candidate : client.world.getEntitiesByClass(
                LivingEntity.class, search, entity -> entity != self && entity.isAlive())) {
            if (candidate.isSpectator() || (!throughWalls && !self.canSee(candidate))) continue;

            boolean isPlayer = candidate instanceof PlayerEntity;
            boolean isHostileMob = hostileMobs && candidate instanceof HostileEntity;
            if (!isPlayer && !isHostileMob) continue;

            if (candidate instanceof PlayerEntity player
                    && (player.isSpectator() || player.isCreative() || player.isTeammate(self))) {
                continue;
            }

            double distance = self.squaredDistanceTo(candidate);
            if (distance > nearest) continue;

            target = candidate;
            nearest = distance;
        }

        if (target == null) return;

        Vec3d aimPoint = target.getBoundingBox().getCenter();
        double dx = aimPoint.x - self.getX();
        double dy = aimPoint.y - self.getEyeY();
        double dz = aimPoint.z - self.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(MathHelper.atan2(dy, horizontal) * (180.0 / Math.PI)));
        float smooth = Math.max(0.08F, Math.min(0.45F, rotationSmoothing));
        self.setYaw(MathHelper.lerpAngleDegrees(smooth, self.getYaw(), yaw));
        self.setPitch(MathHelper.lerp(smooth, self.getPitch(), pitch));

        if (self.getAttackCooldownProgress(0.5F) >= 1.0F) {
            client.interactionManager.attackEntity(self, target);
            self.swingHand(Hand.MAIN_HAND);
        }
    }

    public static void setReach(float value) {
        if (!Float.isFinite(value)) return;
        reach = Math.max(3.0F, Math.min(6.0F, value));
    }
}
