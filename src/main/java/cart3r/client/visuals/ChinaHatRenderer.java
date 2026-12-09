package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Client-side cosmetic China Hat and movement swoosh.
 * It only adds geometry to the world render; it does not change player
 * movement, hitboxes, packets, or server state.
 */
public final class ChinaHatRenderer {
    public static boolean enabled = true;
    /** 0 = classic cone, 1 = wide kasa, 2 = tall prism. */
    public static int style = 0;

    private static final int SEGMENTS = 48;
    private static final double BRIM_RADIUS = 0.62;
    private static final double INNER_RADIUS = 0.15;
    private static final double CONE_HEIGHT = 0.43;
    private ChinaHatRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(ChinaHatRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.world == null || client.player == null) return;

        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null || context.camera() == null) return;

        Vec3d camera = context.camera().getPos();
        VertexConsumer vertices = consumers.getBuffer(RenderLayer.getDebugQuads());
        float tickDelta = context.tickCounter().getTickDelta(false);
        double animationPhase = System.nanoTime() / 1_000_000_000.0 * 2.5;

        for (PlayerEntity player : client.world.getPlayers()) {
            if (player.isInvisible() || player.isSpectator()) continue;
            if (player.squaredDistanceTo(camera) > 64.0 * 64.0) continue;

            matrices.push();
            // Interpolate between simulation ticks to prevent visible snapping while moving.
            Vec3d renderPos = player.getLerpedPos(tickDelta);
            matrices.translate(
                    renderPos.x - camera.x,
                    renderPos.y + player.getHeight() + 0.12 - camera.y,
                    renderPos.z - camera.z
            );
            drawHat(vertices, matrices);

            // Use entity velocity rather than per-render position deltas:
            // render-frame deltas become zero on most frames and make the
            // swoosh flicker at ordinary frame rates.
            Vec3d movement = player.getVelocity();
            double horizontalSpeed = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
            if (horizontalSpeed > 0.012) {
                drawMovementSwoosh(vertices, matrices, movement, horizontalSpeed,
                        animationPhase + player.getId() * 0.37,
                        style == 1 ? 0.29 : style == 2 ? 0.68 : CONE_HEIGHT);
            }
            matrices.pop();
        }
    }

    private static void drawHat(VertexConsumer out, MatrixStack matrices) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f matrix = entry.getPositionMatrix();
        double brimRadius = style == 1 ? 0.78 : style == 2 ? 0.54 : BRIM_RADIUS;
        double innerRadius = style == 1 ? 0.19 : style == 2 ? 0.12 : INNER_RADIUS;
        double coneHeight = style == 1 ? 0.29 : style == 2 ? 0.68 : CONE_HEIGHT;

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2.0 * i / SEGMENTS;
            double a1 = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            float outerY = 0.025f;
            float innerY = 0.045f;
            int shade = (i % 4 == 0) ? 177 : 145;
            int brimRed = style == 2 ? 125 : 91;
            int brimGreen = style == 2 ? 76 : 48;

            vertex(out, matrix, brimRadius * Math.cos(a0), outerY, brimRadius * Math.sin(a0), brimRed, brimGreen, shade, 220);
            vertex(out, matrix, brimRadius * Math.cos(a1), outerY, brimRadius * Math.sin(a1), brimRed, brimGreen, shade, 220);
            vertex(out, matrix, innerRadius * Math.cos(a1), innerY, innerRadius * Math.sin(a1), 35, 20, 52, 235);
            vertex(out, matrix, innerRadius * Math.cos(a0), innerY, innerRadius * Math.sin(a0), 35, 20, 52, 235);
        }

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2.0 * i / SEGMENTS;
            double a1 = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            int side = (i % 2 == 0) ? 202 : 157;

            int coneRed = style == 2 ? 226 : 211;
            int coneGreen = style == 1 ? 151 : 176;
            vertex(out, matrix, innerRadius * Math.cos(a0), 0.035, innerRadius * Math.sin(a0), 105, 61, side, 225);
            vertex(out, matrix, innerRadius * Math.cos(a1), 0.035, innerRadius * Math.sin(a1), 105, 61, side, 225);
            vertex(out, matrix, 0.0, coneHeight, 0.0, coneRed, coneGreen, 255, 235);
            vertex(out, matrix, 0.0, coneHeight, 0.0, coneRed, coneGreen, 255, 235);
        }
    }

    /**
     * Three slim curved ribbons float above and behind the hat in the
     * opposite direction of travel, creating a soft motion-streak effect.
     */
    public static String getStyleName() {
        return switch (style) { case 1 -> "WIDE"; case 2 -> "PRISM"; default -> "CLASSIC"; };
    }

    public static void nextStyle() { style = (style + 1) % 3; }

    private static void drawMovementSwoosh(VertexConsumer out, MatrixStack matrices,
                                           Vec3d movement, double speed, double phase, double hatHeight) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        double dirX = -movement.x / Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        double dirZ = -movement.z / Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        double sideX = -dirZ;
        double sideZ = dirX;
        double intensity = Math.min(1.0, speed / 0.12);
        double pulse = 0.88 + 0.12 * Math.sin(phase);
        double length = (0.48 + intensity * 0.28) * pulse;
        double baseY = hatHeight + 0.13;

        for (int ribbon = 0; ribbon < 3; ribbon++) {
            double sideOffset = (ribbon - 1) * 0.105;
            for (int segment = 0; segment < 10; segment++) {
                double t0 = segment / 10.0;
                double t1 = (segment + 1) / 10.0;

                double x0 = dirX * length * t0 + sideX * sideOffset;
                double z0 = dirZ * length * t0 + sideZ * sideOffset;
                double x1 = dirX * length * t1 + sideX * sideOffset;
                double z1 = dirZ * length * t1 + sideZ * sideOffset;
                double wave0 = Math.sin(phase + t0 * 5.0 + ribbon * 0.8);
                double wave1 = Math.sin(phase + t1 * 5.0 + ribbon * 0.8);
                double y0 = baseY + Math.sin(t0 * Math.PI) * 0.10 + ribbon * 0.025 + wave0 * 0.025;
                double y1 = baseY + Math.sin(t1 * Math.PI) * 0.10 + ribbon * 0.025 + wave1 * 0.025;
                double width0 = 0.018 * (1.0 - t0) * intensity + 0.003;
                double width1 = 0.018 * (1.0 - t1) * intensity + 0.003;

                double px = sideX;
                double pz = sideZ;
                int alpha0 = (int) (185 * (1.0 - t0) * intensity * pulse);
                int alpha1 = (int) (185 * (1.0 - t1) * intensity * pulse);

                vertex(out, matrix, x0 - px * width0, y0, z0 - pz * width0, 190, 133, 255, alpha0);
                vertex(out, matrix, x0 + px * width0, y0, z0 + pz * width0, 116, 65, 220, alpha0);
                vertex(out, matrix, x1 + px * width1, y1, z1 + pz * width1, 190, 133, 255, alpha1);
                vertex(out, matrix, x1 - px * width1, y1, z1 - pz * width1, 116, 65, 220, alpha1);
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix,
                               double x, double y, double z,
                               int red, int green, int blue, int alpha) {
        out.vertex(matrix, (float) x, (float) y, (float) z)
                .color(red, green, blue, alpha)
                .normal(0.0f, 1.0f, 0.0f);
    }
}
