package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Delays position updates for the nearest visible player for a few client ticks.
 * This is a local visual rewind only; it does not spoof outgoing packets.
 */
public final class BacktrackModule {
    public static boolean enabled;
    public static int delayTicks = 4;
    private static final Deque<QueuedPacket> QUEUE = new ArrayDeque<>();
    private static long clientTick;
    private static boolean replaying;

    private BacktrackModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(BacktrackModule::tick);
    }

    public static boolean shouldDelay(EntityS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!canDelay(client)) return false;
        Entity entity = packet.getEntity(client.world);
        return enqueueIfTarget(client, entity, packet);
    }

    public static boolean shouldDelay(EntityPositionSyncS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!canDelay(client)) return false;
        Entity entity = client.world.getEntityById(packet.id());
        return enqueueIfTarget(client, entity, packet);
    }

    private static boolean canDelay(MinecraftClient client) {
        return enabled && !replaying && client.player != null && client.world != null
                && client.getNetworkHandler() != null;
    }

    private static boolean enqueueIfTarget(MinecraftClient client, Entity entity, Packet<ClientPlayPacketListener> packet) {
        if (!(entity instanceof PlayerEntity target) || target == client.player
                || !target.isAlive() || target.isSpectator()) return false;
        PlayerEntity nearest = nearestTarget(client);
        if (nearest == null || nearest.getId() != target.getId()) return false;

        int delay = Math.max(1, Math.min(8, delayTicks));
        QUEUE.addLast(new QueuedPacket(packet, clientTick + delay));
        while (QUEUE.size() > 80) replay(QUEUE.removeFirst(), client.getNetworkHandler());
        return true;
    }

    private static PlayerEntity nearestTarget(MinecraftClient client) {
        PlayerEntity self = client.player;
        PlayerEntity nearest = null;
        double best = 8.0 * 8.0;
        for (PlayerEntity candidate : client.world.getPlayers()) {
            if (candidate == self || !candidate.isAlive() || candidate.isSpectator()
                    || candidate.isCreative() || candidate.isTeammate(self) || !self.canSee(candidate)) continue;
            double distance = self.squaredDistanceTo(candidate);
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }

    private static void tick(MinecraftClient client) {
        clientTick++;
        if (client.player == null || client.world == null || client.getNetworkHandler() == null) {
            QUEUE.clear();
            return;
        }
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (!enabled) {
            while (!QUEUE.isEmpty()) replay(QUEUE.removeFirst(), handler);
            return;
        }
        while (!QUEUE.isEmpty() && QUEUE.peekFirst().releaseAt <= clientTick) {
            replay(QUEUE.removeFirst(), handler);
        }
    }

    private static void replay(QueuedPacket queued, ClientPlayNetworkHandler handler) {
        replaying = true;
        try {
            queued.packet.apply(handler);
        } finally {
            replaying = false;
        }
    }

    private record QueuedPacket(Packet<ClientPlayPacketListener> packet, long releaseAt) {}
}
