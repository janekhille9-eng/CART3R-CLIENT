package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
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

/** Soup-inspired target card and ender-pearl cosmetics, implemented for CART3R. */
public final class CombatVisuals {
    public static boolean targetRenderEnabled = true;
    public static boolean pearlTrailEnabled = true;
    public static boolean blockHighlightEnabled = true;
    private static final Identifier HUD_LAYER = Identifier.of("cart3r", "combat_visuals");
    private static final int PURPLE = 0xFFB98AE8;
    private static final int PANEL = 0xE90A0712;

    private CombatVisuals() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(drawer ->
                drawer.attachLayerBefore(IdentifiedLayer.CHAT, HUD_LAYER, CombatVisuals::renderHud));
        WorldRenderEvents.AFTER_ENTITIES.register(CombatVisuals::renderPearls);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(CombatVisuals::renderBlockHighlight);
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
        context.fill(x + 3, y, x + width - 3, y + 48, PANEL);
        context.fill(x, y + 3, x + 3, y + 45, PANEL);
        context.fill(x + width - 3, y + 3, x + width, y + 45, PANEL);
        context.fill(x + 3, y, x + width - 3, y + 2, PURPLE);
        context.fill(x + 3, y + 46, x + width - 3, y + 48, 0xFF49305F);

        String name = living.getDisplayName().getString();
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(client.textRenderer.trimToWidth(name, width - 18)), x + 9, y + 7, 0xFFF5F0FF);
        float max = Math.max(1.0f, living.getMaxHealth());
        float health = Math.max(0.0f, Math.min(max, living.getHealth()));
        int barX = x + 9, barY = y + 24, barW = width - 18;
        context.fill(barX, barY, barX + barW, barY + 6, 0xFF302638);
        context.fill(barX, barY, barX + Math.round(barW * health / max), barY + 6, PURPLE);
        String hp = String.format(java.util.Locale.ROOT, "%.1f / %.1f HP", health, max);
        context.drawTextWithShadow(client.textRenderer, Text.literal(hp), x + 9, y + 34, 0xFFD8B8FF);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.1fm", Math.sqrt(entity.squaredDistanceTo(client.player)))),
                x + width - 45, y + 34, 0xFFB9AFC5);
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
        WorldRenderer.drawBox(context.matrixStack(), lines, box, 0.72f, 0.43f, 1.0f, 0.92f);
    }

    private static void renderPearls(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!pearlTrailEnabled || client.world == null || client.player == null || context.matrixStack() == null
                || context.consumers() == null || context.camera() == null) return;
        Vec3d camera = context.camera().getPos();
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        for (EnderPearlEntity pearl : client.world.getEntitiesByClass(EnderPearlEntity.class,
                client.player.getBoundingBox().expand(96.0), Entity::isAlive)) {
            if (pearl.squaredDistanceTo(camera) > 96.0 * 96.0) continue;
            Vec3d pos = pearl.getPos().subtract(camera);
            double pulse = 0.045 + (Math.sin((client.world.getTime() + pearl.getId()) * 0.45) + 1.0) * 0.018;
            double[][] points = {
                    {pos.x - pulse, pos.y, pos.z}, {pos.x, pos.y - pulse, pos.z},
                    {pos.x + pulse, pos.y, pos.z}, {pos.x, pos.y + pulse, pos.z}
            };
            for (int i = 0; i < 4; i++) {
                double[] a = points[i], b = points[(i + 1) % 4];
                quad(out, matrix, a[0], a[1], a[2], b[0], b[1], b[2],
                        b[0], b[1] + 0.012, b[2], a[0], a[1] + 0.012, a[2], 190, 125, 255, 205);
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
