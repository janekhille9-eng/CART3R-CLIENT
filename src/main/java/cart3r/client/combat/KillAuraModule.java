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
    public static boolean targetPlayers = true;
    public static boolean hostileMobs = true;
    public static float reach = 3.0F;
    public static float rotationSmoothing = 0.35F;
    /** Minimum vanilla attack cooldown progress required before an attack is sent. */
    public static float attackCooldownThreshold = 1.0F;
    public static float fovDegrees = 180.0F;
    public enum TargetPriority { NEAREST, LOWEST_HEALTH, SMALLEST_ANGLE }
    public static TargetPriority targetPriority = TargetPriority.SMALLEST_ANGLE;
    public enum RotationMode {
        STANDARD("Smooth"), INSTANT("Instant"), NONE("None");
        private final String displayName;
        RotationMode(String displayName) { this.displayName = displayName; }
        public String displayName() { return displayName; }
    }
    public static RotationMode rotationMode = RotationMode.STANDARD;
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
        double range = Math.max(3.0, Math.min(6.0, reach));
        Box search = self.getBoundingBox().expand(range);
        LivingEntity target = cachedTarget;
        boolean rescan = targetScanCooldown-- <= 0 || !isValidTarget(client, self, target, range);
        if (rescan) {
            targetScanCooldown = 1; // Refresh target selection every other tick for more responsive switching.
            cachedTarget = null;
            double bestScore = Double.POSITIVE_INFINITY;
            for (LivingEntity candidate : client.world.getEntitiesByClass(
                    LivingEntity.class, search, entity -> entity != self && entity.isAlive())) {
                if (!isEligibleTarget(self, candidate) || !isInsideFov(self, candidate)) continue;
                double score = targetScore(self, candidate);
                if (score >= bestScore) continue;
                cachedTarget = candidate;
                bestScore = score;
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
        boolean attackReady = self.getAttackCooldownProgress(0.5F) >= Math.max(0.1F, Math.min(1.0F, attackCooldownThreshold));
        RotationMode mode = rotationMode == null ? RotationMode.STANDARD : rotationMode;
        // Standard mode visibly turns the player's view toward the target.
        // None leaves camera rotation untouched; no hidden or packet-level rotation modes exist.
        if (mode == RotationMode.STANDARD) {
            float smooth = Math.max(0.05F, Math.min(0.45F, rotationSmoothing));
            self.setYaw(MathHelper.lerpAngleDegrees(smooth, self.getYaw(), yaw));
            self.setPitch(MathHelper.lerp(smooth, self.getPitch(), pitch));
        } else if (mode == RotationMode.INSTANT) {
            self.setYaw(yaw);
            self.setPitch(pitch);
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
                && isEligibleTarget(self, target) && isInsideFov(self, target);
    }

    private static boolean isInsideFov(PlayerEntity self, LivingEntity target) {
        Vec3d point = target.getBoundingBox().getCenter();
        double dx = point.x - self.getX();
        double dz = point.z - self.getZ();
        float targetYaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        return Math.abs(MathHelper.wrapDegrees(targetYaw - self.getYaw())) <= Math.max(5.0F, Math.min(360.0F, fovDegrees)) * 0.5F;
    }

    private static double targetScore(PlayerEntity self, LivingEntity target) {
        TargetPriority priority = targetPriority == null ? TargetPriority.NEAREST : targetPriority;
        double distance = self.squaredDistanceTo(target);
        return switch (priority) {
            case LOWEST_HEALTH -> target.getHealth() * 1000.0 + distance;
            case SMALLEST_ANGLE -> {
                Vec3d point = target.getBoundingBox().getCenter();
                double dx = point.x - self.getX(), dz = point.z - self.getZ();
                float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                yield Math.abs(MathHelper.wrapDegrees(yaw - self.getYaw())) * 1000.0 + distance;
            }
            default -> distance;
        };
    }

    private static boolean isEligibleTarget(PlayerEntity self, LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive() || candidate.isSpectator()
                || !self.canSee(candidate)) return false;
        boolean isPlayer = targetPlayers && candidate instanceof PlayerEntity;
        boolean isHostileMob = hostileMobs && candidate instanceof HostileEntity;
        if (!isPlayer && !isHostileMob) return false;
        return !(candidate instanceof PlayerEntity player
                && (player.isSpectator() || player.isCreative() || player.isTeammate(self)));
    }

    public static void setTargetPlayers(boolean value) {
        targetPlayers = value;
        cachedTarget = null;
        targetScanCooldown = 0;
    }

    public static void cycleRotationMode() {
        RotationMode[] modes = RotationMode.values();
        int next = ((rotationMode == null ? 0 : rotationMode.ordinal()) + 1) % modes.length;
        rotationMode = modes[next];
    }

    public static void cycleTargetPriority() {
        TargetPriority[] values = TargetPriority.values();
        int next = ((targetPriority == null ? 0 : targetPriority.ordinal()) + 1) % values.length;
        targetPriority = values[next];
        cachedTarget = null;
        targetScanCooldown = 0;
    }

    public static void setFov(float value) {
        if (!Float.isFinite(value)) return;
        fovDegrees = Math.max(10.0F, Math.min(360.0F, value));
        cachedTarget = null;
        targetScanCooldown = 0;
    }

    public static void setAttackCooldownThreshold(float value) {
        if (!Float.isFinite(value)) return;
        attackCooldownThreshold = Math.max(0.1F, Math.min(1.0F, value));
    }

    public static void setRotationSmoothing(float value) {
        if (!Float.isFinite(value)) return;
        rotationSmoothing = Math.max(0.05F, Math.min(0.45F, value));
    }

    public static void setReach(float value) {
        if (!Float.isFinite(value)) return;
        reach = Math.max(3.0F, Math.min(6.0F, value));
        cachedTarget = null;
        targetScanCooldown = 0;
    }
}
