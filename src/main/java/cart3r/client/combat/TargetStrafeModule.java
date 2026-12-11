package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Circles a nearby visible player while the user is actively moving. */
public final class TargetStrafeModule {
    public static boolean enabled;
    public static double radius = 2.4;
    public static double speed = 0.045;
    public static boolean reverseDirection = false;
    private static int direction = 1;
    private static int lastTargetId = -1;
    private static final double TARGET_RANGE = 8.0;

    private TargetStrafeModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(TargetStrafeModule::tick);
    }

    private static boolean isValidTarget(PlayerEntity player, PlayerEntity candidate) {
        return candidate != player && candidate.isAlive() && !candidate.isSpectator()
                && !candidate.isCreative() && !candidate.isTeammate(player) && player.canSee(candidate);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.currentScreen != null || client.player.isSpectator()
                || client.player.hasVehicle()) return;

        var player = client.player;
        boolean moving = client.options.forwardKey.isPressed() || client.options.backKey.isPressed()
                || client.options.leftKey.isPressed() || client.options.rightKey.isPressed();
        if (!moving) return;

        // Keep orbit focus stable instead of jumping between equally-near players each tick.
        PlayerEntity target = null;
        if (lastTargetId != -1) {
            for (PlayerEntity candidate : client.world.getPlayers()) {
                if (candidate.getId() == lastTargetId && isValidTarget(player, candidate)
                        && player.squaredDistanceTo(candidate) <= TARGET_RANGE * TARGET_RANGE) {
                    target = candidate;
                    break;
                }
            }
        }
        if (target == null) {
            double nearest = TARGET_RANGE * TARGET_RANGE;
            for (PlayerEntity candidate : client.world.getPlayers()) {
                if (!isValidTarget(player, candidate)) continue;
                double distance = player.squaredDistanceTo(candidate);
                if (distance < nearest) {
                    nearest = distance;
                    target = candidate;
                }
            }
        }
        if (target == null) {
            lastTargetId = -1;
            return;
        }

        if (lastTargetId != target.getId()) {
            lastTargetId = target.getId();
            direction = 1;
        }
        if (player.horizontalCollision) direction = -direction;
        int orbitDirection = reverseDirection ? -direction : direction;

        Vec3d away = player.getPos().subtract(target.getPos()).multiply(1.0, 0.0, 1.0);
        double distance = away.length();
        if (distance < 0.001) return;
        Vec3d radial = away.normalize();
        Vec3d tangent = new Vec3d(-radial.z, 0.0, radial.x).multiply(orbitDirection);
        double desiredRadius = MathHelper.clamp(radius, 1.2, 4.5);
        double correction = MathHelper.clamp(distance - desiredRadius, -1.5, 1.5) * 0.11;

        Vec3d velocity = player.getVelocity();
        double orbitSpeed = MathHelper.clamp(speed, 0.01, 0.12);
        double vx = velocity.x + tangent.x * orbitSpeed - radial.x * correction * 0.10;
        double vz = velocity.z + tangent.z * orbitSpeed - radial.z * correction * 0.10;
        double horizontalSpeed = Math.sqrt(vx * vx + vz * vz);
        if (horizontalSpeed > 0.32) {
            double scale = 0.32 / horizontalSpeed;
            vx *= scale;
            vz *= scale;
        }
        player.setVelocity(vx, velocity.y, vz);
    }
}
