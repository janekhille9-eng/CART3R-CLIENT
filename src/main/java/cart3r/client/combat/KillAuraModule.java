package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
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
    public enum RotationMode { NONE, SNAP, STRAFE_MOVEFIX, RANDOM_NOISE, SPIN, PACKET_BLATANT }
    /** Local third-person body spin speed in degrees per client tick; camera yaw is untouched. */
    public static float spinSpeed = 12.0F;
    public static RotationMode rotationMode = RotationMode.SNAP;

    public static void cycleRotationMode() {
        RotationMode[] modes = RotationMode.values();
        rotationMode = modes[(rotationMode.ordinal() + 1) % modes.length];
    }

    public static String getRotationModeName() {
        return switch (rotationMode) {
            case NONE -> "None";
            case SNAP -> "Snap";
            case STRAFE_MOVEFIX -> "Strafe / MoveFix";
            case RANDOM_NOISE -> "Random / Noise";
            case SPIN -> "Spin";
            case PACKET_BLATANT -> "Packet / Blatant";
        };
    }
    private static LivingEntity cachedTarget;
    private static int targetScanCooldown;
    private static volatile float movementFixYawDelta;
    private static float spinAngle;
    private static boolean wasSpinning;

    private KillAuraModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(KillAuraModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) {
            if (client.player != null && wasSpinning) {
                client.player.bodyYaw = client.player.getYaw();
                spinAngle = 0.0F;
                wasSpinning = false;
            }
            cachedTarget = null;
            targetScanCooldown = 0;
            movementFixYawDelta = 0.0F;
            return;
        }

        PlayerEntity self = client.player;
        if (rotationMode == RotationMode.SPIN) {
            // Accumulate a visual body angle relative to the camera yaw; never touch yaw/pitch.
            spinAngle = MathHelper.wrapDegrees(spinAngle + spinSpeed);
            self.bodyYaw = MathHelper.wrapDegrees(self.getYaw() + spinAngle);
            wasSpinning = true;
        } else if (wasSpinning) {
            self.bodyYaw = self.getYaw();
            spinAngle = 0.0F;
            wasSpinning = false;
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
        movementFixYawDelta = 0.0F;
        if (rotationMode == RotationMode.NONE) {
            if (client.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit
                    && hit.getEntity() instanceof LivingEntity living
                    && isValidTarget(client, self, living, range)) {
                target = living;
            } else {
                return;
            }
        }
        if (target == null) { movementFixYawDelta = 0.0F; return; }
        movementFixYawDelta = 0.0F;

        Vec3d aimPoint = target.getBoundingBox().getCenter();
        double dx = aimPoint.x - self.getX();
        double dy = aimPoint.y - self.getEyeY();
        double dz = aimPoint.z - self.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(MathHelper.atan2(dy, horizontal) * (180.0 / Math.PI)));
        float oldYaw = self.getYaw();
        float oldPitch = self.getPitch();
        float smooth = Math.max(0.02F, Math.min(1.0F, rotationSmoothing));
        switch (rotationMode) {
            case NONE -> {
                // NONE is deliberately aim-free: only attack the entity already under the crosshair.
            }
            case SNAP -> {
                self.setYaw(yaw);
                self.setPitch(pitch);
            }
            case STRAFE_MOVEFIX -> {
                float nextYaw = MathHelper.lerpAngleDegrees(smooth, oldYaw, yaw);
                self.setYaw(nextYaw);
                self.setPitch(MathHelper.clamp(MathHelper.lerp(smooth, oldPitch, pitch), -90.0F, 90.0F));
                movementFixYawDelta = MathHelper.wrapDegrees(nextYaw - oldYaw);
            }
            case SPIN -> {
                // Cosmetic body-only spin is applied above; camera rotation remains unchanged.
            }
            case RANDOM_NOISE -> {
                double noiseYaw = ThreadLocalRandom.current().nextDouble(-1.0, 1.0);
                double noisePitch = ThreadLocalRandom.current().nextDouble(-0.75, 0.75);
                self.setYaw(MathHelper.lerpAngleDegrees(smooth, oldYaw, yaw) + (float) noiseYaw);
                self.setPitch(MathHelper.clamp(MathHelper.lerp(smooth, oldPitch, pitch)
                        + (float) noisePitch, -90.0F, 90.0F));
            }
            case PACKET_BLATANT -> {
                // Keep the camera untouched; the server rotation is sent immediately before the attack.
            }
        }

        boolean aligned;
        if (rotationMode == RotationMode.NONE || rotationMode == RotationMode.SPIN) {
            aligned = client.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit
                    && hit.getEntity() == target;
        } else if (rotationMode == RotationMode.PACKET_BLATANT) {
            aligned = true;
        } else {
            float yawError = Math.abs(MathHelper.wrapDegrees(yaw - self.getYaw()));
            float pitchError = Math.abs(pitch - self.getPitch());
            aligned = yawError <= 8.0F && pitchError <= 8.0F;
        }

        if (aligned && self.getAttackCooldownProgress(0.5F) >= 1.0F) {
            if (rotationMode == RotationMode.PACKET_BLATANT && client.getNetworkHandler() != null) {
                client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                        yaw, pitch, self.isOnGround(), false));
            }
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

    /** Applies the yaw delta from the previous aura rotation to preserve the original world-space movement. */
    public static void applyMovementFix(Input input) {
        if (!enabled || rotationMode != RotationMode.STRAFE_MOVEFIX || input == null
                || Math.abs(movementFixYawDelta) < 0.001F) return;
        double radians = Math.toRadians(movementFixYawDelta);
        float sideways = input.movementSideways;
        float forward = input.movementForward;
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        input.movementSideways = sideways * cos + forward * sin;
        input.movementForward = -sideways * sin + forward * cos;
    }

    public static void setReach(float value) {
        if (!Float.isFinite(value)) return;
        reach = Math.max(3.0F, Math.min(6.0F, value));
        cachedTarget = null;
        targetScanCooldown = 0;
    }

    public static void setSpinSpeed(float value) {
        if (!Float.isFinite(value)) return;
        spinSpeed = Math.max(1.0F, Math.min(45.0F, value));
    }

    public static void setRotationSmoothing(float value) {
        if (!Float.isFinite(value)) return;
        rotationSmoothing = Math.max(0.02F, Math.min(1.0F, value));
    }
}
