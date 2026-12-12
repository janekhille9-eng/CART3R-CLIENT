package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.network.AbstractClientPlayerEntity;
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
    private static final int TEXT = 0xFFF2F2F2;
    private static final int MUTED = 0xFFBFC3C8;
    private static final int GLASS = 0x68101010;
    private static final Map<Integer, Deque<Vec3d>> PEARL_PATHS = new HashMap<>();
    private static final Map<Integer, Integer> PEARL_FADE_TICKS = new HashMap<>();
    private static final int MAX_TRACKED_PEARLS = 64;
    private static Object pearlWorld;

    private CombatVisuals() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(drawer ->
                drawer.attachLayerBefore(IdentifiedLayer.CHAT, HUD_LAYER, CombatVisuals::renderHud));
        WorldRenderEvents.AFTER_ENTITIES.register(CombatVisuals::renderPearls);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickPearls);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(CombatVisuals::renderBlockHighlight);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(CombatVisuals::renderTargetHighlight);
    }

    private static void renderHud(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!targetRenderEnabled || client.player == null || client.world == null
                || client.options.hudHidden || !(client.crosshairTarget instanceof EntityHitResult hit)) return;
        Entity entity = hit.getEntity();
        if (!(entity instanceof LivingEntity living) || entity == client.player || !entity.isAlive()) return;

        // Compact target info sits just beside the crosshair, not at the bottom of the screen.
        int width = 158;
        int height = 46;
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int x = Math.min(screenWidth - width - 6, screenWidth / 2 + 14);
        int y = Math.min(screenHeight - height - 6, screenHeight / 2 + 14);
        x = Math.max(6, x);
        y = Math.max(6, y);

        drawRoundedGlass(context, x, y, width, height);
        int contentX = x + 9;
        if (living instanceof AbstractClientPlayerEntity targetPlayer) {
            // Render the actual player's skin face, including the hat layer.
            Identifier skin = targetPlayer.getSkinTextures().texture();
            int headX = x + 8;
            int headY = y + 9;
            context.drawTexture(RenderLayer::getGuiTextured, skin,
                    headX, headY, 8.0f, 8.0f, 24, 24, 8, 8, 64, 64);
            context.drawTexture(RenderLayer::getGuiTextured, skin,
                    headX, headY, 40.0f, 8.0f, 24, 24, 8, 8, 64, 64);
            contentX = x + 39;
        }

        String name = client.textRenderer.trimToWidth(living.getDisplayName().getString(), x + width - 9 - contentX);
        context.drawText(client.textRenderer, Text.literal(name), contentX, y + 7, TEXT, true);

        float max = Math.max(1.0f, living.getMaxHealth());
        float health = Math.max(0.0f, Math.min(max, living.getHealth()));
        int barX = contentX, barY = y + 24, barW = x + width - 9 - contentX;
        context.fill(barX, barY, barX + barW, barY + 4, 0x55777777);
        int fillWidth = Math.round(barW * health / max);
        if (fillWidth > 0) context.fill(barX, barY, barX + fillWidth, barY + 4, 0xDDE5E5E5);

        String hp = String.format(java.util.Locale.ROOT, "%.1f HP", health);
        String distance = String.format(java.util.Locale.ROOT, "%.1fm",
                Math.sqrt(entity.squaredDistanceTo(client.player)));
        context.drawText(client.textRenderer, Text.literal(hp), contentX, y + 33, MUTED, true);
        int distanceWidth = client.textRenderer.getWidth(distance);
        context.drawText(client.textRenderer, Text.literal(distance),
                x + width - 9 - distanceWidth, y + 33, MUTED, true);
    }


    /** Small neutral rounded glass card; intentionally limited to the target widget. */
    private static void drawRoundedGlass(DrawContext context, int x, int y, int width, int height) {
        context.fill(x + 3, y, x + width - 3, y + height, GLASS);
        context.fill(x + 1, y + 2, x + width - 1, y + height - 2, GLASS);
        context.fill(x + 3, y + 1, x + width - 3, y + height - 1, GLASS);
        // Fine white rim and a restrained top reflection create the clear-glass look.
        context.fill(x + 5, y + 1, x + width - 5, y + 2, 0x55FFFFFF);
        context.fill(x + 2, y + 3, x + 3, y + height - 3, 0x33FFFFFF);
        context.fill(x + width - 3, y + 3, x + width - 2, y + height - 3, 0x22FFFFFF);
        context.fill(x + 5, y + height - 2, x + width - 5, y + height - 1, 0x22FFFFFF);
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
        if (!targetHighlightEnabled || client.world == null || client.player == null
                || client.options.hudHidden || !(client.crosshairTarget instanceof EntityHitResult hit)
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;
        Entity entity = hit.getEntity();
        if (!(entity instanceof LivingEntity) || entity == client.player || !entity.isAlive() || entity.isInvisible()) return;

        Vec3d camera = context.camera().getPos();
        Box box = entity.getBoundingBox().expand(0.055).offset(-camera.x, -camera.y, -camera.z);
        VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
        VertexRendering.drawBox(context.matrixStack(), lines, box, 0.72f, 0.43f, 1.0f, 0.95f);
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
