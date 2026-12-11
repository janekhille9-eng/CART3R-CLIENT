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
import java.util.concurrent.ThreadLocalRandom;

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
    public static float rotationSmoothing = 0.18F;
    public enum RotationMode {
        STANDARD("Standard"), NONE("None"), SNAP("Snap"),
        STRAFE_MOVEFIX("Strafe / MoveFix"), RANDOM_NOISE("Random / Noise"),
        PACKET_BLATANT("Packet / Blatant");
        private final String displayName;
        RotationMode(String displayName) { this.displayName = displayName; }
        public String displayName() { return displayName; }
    }
    public static RotationMode rotationMode = RotationMode.STANDARD;
    private static float restoreYaw;
    private static float restorePitch;
    private static boolean restoreViewNextTick;
    private static LivingEntity cachedTarget;
    private static int targetScanCooldown;

    private KillAuraModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(KillAuraModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;

        PlayerEntity self = client.player;
        if (restoreViewNextTick) {
            self.setYaw(restoreYaw);
            self.setPitch(restorePitch);
            restoreViewNextTick = false;
        }
        double range = Math.max(3.0, Math.min(6.0, reach));
        Box search = self.getBoundingBox().expand(range);
        LivingEntity target = cachedTarget;
        boolean rescan = targetScanCooldown-- <= 0 || !isValidTarget(client, self, target, range);
        if (rescan) {
            targetScanCooldown = 2; // Refresh target selection every third tick to reduce entity scans.
            cachedTarget = null;
            double nearest = range * range;
            for (LivingEntity candidate : client.world.getEntitiesByClass(
                    LivingEntity.class, search, entity -> entity != self && entity.isAlive())) {
                if (!isEligibleTarget(self, candidate)) continue;
                double distance = self.squaredDistanceTo(candidate);
                if (distance > nearest) continue;
                cachedTarget = candidate;
                nearest = distance;
            }
            target = cachedTarget;
        }
        if (target == null) return;

        Vec3d aimPoint = target.getBoundingBox().getCenter();
        double dx = aimPoint.x - self.getX();
        double dy = aimPoint.y - self.getEyeY();
        double dz = aimPoint.z - self.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(MathHelper.atan2(dy, horizontal) * (180.0 / Math.PI)));
        boolean attackReady = self.getAttackCooldownProgress(0.5F) >= 1.0F;
        RotationMode mode = rotationMode == null ? RotationMode.STANDARD : rotationMode;
        if (mode != RotationMode.NONE) {
            float desiredYaw = yaw;
            float desiredPitch = pitch;
            if (mode == RotationMode.RANDOM_NOISE) {
                desiredYaw += ThreadLocalRandom.current().nextFloat(-1.6F, 1.6F);
                desiredPitch += ThreadLocalRandom.current().nextFloat(-1.2F, 1.2F);
            }
            if (mode == RotationMode.SNAP && attackReady) {
                restoreYaw = self.getYaw();
                restorePitch = self.getPitch();
                self.setYaw(desiredYaw);
                self.setPitch(desiredPitch);
                restoreViewNextTick = true;
            } else if (mode != RotationMode.SNAP) {
                float smooth = Math.max(0.08F, Math.min(0.45F, rotationSmoothing));
                self.setYaw(MathHelper.lerpAngleDegrees(smooth, self.getYaw(), desiredYaw));
                self.setPitch(MathHelper.lerp(smooth, self.getPitch(), desiredPitch));
            }
        }

        if (attackReady) {
            // Normal interaction API only; server-side reach and packet validation remain authoritative.
            client.interactionManager.attackEntity(self, target);
            self.swingHand(Hand.MAIN_HAND);
        }
    }

    private static boolean isValidTarget(MinecraftClient client, PlayerEntity self,
                                         LivingEntity target, double range) {
        return target != null && target.isAlive()
                && client.world.getEntityById(target.getId()) == target
                && self.squaredDistanceTo(target) <= range * range
                && isEligibleTarget(self, target);
    }

    private static boolean isEligibleTarget(PlayerEntity self, LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive() || candidate.isSpectator()
                || (!throughWalls && !self.canSee(candidate))) return false;
        boolean isPlayer = candidate instanceof PlayerEntity;
        boolean isHostileMob = hostileMobs && candidate instanceof HostileEntity;
        if (!isPlayer && !isHostileMob) return false;
        return !(candidate instanceof PlayerEntity player
                && (player.isSpectator() || player.isCreative() || player.isTeammate(self)));
    }

    public static void cycleRotationMode() {
        RotationMode[] modes = RotationMode.values();
        int next = ((rotationMode == null ? 0 : rotationMode.ordinal()) + 1) % modes.length;
        rotationMode = modes[next];
    }

    public static void setReach(float value) {
        if (!Float.isFinite(value)) return;
        reach = Math.max(3.0F, Math.min(6.0F, value));
        cachedTarget = null;
        targetScanCooldown = 0;
    }
}
