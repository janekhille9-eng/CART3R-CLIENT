package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Soup-inspired target card and ender-pearl cosmetics, implemented for CART3R. */
public final class CombatVisuals {
    public static boolean targetRenderEnabled = true;
    public static boolean pearlTrailEnabled = true;
    public static boolean blockHighlightEnabled = true;
    public static boolean targetHighlightEnabled = true;
    private static final Identifier HUD_LAYER = Identifier.of("cart3r", "combat_visuals");
    private static final int PURPLE = 0xFFB98AE8;
    private static final int PANEL = 0xE90A0712;
    private static final Map<Integer, Deque<Vec3d>> PEARL_PATHS = new HashMap<>();
    private static final Map<Integer, Integer> PEARL_FADE_TICKS = new HashMap<>();
    private static final int MAX_TRACKED_PEARLS = 64;
    private static Object pearlWorld;
    private static LivingEntity lastTarget;
    private static Object targetWorld;
    private static long lastTargetSeenNanos;
    private static final long TARGET_HOLD_NANOS = 1_800_000_000L;

    private CombatVisuals() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(drawer ->
                drawer.attachLayerBefore(IdentifiedLayer.CHAT, HUD_LAYER, CombatVisuals::renderHud));
        WorldRenderEvents.AFTER_ENTITIES.register(CombatVisuals::renderPearls);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickPearls);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(CombatVisuals::renderBlockHighlight);
        WorldRenderEvents.AFTER_ENTITIES.register(CombatVisuals::renderTargetHighlight);
    }

    private static void renderHud(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!targetRenderEnabled || client.player == null || client.world == null
                || client.options.hudHidden || !(client.crosshairTarget instanceof EntityHitResult hit)) return;
        Entity entity = hit.getEntity();
        if (!(entity instanceof LivingEntity living) || entity == client.player || !entity.isAlive()) return;

        // Keep the compact target card beside the crosshair rather than at the bottom
        // of the screen, and clamp it so it remains visible at small GUI scales.
        int width = 178;
        int height = 56;
        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();
        int x = Math.min(screenW - width - 6, screenW / 2 + 20);
        int y = Math.max(6, Math.min(screenH - height - 6, screenH / 2 - height / 2));

        context.fill(x + 3, y, x + width - 3, y + height, 0xD90B0D13);
        context.fill(x, y + 3, x + 3, y + height - 3, 0xD90B0D13);
        context.fill(x + width - 3, y + 3, x + width, y + height - 3, 0xD90B0D13);
        context.fill(x + 5, y, x + width - 5, y + 1, 0xAFFFFFFF);
        context.fill(x + 5, y + height - 1, x + width - 5, y + height, 0x667F8794);

        int headX = x + 8;
        int headY = y + 8;
        context.fill(headX - 1, headY - 1, headX + 17, headY + 17, 0xFF353943);
        PlayerListEntry playerEntry = entity instanceof PlayerEntity player && client.getNetworkHandler() != null
                ? client.getNetworkHandler().getPlayerListEntry(player.getUuid()) : null;
        if (playerEntry != null) {
            Identifier skin = playerEntry.getSkinTextures().texture();
            context.drawTexture(RenderLayer::getGuiTextured, skin,
                    headX, headY, 8.0f, 8.0f, 16, 16, 64, 64);
            context.drawTexture(RenderLayer::getGuiTextured, skin,
                    headX, headY, 40.0f, 8.0f, 16, 16, 64, 64);
        } else {
            context.fill(headX + 4, headY + 4, headX + 12, headY + 12, 0xFFE6EAF0);
        }

        int textX = x + 32;
        String name = living.getDisplayName().getString();
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(client.textRenderer.trimToWidth(name, width - 43)), textX, y + 7, 0xFFF4F4F7);

        float max = Math.max(1.0f, living.getMaxHealth());
        float health = Math.max(0.0f, Math.min(max, living.getHealth()));
        int barX = textX, barY = y + 23, barW = width - 42;
        context.fill(barX, barY, barX + barW, barY + 5, 0xFF30343D);
        int healthColor = health / max > 0.6f ? 0xFF83D6A4 : health / max > 0.3f ? 0xFFFFC875 : 0xFFFF718A;
        context.fill(barX, barY, barX + Math.round(barW * health / max), barY + 5, healthColor);

        double distance = Math.sqrt(entity.squaredDistanceTo(client.player));
        String ping = playerEntry == null ? "--" : playerEntry.getLatency() + " ms";
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.1f HP", health)), textX, y + 34, 0xFFD9DDE5);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.1fm", distance)), x + 8, y + 43, 0xFFB8C0CC);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal("PING " + ping), x + 88, y + 43, 0xFFB8C0CC);
    }

    private static void tickPearls(MinecraftClient client) {
        if (pearlWorld != client.world) {
            PEARL_PATHS.clear();
            PEARL_FADE_TICKS.clear();
            pearlWorld = client.world;
        }
        if (client.world == null || client.player == null || !pearlTrailEnabled) {
            PEARL_PATHS.clear();
            PEARL_FADE_TICKS.clear();
            return;
        }
        Set<Integer> active = new HashSet<>();
        for (EnderPearlEntity pearl : client.world.getEntitiesByClass(EnderPearlEntity.class,
                client.player.getBoundingBox().expand(96.0), Entity::isAlive)) {
            int pearlId = pearl.getId();
            Deque<Vec3d> path = PEARL_PATHS.get(pearlId);
            if (path == null) {
                if (PEARL_PATHS.size() >= MAX_TRACKED_PEARLS) continue;
                path = new ArrayDeque<>();
                PEARL_PATHS.put(pearlId, path);
            }
            active.add(pearlId);
            path.addFirst(pearl.getPos().add(0.0, 0.02, 0.0));
            while (path.size() > 18) path.removeLast();
            PEARL_FADE_TICKS.remove(pearl.getId());
        }
        Iterator<Integer> iterator = PEARL_PATHS.keySet().iterator();
        while (iterator.hasNext()) {
            int id = iterator.next();
            if (!active.contains(id)) {
                int age = PEARL_FADE_TICKS.getOrDefault(id, 0) + 1;
                if (age >= 8) {
                    iterator.remove();
                    PEARL_FADE_TICKS.remove(id);
                } else {
                    PEARL_FADE_TICKS.put(id, age);
                }
            }
        }
    }

    private static void renderTargetHighlight(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world != targetWorld) {
            targetWorld = client.world;
            lastTarget = null;
            lastTargetSeenNanos = 0L;
        }
        if (!targetHighlightEnabled || client.world == null || client.player == null
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;

        // Keep the most recently aimed-at living target briefly, so a tiny camera
        // movement does not make the ESP flicker on and off every frame.
        if (client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity aimed
                && aimed != client.player && aimed.isAlive() && !aimed.isInvisible()) {
            lastTarget = aimed;
            lastTargetSeenNanos = System.nanoTime();
        }

        LivingEntity entity = lastTarget;
        long now = System.nanoTime();
        if (entity == null || !entity.isAlive() || entity.isInvisible()
                || entity.getWorld() != client.world
                || entity.squaredDistanceTo(client.player) > 64.0 * 64.0
                || now - lastTargetSeenNanos > TARGET_HOLD_NANOS) {
            lastTarget = null;
            return;
        }

        Vec3d camera = context.camera().getPos();
        Box worldBox = entity.getBoundingBox();
        Box outer = worldBox.expand(0.075).offset(-camera.x, -camera.y, -camera.z);
        Box inner = worldBox.expand(0.025).offset(-camera.x, -camera.y, -camera.z);

        // A slow pulse keeps the target readable without flashing aggressively.
        float pulse = 0.82f + 0.18f * (float) Math.sin(
                (System.nanoTime() / 1_000_000_000.0) * 2.4);
        VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());

        // Bright outer silhouette plus a tighter, softer inner edge make the
        // target outline easier to distinguish against both light and dark scenes.
        VertexRendering.drawBox(context.matrixStack(), lines, outer,
                0.78f, 0.38f, 1.0f, 0.72f * pulse);
        VertexRendering.drawBox(context.matrixStack(), lines, inner,
                0.98f, 0.76f, 1.0f, 0.98f * pulse);
    }

    private static void renderBlockHighlight(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!blockHighlightEnabled || client.world == null || client.player == null
                || client.options.hudHidden || !(client.crosshairTarget instanceof BlockHitResult hit)
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;

        var pos = hit.getBlockPos();
        var state = client.world.getBlockState(pos);
        var shape = state.getOutlineShape(client.world, pos);
        if (shape.isEmpty()) return;

        Vec3d camera = context.camera().getPos();
        Box box = shape.getBoundingBox().offset(pos).offset(-camera.x, -camera.y, -camera.z);
        VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
        VertexRendering.drawBox(context.matrixStack(), lines, box, 0.72f, 0.43f, 1.0f, 0.92f);
    }

    private static void renderPearls(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!pearlTrailEnabled || PEARL_PATHS.isEmpty() || client.world == null || client.player == null
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;
        Vec3d camera = context.camera().getPos();
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();

        for (Map.Entry<Integer, Deque<Vec3d>> trail : PEARL_PATHS.entrySet()) {
            Deque<Vec3d> path = trail.getValue();
            if (path.size() < 2) continue;
            double fade = 1.0 - PEARL_FADE_TICKS.getOrDefault(trail.getKey(), 0) / 8.0;
            Vec3d previous = null;
            int index = 0;
            for (Vec3d worldPoint : path) {
                Vec3d point = worldPoint.subtract(camera);
                if (previous != null) {
                    Vec3d delta = point.subtract(previous);
                    double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                    if (horizontal > 0.0001) {
                        double width = 0.045 * (1.0 - index / 18.0);
                        double sideX = -delta.z / horizontal * width;
                        double sideZ = delta.x / horizontal * width;
                        int alpha = Math.max(0, (int)(210 * (1.0 - index / 18.0) * fade));
                        quad(out, matrix,
                                previous.x + sideX, previous.y, previous.z + sideZ,
                                previous.x - sideX, previous.y, previous.z - sideZ,
                                point.x - sideX, point.y, point.z - sideZ,
                                point.x + sideX, point.y, point.z + sideZ,
                                184, 112, 255, alpha);
                    }
                }
                previous = point;
                index++;
            }
        }
    }

    private static void quad(VertexConsumer out, Matrix4f matrix,
                             double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3,
                             int r, int g, int b, int a) {
        vertex(out, matrix, x0, y0, z0, r, g, b, a);
        vertex(out, matrix, x1, y1, z1, r, g, b, a);
        vertex(out, matrix, x2, y2, z2, r, g, b, a);
        vertex(out, matrix, x3, y3, z3, r, g, b, a);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, double x, double y, double z,
                               int r, int g, int b, int a) {
        out.vertex(matrix, (float) x, (float) y, (float) z).color(r, g, b, a).normal(0, 1, 0);
    }
}
