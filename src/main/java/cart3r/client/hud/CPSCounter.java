package cart3r.client.hud;

import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Deque;

/** Counts client interactions over a rolling one-second window. */
public final class CPSCounter {
    private static final long WINDOW_NANOS = 1_000_000_000L;
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    // Interaction callbacks may chain in one input dispatch. Deduplicate only
    // callbacks that happen almost simultaneously, not the whole game tick.
    private static final long RIGHT_CLICK_DEDUPE_NANOS = 12_000_000L;
    private static long lastRightClickNanos = Long.MIN_VALUE;

    private CPSCounter() {}

    public static void register() {
        // This event receives the actual queued attack click count before vanilla
        // consumes it; polling KeyBinding.wasPressed() at END_CLIENT_TICK misses it.
        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
            if (clickCount > 0 && canCount(client)) {
                long now = System.nanoTime();
                for (int i = 0; i < clickCount; i++) LEFT_CLICKS.addLast(now);
                prune(now);
            }
            return false;
        });

        // Interaction callbacks observe right-clicks on blocks, entities and items.
        // Deduplicate within a world tick because one physical click can pass
        // through more than one interaction callback before vanilla resolves it.
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            recordRightClick(player, world, hand);
            return ActionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            recordRightClick(player, world, hand);
            return ActionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            recordRightClick(player, world, hand);
            return ActionResult.PASS;
        });
    }

    private static boolean canCount(MinecraftClient client) {
        return client.player != null && client.world != null
                && client.currentScreen == null && client.isWindowFocused();
    }

    private static void recordRightClick(PlayerEntity player, World world, Hand hand) {
        if (!world.isClient() || hand != Hand.MAIN_HAND) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!canCount(client)) return;

        long now = System.nanoTime();
        if (lastRightClickNanos != Long.MIN_VALUE
                && now - lastRightClickNanos < RIGHT_CLICK_DEDUPE_NANOS) return;
        lastRightClickNanos = now;
        RIGHT_CLICKS.addLast(now);
        prune(now);
    }

    private static void prune(long now) {
        long cutoff = now - WINDOW_NANOS;
        while (!LEFT_CLICKS.isEmpty() && LEFT_CLICKS.peekFirst() <= cutoff) {
            LEFT_CLICKS.removeFirst();
        }
        while (!RIGHT_CLICKS.isEmpty() && RIGHT_CLICKS.peekFirst() <= cutoff) {
            RIGHT_CLICKS.removeFirst();
        }
    }

    public static int getLeftCps() {
        prune(System.nanoTime());
        return LEFT_CLICKS.size();
    }

    public static int getRightCps() {
        prune(System.nanoTime());
        return RIGHT_CLICKS.size();
    }
}
