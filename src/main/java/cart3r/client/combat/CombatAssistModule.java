package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Visible, client-side combat helpers for private worlds or servers where
 * automation is explicitly allowed. No packet spoofing or anti-cheat bypass.
 */
public final class CombatAssistModule {
    public static boolean aimAssistEnabled;
    public static boolean triggerBotEnabled;
    public static float aimStrength = 0.22F;
    public static boolean autoSpinEnabled;
    public static float autoSpinSpeed = 8.0F;
    public static boolean noSlowOnHitEnabled;

    private static int previousHurtTime;
    private static Vec3d previousVelocity;

    private CombatAssistModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CombatAssistModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;

        PlayerEntity self = client.player;
        if (autoSpinEnabled) {
            self.bodyYaw = MathHelper.wrapDegrees(self.bodyYaw + autoSpinSpeed);
        }

        if (noSlowOnHitEnabled) {
            Vec3d velocity = self.getVelocity();
            if (self.hurtTime > previousHurtTime && previousVelocity != null) {
                self.setVelocity(previousVelocity.x, velocity.y, previousVelocity.z);
                velocity = self.getVelocity();
            }
            previousHurtTime = self.hurtTime;
            previousVelocity = velocity;
        } else {
            previousHurtTime = self.hurtTime;
            previousVelocity = self.getVelocity();
        }

        if (aimAssistEnabled) applyAimAssist(client, self);
        if (triggerBotEnabled) applyTriggerBot(client, self);
    }

    private static void applyAimAssist(MinecraftClient client, PlayerEntity self) {
        LivingEntity target = null;
        double bestDistance = 4.5 * 4.5;
        for (PlayerEntity candidate : client.world.getPlayers()) {
            if (candidate == self || !candidate.isAlive() || candidate.isSpectator()
                    || candidate.isTeammate(self) || !self.canSee(candidate)) continue;
            double distance = self.squaredDistanceTo(candidate);
            if (distance > bestDistance) continue;

            Vec3d point = candidate.getBoundingBox().getCenter();
            double dx = point.x - self.getX();
            double dy = point.y - self.getEyeY();
            double dz = point.z - self.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
            float pitch = (float) (-(MathHelper.atan2(dy, horizontal) * 180.0 / Math.PI));
            if (Math.abs(MathHelper.wrapDegrees(yaw - self.getYaw())) > 32.0F
                    || Math.abs(pitch - self.getPitch()) > 24.0F) continue;
            target = candidate;
            bestDistance = distance;
        }

        if (target == null) return;
        Vec3d point = target.getBoundingBox().getCenter();
        double dx = point.x - self.getX();
        double dy = point.y - self.getEyeY();
        double dz = point.z - self.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float targetPitch = (float) (-(MathHelper.atan2(dy, horizontal) * 180.0 / Math.PI));
        float strength = Math.max(0.05F, Math.min(0.5F, aimStrength));
        self.setYaw(self.getYaw() + MathHelper.wrapDegrees(targetYaw - self.getYaw()) * strength);
        self.setPitch(self.getPitch() + (targetPitch - self.getPitch()) * strength);
    }

    private static void applyTriggerBot(MinecraftClient client, PlayerEntity self) {
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity target)
                || target == self || !target.isAlive() || !self.canSee(target)
                || self.squaredDistanceTo(target) > 3.2 * 3.2) return;
        if (target instanceof PlayerEntity player
                && (player.isSpectator() || player.isTeammate(self))) return;

        if (self.getAttackCooldownProgress(0.5F) >= 1.0F) {
            client.interactionManager.attackEntity(self, target);
            self.swingHand(Hand.MAIN_HAND);
        }
    }

    public static void setAutoSpinSpeed(float value) {
        if (!Float.isFinite(value)) return;
        autoSpinSpeed = Math.max(1.0F, Math.min(40.0F, value));
    }

    public static void setAimStrength(float value) {
        if (!Float.isFinite(value)) return;
        aimStrength = Math.max(0.05F, Math.min(0.5F, value));
    }
}
