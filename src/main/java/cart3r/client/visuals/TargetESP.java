package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Pink outline ESP for visible player entities; no through-wall rendering. */
public final class TargetESP {
    public static boolean enabled = true;
    public static boolean showHealth = false;
    private TargetESP() {}
    public static void register() { WorldRenderEvents.BEFORE_DEBUG_RENDER.register(TargetESP::render); }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.world == null || client.options.hudHidden
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;
        Vec3d camera = context.camera().getPos();
        VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
        for (PlayerEntity target : client.world.getPlayers()) {
            if (target == client.player || !target.isAlive() || target.isInvisible() || target.isSpectator()
                    || target.squaredDistanceTo(client.player) > 64.0 * 64.0) continue;
            Box box = target.getBoundingBox().expand(0.035).offset(-camera.x,-camera.y,-camera.z);
            float health = Math.max(0.0f, Math.min(1.0f, target.getHealth() / Math.max(1.0f,target.getMaxHealth())));
            float red = 1.0f, green = 0.28f + 0.38f * health, blue = 0.62f + 0.22f * health;
            VertexRendering.drawBox(context.matrixStack(),lines,box,red,green,blue,0.92f);
            if (showHealth) {
                VertexConsumer quads = context.consumers().getBuffer(RenderLayer.getDebugQuads());
                double barX = box.minX - 0.075;
                double barZ = box.minZ - 0.018;
                double barBottom = box.minY;
                double barTop = box.maxY;
                double barWidth = 0.035;
                fillQuad(quads, context.matrixStack().peek().getPositionMatrix(),
                        barX, barBottom, barZ, barX + barWidth, barBottom, barZ,
                        barX + barWidth, barTop, barZ, barX, barTop, barZ,
                        24, 12, 22, 190);
                double healthTop = barBottom + (barTop - barBottom) * health;
                if (health > 0.0f) {
                    int healthGreen = (int)(90 + 165 * health);
                    int redHealth = (int)(255 * (1.0f - health));
                    fillQuad(quads, context.matrixStack().peek().getPositionMatrix(),
                            barX, barBottom, barZ - 0.002, barX + barWidth, barBottom, barZ - 0.002,
                            barX + barWidth, healthTop, barZ - 0.002, barX, healthTop, barZ - 0.002,
                            redHealth, healthGreen, 105, 235);
                }
            }
        }
    }

    private static void fillQuad(VertexConsumer out, org.joml.Matrix4f matrix,
            double x0, double y0, double z0, double x1, double y1, double z1,
            double x2, double y2, double z2, double x3, double y3, double z3,
            int red, int green, int blue, int alpha) {
        out.vertex(matrix, (float)x0, (float)y0, (float)z0).color(red, green, blue, alpha).normal(0, 0, 1);
        out.vertex(matrix, (float)x1, (float)y1, (float)z1).color(red, green, blue, alpha).normal(0, 0, 1);
        out.vertex(matrix, (float)x2, (float)y2, (float)z2).color(red, green, blue, alpha).normal(0, 0, 1);
        out.vertex(matrix, (float)x3, (float)y3, (float)z3).color(red, green, blue, alpha).normal(0, 0, 1);
    }
}
