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

        int width = 154;
        int x = (client.getWindow().getScaledWidth() - width) / 2;
        int y = client.getWindow().getScaledHeight() - 76;
        // Liquid-glass target card: fully clear surface, only a delicate pink rim.
        context.fill(x + 4, y, x + width - 4, y + 1, 0x55FFD0E6);
        context.fill(x + 4, y + 47, x + width - 4, y + 48, 0x33FFD0E6);
        context.fill(x, y + 4, x + 1, y + 44, 0x33FFD0E6);
        context.fill(x + width - 1, y + 4, x + width, y + 44, 0x33FFD0E6);
        context.fill(x + 6, y + 2, x + width - 6, y + 3, 0x18FFFFFF);

        String name = living.getDisplayName().getString();
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(client.textRenderer.trimToWidth(name, width - 18)), x + 9, y + 7, 0xFFFF8FCB);
        float max = Math.max(1.0f, living.getMaxHealth());
        float health = Math.max(0.0f, Math.min(max, living.getHealth()));
        int barX = x + 9, barY = y + 24, barW = width - 18;
        context.fill(barX, barY, barX + barW, barY + 1, 0x33FFFFFF);
        context.fill(barX, barY, barX + Math.round(barW * health / max), barY + 2, 0xDFFF8FCB);
        String hp = String.format(java.util.Locale.ROOT, "%.1f / %.1f HP", health, max);
        context.drawTextWithShadow(client.textRenderer, Text.literal(hp), x + 9, y + 34, 0xFFFFB5DA);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.1fm", Math.sqrt(entity.squaredDistanceTo(client.player)))),
                x + width - 45, y + 34, 0xFFFF8FCB);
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
        VertexRendering.drawBox(context.matrixStack(), lines, box, 1.0f, 0.42f, 0.72f, 0.88f);
        drawTargetSpirals(context, entity, camera);
    }

    /** Two translucent pink scanner helices sweep vertically around the focused entity. */
    private static void drawTargetSpirals(WorldRenderContext context, Entity entity, Vec3d camera) {
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        Box bounds = entity.getBoundingBox();
        double centerX = (bounds.minX + bounds.maxX) * 0.5 - camera.x;
        double centerZ = (bounds.minZ + bounds.maxZ) * 0.5 - camera.z;
        double baseY = bounds.minY - camera.y;
        double height = Math.max(0.5, bounds.maxY - bounds.minY);
        double radius = Math.max(0.34, Math.max(bounds.maxX - bounds.minX, bounds.maxZ - bounds.minZ) * 0.72);
        double phase = System.nanoTime() / 1_000_000_000.0 * 2.2;
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 48; i++) {
                double t0 = i / 48.0, t1 = (i + 1) / 48.0;
                double a0 = phase + t0 * Math.PI * 4.0 + strand * Math.PI;
                double a1 = phase + t1 * Math.PI * 4.0 + strand * Math.PI;
                double y0 = baseY + (strand == 0 ? t0 : 1.0 - t0) * height;
                double y1 = baseY + (strand == 0 ? t1 : 1.0 - t1) * height;
                float x0 = (float)(centerX + Math.cos(a0) * radius);
                float z0 = (float)(centerZ + Math.sin(a0) * radius);
                float x1 = (float)(centerX + Math.cos(a1) * radius);
                float z1 = (float)(centerZ + Math.sin(a1) * radius);
                float w = 0.012f;
                int alpha = 150 + (int)(55.0 * (0.5 + 0.5 * Math.sin(phase * 2.0 + i * 0.18)));
                quad(out, matrix,
                        x0 - w, (float)y0, z0, x0 + w, (float)y0, z0,
                        x1 + w, (float)y1, z1, x1 - w, (float)y1, z1,
                        255, strand == 0 ? 105 : 145, strand == 0 ? 190 : 215, alpha);
            }
        }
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
