package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Basic Kill Aura for private/test environments where automated attacks are permitted.
 * Targets players and, when enabled, hostile mobs. Uses normal client interaction APIs.
 */
public final class KillAuraModule {
    public static boolean enabled = false;
    public static boolean hostileMobs = true;
    public static float reach = 3.0F;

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
            if (candidate.isSpectator() || !self.canSee(candidate)) continue;

            boolean isPlayer = candidate instanceof PlayerEntity;
            boolean isHostileMob = hostileMobs && candidate instanceof HostileEntity;
            if (!isPlayer && !isHostileMob) continue;

            if (candidate instanceof PlayerEntity player
                    && (player.isSpectator() || player.isCreative() || player.isTeammate(self))) {
                continue;
            }

            double distance = self.squaredDistanceTo(candidate);
            if (distance > nearest) continue;

            Vec3d aimPoint = candidate.getBoundingBox().getCenter();
            float targetYaw = (float) (MathHelper.atan2(aimPoint.z - self.getZ(),
                    aimPoint.x - self.getX()) * (180.0 / Math.PI)) - 90.0F;
            float targetPitch = (float) (-(MathHelper.atan2(
                    aimPoint.y - self.getEyeY(),
                    Math.sqrt(Math.pow(aimPoint.x - self.getX(), 2)
                            + Math.pow(aimPoint.z - self.getZ(), 2))) * (180.0 / Math.PI)));

            float yawDelta = Math.abs(MathHelper.wrapDegrees(targetYaw - self.getYaw()));
            float pitchDelta = Math.abs(targetPitch - self.getPitch());
            if (yawDelta > 75.0F || pitchDelta > 65.0F) continue;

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
        self.setYaw(yaw);
        self.setPitch(pitch);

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
