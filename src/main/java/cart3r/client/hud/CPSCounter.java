package cart3r.client.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

/** Counts physical mouse-button presses over a rolling one-second window. */
public final class CPSCounter {
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean wasLeftDown;
    private static boolean wasRightDown;

    private CPSCounter() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CPSCounter::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.getWindow() == null || !client.isWindowFocused() || client.currentScreen != null) {
            wasLeftDown = false;
            wasRightDown = false;
            prune(System.currentTimeMillis());
            return;
        }

        long window = client.getWindow().getHandle();
        boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_1) == GLFW.GLFW_PRESS;
        boolean rightDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_2) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();

        if (leftDown && !wasLeftDown) LEFT_CLICKS.addLast(now);
        if (rightDown && !wasRightDown) RIGHT_CLICKS.addLast(now);

        wasLeftDown = leftDown;
        wasRightDown = rightDown;
        prune(now);
    }

    private static void prune(long now) {
        long cutoff = now - 1000L;
        while (!LEFT_CLICKS.isEmpty() && LEFT_CLICKS.peekFirst() < cutoff) LEFT_CLICKS.removeFirst();
        while (!RIGHT_CLICKS.isEmpty() && RIGHT_CLICKS.peekFirst() < cutoff) RIGHT_CLICKS.removeFirst();
    }

    public static int getLeftCps() {
        prune(System.currentTimeMillis());
        return LEFT_CLICKS.size();
    }

    public static int getRightCps() {
        prune(System.currentTimeMillis());
        return RIGHT_CLICKS.size();
    }
}
