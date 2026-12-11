package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Client-side combat helper for private/test environments where automation is permitted. */
public final class KillAuraModule {
    public enum Mode { SINGLE, SWITCH, MULTI, SILENT_LEGIT, TICK_SNAP, SILENT, LOCK_VIEW, SMOOTH }

    public static boolean enabled = false;
    public static boolean hostileMobs = true;
    public static boolean throughWalls = false;
    public static float reach = 3.0F;
    public static float rotationSmoothing = 0.58F;
    public static Mode mode = Mode.SINGLE;
    public static boolean ultraSpinFocus = false;
    public static float spinSpeed = 1.0F;
    /** Maximum horizontal aim cone in degrees; 180 means targets behind are ignored. */
    public static float maxFov = 180.0F;
    private static LivingEntity cachedTarget;
    private static int targetScanCooldown;
    private static int switchCooldown;
    private static int switchIndex;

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
        List<LivingEntity> targets = new ArrayList<>(client.world.getEntitiesByClass(
                LivingEntity.class, search, entity -> entity != self && isEligibleTarget(self, entity)));
        targets.removeIf(target -> self.squaredDistanceTo(target) > range * range
                || angleTo(self, target) > Math.max(15.0F, Math.min(360.0F, maxFov)) * 0.5F);
        // Prefer the target closest to the player's current view, then break ties by distance.
        targets.sort(Comparator.comparingDouble((LivingEntity target) -> angleTo(self, target))
                .thenComparingDouble(self::squaredDistanceTo));

        if (targets.isEmpty()) {
            cachedTarget = null;
            switchIndex = 0;
            return;
        }

        if (mode == Mode.SWITCH) {
            if (switchCooldown-- <= 0 || cachedTarget == null || !targets.contains(cachedTarget)) {
                switchCooldown = 10;
                switchIndex = (switchIndex + 1) % targets.size();
                cachedTarget = targets.get(switchIndex);
            }
        } else if (mode == Mode.SINGLE || mode == Mode.SILENT_LEGIT || mode == Mode.TICK_SNAP) {
            if (cachedTarget == null || !targets.contains(cachedTarget)) cachedTarget = targets.get(0);
        } else {
            cachedTarget = targets.get(0);
        }

        LivingEntity focus = cachedTarget;
        if (focus == null) return;
        if (mode == Mode.LOCK_VIEW) rotateCameraTo(self, focus, true);
        else if (mode == Mode.SMOOTH) rotateCameraTo(self, focus, false);
        else if (mode != Mode.SILENT_LEGIT) rotateTo(self, focus);

        if (mode == Mode.MULTI) {
            int attacked = 0;
            for (LivingEntity target : targets) {
                if (attacked >= 3) break;
                if (self.getAttackCooldownProgress(0.5F) < 1.0F) break;
                attack(client, self, target);
                attacked++;
            }
        } else if (mode == Mode.SILENT_LEGIT) {
            if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == focus
                    && self.getAttackCooldownProgress(0.5F) >= 1.0F) attack(client, self, focus);
        } else if (self.getAttackCooldownProgress(0.5F) >= 1.0F) {
            attack(client, self, focus);
        }
    }

    private static float angleTo(PlayerEntity self, LivingEntity target) {
        Vec3d delta = target.getBoundingBox().getCenter().subtract(self.getEyePos());
        float targetYaw = (float) (MathHelper.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0F;
        return Math.abs(MathHelper.wrapDegrees(targetYaw - self.getYaw()));
    }

    private static void rotateTo(PlayerEntity self, LivingEntity target) {
        Vec3d aimPoint = target.getBoundingBox().getCenter();
        double dx = aimPoint.x - self.getX();
        double dy = aimPoint.y - self.getEyeY();
        double dz = aimPoint.z - self.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(MathHelper.atan2(dy, horizontal) * (180.0 / Math.PI)));

        // Rotate the rendered player model only. Changing yaw/pitch directly
        // also turns the first-person camera and causes visible camera snapping.
        float currentBodyYaw = self.getBodyYaw();
        float desiredYaw = yaw;
        if (ultraSpinFocus) {
            float spin = Math.max(0.1F, Math.min(5.0F, spinSpeed));
            desiredYaw = currentBodyYaw + spin * 12.0F;
        }
        float nextYaw;
        if (mode == Mode.TICK_SNAP) {
            nextYaw = desiredYaw;
        } else {
            float smooth = Math.max(0.12F, Math.min(0.85F, rotationSmoothing));
            nextYaw = MathHelper.lerpAngleDegrees(smooth, currentBodyYaw, desiredYaw);
        }
        self.setBodyYaw(nextYaw);
        self.setHeadYaw(nextYaw);
    }

    private static void rotateCameraTo(PlayerEntity self, LivingEntity target, boolean instant) {
        Vec3d point = target.getBoundingBox().getCenter();
        double dx = point.x - self.getX(), dy = point.y - self.getEyeY(), dz = point.z - self.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)(MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float)(-(MathHelper.atan2(dy, horizontal) * (180.0 / Math.PI)));
        if (instant) { self.setYaw(yaw); self.setPitch(pitch); }
        else {
            float smooth = Math.max(0.08F, Math.min(0.45F, rotationSmoothing * 0.5F));
            self.setYaw(MathHelper.lerpAngleDegrees(smooth, self.getYaw(), yaw));
            self.setPitch(MathHelper.lerp(smooth, self.getPitch(), pitch));
        }
    }

    private static void attack(MinecraftClient client, PlayerEntity self, LivingEntity target) {
        client.interactionManager.attackEntity(self, target);
        self.swingHand(Hand.MAIN_HAND);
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

    public static void setReach(float value) {
        if (!Float.isFinite(value)) return;
        reach = Math.max(3.0F, Math.min(6.0F, value));
        cachedTarget = null;
        targetScanCooldown = 0;
    }

    public static void setMode(Mode selected) {
        if (selected == null) return;
        mode = selected;
        cachedTarget = null;
        switchIndex = 0;
        switchCooldown = 0;
    }

    public static void cycleMode() {
        setMode(Mode.values()[(mode.ordinal() + 1) % Mode.values().length]);
    }

    public static String getModeName() {
        return switch (mode) {
            case SINGLE -> "SINGLE";
            case SWITCH -> "SWITCH";
            case MULTI -> "MULTI";
            case SILENT_LEGIT -> "SILENT / LEGIT";
            case TICK_SNAP -> "TICK / SNAP";
            case SILENT -> "SILENT (LOCAL)";
            case LOCK_VIEW -> "LOCK VIEW";
            case SMOOTH -> "SMOOTH";
        };
    }
}
