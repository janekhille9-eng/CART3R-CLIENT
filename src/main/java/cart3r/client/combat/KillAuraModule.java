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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client-side combat automation for single-player/private test worlds or servers
 * that explicitly permit it. Uses ordinary Fabric/Minecraft interaction APIs;
 * it does not spoof packets or attempt to bypass server-side checks.
 */
public final class KillAuraModule {
    public enum TargetMode { SINGLE, SWITCH, MULTI }
    public enum RotationMode { LEGIT, SILENT }
    public enum TimingMode { TICK, SNAP }
    public enum TargetPriority { CROSSHAIR, DISTANCE, LOW_HEALTH }

    public static boolean enabled = false;
    public static boolean hostileMobs = true;
    /** Kept as an opt-in visibility filter setting; servers still validate attacks. */
    public static boolean throughWalls = false;
    public static float reach = 3.0F;
    public static float rotationSmoothing = 0.18F;
    public static TargetMode targetMode = TargetMode.SINGLE;
    public static RotationMode rotationMode = RotationMode.LEGIT;
    public static TimingMode timingMode = TimingMode.TICK;
    public static TargetPriority targetPriority = TargetPriority.CROSSHAIR;
    /** Number of client ticks to stay on each target in Switch mode. */
    public static int switchDelayTicks = 8;

    private static LivingEntity lockedTarget;
    private static int switchTicks;
    private static int switchIndex;
    private static int multiIndex;

    private KillAuraModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(KillAuraModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) {
            return;
        }

        PlayerEntity self = client.player;
        double range = Math.max(3.0, Math.min(6.0, reach));
        Box search = self.getBoundingBox().expand(range);
        List<LivingEntity> targets = new ArrayList<>(client.world.getEntitiesByClass(
                LivingEntity.class, search,
                entity -> entity != self && isEligibleTarget(self, entity)));
        targets.sort(Comparator.comparingDouble(target -> targetScore(self, target)));
        if (targets.isEmpty()) {
            lockedTarget = null;
            switchTicks = 0;
            multiIndex = 0;
            return;
        }

        LivingEntity target = chooseTarget(targets);
        if (target == null) return;

        if (rotationMode == RotationMode.LEGIT) {
            rotateToward(self, target, timingMode == TimingMode.SNAP);
        }
        // Silent deliberately leaves the rendered camera untouched. The normal
        // entity interaction is still subject to the server's reach/validation.
        if (self.getAttackCooldownProgress(0.5F) >= 1.0F) {
            client.interactionManager.attackEntity(self, target);
            self.swingHand(Hand.MAIN_HAND);
            if (targetMode == TargetMode.MULTI && !targets.isEmpty()) {
                multiIndex = (targets.indexOf(target) + 1) % targets.size();
            }
        }
    }

    private static double targetScore(PlayerEntity self, LivingEntity target) {
        double distance = self.squaredDistanceTo(target);
        return switch (targetPriority) {
            case CROSSHAIR -> angularError(self, target) * 0.035 + distance * 0.012;
            case DISTANCE -> distance;
            case LOW_HEALTH -> target.getHealth() / Math.max(1.0f, target.getMaxHealth()) * 8.0 + distance * 0.002;
        };
    }

    private static double angularError(PlayerEntity self, LivingEntity target) {
        Vec3d point = target.getBoundingBox().getCenter();
        double dx=point.x-self.getX(), dy=point.y-self.getEyeY(), dz=point.z-self.getZ();
        double horizontal=Math.sqrt(dx*dx+dz*dz);
        float wantedYaw=(float)(MathHelper.atan2(dz,dx)*(180.0/Math.PI))-90.0F;
        float wantedPitch=(float)(-(MathHelper.atan2(dy,horizontal)*(180.0/Math.PI)));
        double yaw=Math.abs(MathHelper.wrapDegrees(wantedYaw-self.getYaw()));
        double pitch=Math.abs(wantedPitch-self.getPitch());
        return yaw*yaw + pitch*pitch*0.7;
    }
    private static LivingEntity chooseTarget(List<LivingEntity> targets) {
        switch (targetMode) {
            case SWITCH -> {
                if (lockedTarget == null || !targets.contains(lockedTarget)) {
                    switchIndex = 0;
                    lockedTarget = targets.get(0);
                    switchTicks = 0;
                } else if (targets.size() > 1 && ++switchTicks >= Math.max(1, switchDelayTicks)) {
                    switchIndex = (targets.indexOf(lockedTarget) + 1) % targets.size();
                    lockedTarget = targets.get(switchIndex);
                    switchTicks = 0;
                }
                return lockedTarget;
            }
            case MULTI -> {
                if (multiIndex >= targets.size()) multiIndex = 0;
                return targets.get(multiIndex);
            }
            case SINGLE -> {
                if (lockedTarget == null || !targets.contains(lockedTarget)) {
                    lockedTarget = targets.get(0);
                }
                return lockedTarget;
            }
            default -> {
                return targets.get(0);
            }
        }
    }

    private static void rotateToward(PlayerEntity self, LivingEntity target, boolean snap) {
        Vec3d point = target.getBoundingBox().getCenter();
        double dx = point.x - self.getX();
        double dy = point.y - self.getEyeY();
        double dz = point.z - self.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(MathHelper.atan2(dy, horizontal) * (180.0 / Math.PI)));
        if (snap) {
            self.setYaw(yaw);
            self.setPitch(pitch);
            return;
        }
        float smooth = Math.max(0.05F, Math.min(0.5F, rotationSmoothing));
        self.setYaw(MathHelper.lerpAngleDegrees(smooth, self.getYaw(), yaw));
        self.setPitch(MathHelper.lerp(smooth, self.getPitch(), pitch));
    }

    private static boolean isEligibleTarget(PlayerEntity self, LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive() || candidate.isSpectator()
                || (!throughWalls && !self.canSee(candidate))) return false;
        if (candidate instanceof PlayerEntity player) {
            return !player.isCreative() && !player.isSpectator() && !player.isTeammate(self);
        }
        return hostileMobs && candidate instanceof HostileEntity;
    }

    public static void setReach(float value) {
        if (!Float.isFinite(value)) return;
        reach = Math.max(3.0F, Math.min(6.0F, value));
        lockedTarget = null;
    }

    public static void cycleTargetMode() {
        targetMode = TargetMode.values()[(targetMode.ordinal() + 1) % TargetMode.values().length];
        lockedTarget = null;
        switchTicks = 0;
        multiIndex = 0;
    }

    public static void cycleRotationMode() {
        rotationMode = rotationMode == RotationMode.LEGIT ? RotationMode.SILENT : RotationMode.LEGIT;
    }

    public static void cycleTimingMode() {
        timingMode = timingMode == TimingMode.TICK ? TimingMode.SNAP : TimingMode.TICK;
    }

    public static void cycleTargetPriority() {
        targetPriority = TargetPriority.values()[(targetPriority.ordinal()+1)%TargetPriority.values().length];
        lockedTarget = null;
    }
}
