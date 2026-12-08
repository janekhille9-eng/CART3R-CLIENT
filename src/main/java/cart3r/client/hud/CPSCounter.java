package cart3r.client.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Counts queued Minecraft mouse-key presses over a rolling one-second window.
 * KeyBinding.wasPressed() preserves press events between client ticks, unlike
 * polling GLFW's current button state which can miss fast click/release pairs.
 */
public final class CPSCounter {
    private static final long WINDOW_NANOS = 1_000_000_000L;
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();

    private CPSCounter() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CPSCounter::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.options == null) return;

        KeyBinding attackKey = client.options.attackKey;
        KeyBinding useKey = client.options.useKey;
        boolean countClicks = client.player != null
                && client.world != null
                && client.currentScreen == null
                && client.isWindowFocused();

        long now = System.nanoTime();

        // Drain every queued press, including presses/releases occurring
        // entirely between ticks. Drain while a screen is open too, so GUI
        // clicks never leak into the in-game counter after the screen closes.
        while (attackKey.wasPressed()) {
            if (countClicks) LEFT_CLICKS.addLast(now);
        }
        while (useKey.wasPressed()) {
            if (countClicks) RIGHT_CLICKS.addLast(now);
        }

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
