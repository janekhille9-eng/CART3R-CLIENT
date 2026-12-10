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
import net.minecraft.util.math.RotationAxis;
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
    public static boolean wingsEnabled = true;
    public static int wingStyle = 0;
    public static boolean headAccessoryEnabled = false;
    /** 0 halo, 1 cat ears, 2 devil horns, 3 floating star crown, 4 headphones. */
    public static int headAccessoryStyle = 0;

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
        if ((!enabled && !wingsEnabled && !headAccessoryEnabled) || client.world == null || client.player == null
                || client.options.getPerspective().isFirstPerson()) return;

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
            if (enabled) drawHat(vertices, matrices);
            if (headAccessoryEnabled) drawHeadAccessory(vertices, matrices, animationPhase + player.getId() * 0.31);
            if (wingsEnabled) {
                matrices.push();
                matrices.translate(0.0, -player.getHeight() * 0.34, -0.10);
                matrices.scale(1.34f, 1.22f, 1.0f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-player.getBodyYaw()));
                drawWings(vertices, matrices, animationPhase + player.getId() * 0.41);
                matrices.pop();
            }

            // Use entity velocity rather than per-render position deltas:
            // render-frame deltas become zero on most frames and make the
            // swoosh flicker at ordinary frame rates.
            Vec3d movement = player.getVelocity();
            double horizontalSpeed = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
            if (enabled && horizontalSpeed > 0.012) {
                drawMovementSwoosh(vertices, matrices, movement, horizontalSpeed,
                        animationPhase + player.getId() * 0.37,
                        style == 1 ? 0.29 : style == 2 ? 0.68 : CONE_HEIGHT);
            }
            matrices.pop();
        }
    }

    /** Lightweight animated head cosmetics, independent from the China Hat. */
    private static void drawHeadAccessory(VertexConsumer out, MatrixStack matrices, double phase) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        double pulse = 0.5 + 0.5 * Math.sin(phase * 1.7);
        switch (headAccessoryStyle) {
            case 0 -> { // Floating luminous halo
                drawHalo(out, m, 0.0, 0.24 + pulse * 0.025, 0.0, 0.39, 255, 145, 205, 190);
                drawHalo(out, m, 0.0, 0.27 + pulse * 0.025, 0.0, 0.34, 255, 225, 245, 110);
            }
            case 1 -> { // Full, layered cat ears with bright pink inner panels
                for (int side : new int[]{-1, 1}) {
                    double x = side * 0.235;
                    double tipX = x + side * 0.025;
                    // Outer ear: two overlapping triangles create a rounded, filled silhouette.
                    vertex(out, m, x - 0.155, 0.025, -0.015, 255, 105, 180, 245);
                    vertex(out, m, x + 0.155, 0.025, -0.015, 255, 155, 210, 245);
                    vertex(out, m, tipX, 0.425, -0.035, 255, 225, 242, 250);
                    vertex(out, m, x - 0.13, 0.035, 0.018, 225, 75, 155, 220);
                    vertex(out, m, tipX, 0.36, 0.018, 255, 190, 225, 240);
                    vertex(out, m, x + 0.13, 0.035, 0.018, 245, 105, 185, 220);
                    // Inner ear inset, visibly smaller and brighter.
                    vertex(out, m, x - 0.083, 0.075, -0.045, 255, 105, 175, 250);
                    vertex(out, m, x + 0.083, 0.075, -0.045, 255, 130, 195, 250);
                    vertex(out, m, tipX, 0.315, -0.052, 255, 225, 240, 250);
                    // Fine luminous rim.
                    vertex(out, m, x - 0.155, 0.025, -0.018, 255, 225, 245, 210);
                    vertex(out, m, tipX, 0.425, -0.038, 255, 245, 250, 235);
                    vertex(out, m, x + 0.155, 0.025, -0.018, 255, 225, 245, 210);
                }
            }
            case 2 -> { // Curved demon horns
                for (int side : new int[]{-1, 1}) {
                    for (int i = 0; i < 9; i++) {
                        double t0 = i / 9.0, t1 = (i + 1) / 9.0;
                        double x0 = side * (0.25 + 0.22 * t0 + 0.04 * Math.sin(t0 * Math.PI));
                        double x1 = side * (0.25 + 0.22 * t1 + 0.04 * Math.sin(t1 * Math.PI));
                        double y0 = 0.03 + 0.36 * t0, y1 = 0.03 + 0.36 * t1;
                        double w0 = 0.075 * (1.0 - t0), w1 = 0.075 * (1.0 - t1);
                        vertex(out, m, x0 - w0, y0, 0.0, 255, 92, 155, 225);
                        vertex(out, m, x0 + w0, y0, 0.0, 255, 170, 205, 220);
                        vertex(out, m, x1 + w1, y1, 0.0, 255, 170, 205, 190);
                        vertex(out, m, x1 - w1, y1, 0.0, 255, 92, 155, 190);
                    }
                }
            }
            case 3 -> { // Floating star crown
                drawHalo(out, m, 0.0, 0.22, 0.0, 0.34, 255, 170, 215, 150);
                for (int i = 0; i < 5; i++) {
                    double a = phase * 0.35 + i * Math.PI * 2.0 / 5.0;
                    double x = Math.cos(a) * 0.38, z = Math.sin(a) * 0.38;
                    double y = 0.28 + 0.06 * Math.sin(phase + i * 1.4);
                    vertex(out, m, x - 0.045, y + 0.045, z, 255, 215, 235, 220);
                    vertex(out, m, x, y - 0.025, z, 255, 170, 215, 220);
                    vertex(out, m, x + 0.045, y + 0.045, z, 255, 215, 235, 220);
                    vertex(out, m, x, y + 0.13, z, 255, 255, 255, 245);
                }
            }
            default -> { // Floating cyber headphones / ear cups
                for (int side : new int[]{-1, 1}) {
                    drawHalo(out, m, side * 0.43, 0.08, 0.0, 0.13, 255, 130, 195, 220);
                    drawHalo(out, m, side * 0.43, 0.08, 0.0, 0.075, 255, 220, 240, 170);
                }
                drawHalo(out, m, 0.0, 0.30, 0.0, 0.40, 255, 130, 195, 180);
            }
        }
    }

    private static void drawHalo(VertexConsumer out, Matrix4f m, double cx, double y, double cz,
                                 double radius, int red, int green, int blue, int alpha) {
        for (int i = 0; i < 40; i++) {
            double a0 = Math.PI * 2.0 * i / 40.0, a1 = Math.PI * 2.0 * (i + 1) / 40.0;
            double x0 = cx + Math.cos(a0) * radius, z0 = cz + Math.sin(a0) * radius;
            double x1 = cx + Math.cos(a1) * radius, z1 = cz + Math.sin(a1) * radius;
            vertex(out, m, x0, y, z0, red, green, blue, alpha);
            vertex(out, m, x1, y, z1, red, green, blue, alpha);
            vertex(out, m, x1, y + 0.018, z1, 255, 230, 245, alpha / 2);
            vertex(out, m, x0, y + 0.018, z0, 255, 230, 245, alpha / 2);
        }
    }

    public static String getHeadAccessoryName() {
        return switch (headAccessoryStyle) {
            case 1 -> "CAT EARS"; case 2 -> "DEVIL HORNS"; case 3 -> "STAR CROWN";
            case 4 -> "CYBER HEADPHONES"; default -> "FLOATING HALO";
        };
    }
    public static void nextHeadAccessory() {
        headAccessoryStyle = (headAccessoryStyle + 1) % 5;
        headAccessoryEnabled = true;
    }

    private static void drawHat(VertexConsumer out, MatrixStack matrices) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f matrix = entry.getPositionMatrix();
        double brimRadius = switch (style) { case 1 -> 0.78; case 2 -> 0.54; case 3 -> 0.66; case 4 -> 0.48; case 5 -> 0.72; default -> BRIM_RADIUS; };
        double innerRadius = switch (style) { case 1 -> 0.19; case 2 -> 0.12; case 3 -> 0.08; case 4 -> 0.20; case 5 -> 0.14; default -> INNER_RADIUS; };
        double coneHeight = switch (style) { case 1 -> 0.29; case 2 -> 0.68; case 3 -> 0.08; case 4 -> 0.24; case 5 -> 0.52; default -> CONE_HEIGHT; };

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2.0 * i / SEGMENTS;
            double a1 = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            float outerY = 0.025f;
            float innerY = 0.045f;
            int shade = (i % 4 == 0) ? 177 : 145;
            int brimRed = style == 2 ? 125 : style == 3 ? 70 : style == 4 ? 42 : style == 5 ? 170 : 91;
            int brimGreen = style == 2 ? 76 : style == 3 ? 190 : style == 4 ? 115 : style == 5 ? 70 : 48;

            vertex(out, matrix, brimRadius * Math.cos(a0), outerY, brimRadius * Math.sin(a0), brimRed, brimGreen, shade, 220);
            vertex(out, matrix, brimRadius * Math.cos(a1), outerY, brimRadius * Math.sin(a1), brimRed, brimGreen, shade, 220);
            vertex(out, matrix, innerRadius * Math.cos(a1), innerY, innerRadius * Math.sin(a1), 35, 20, 52, 235);
            vertex(out, matrix, innerRadius * Math.cos(a0), innerY, innerRadius * Math.sin(a0), 35, 20, 52, 235);
        }

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2.0 * i / SEGMENTS;
            double a1 = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            int side = (i % 2 == 0) ? 202 : 157;

            int coneRed = style == 3 ? 95 : style == 4 ? 82 : style == 5 ? 238 : style == 2 ? 226 : 211;
            int coneGreen = style == 3 ? 220 : style == 4 ? 190 : style == 5 ? 155 : style == 1 ? 151 : 176;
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
        return switch (style) { case 1 -> "WIDE"; case 2 -> "PRISM"; case 3 -> "HALO"; case 4 -> "BEANIE"; case 5 -> "CROWN"; default -> "CLASSIC"; };
    }

    public static void nextStyle() { style = (style + 1) % 6; }
    public static void nextWingStyle() { wingStyle = (wingStyle + 1) % 3; }
    public static String getWingStyleName() { return switch (wingStyle) { case 1 -> "ETHEREAL"; case 2 -> "CYBER"; default -> "ANGEL"; }; }

    private static void drawWings(VertexConsumer out, MatrixStack matrices, double phase) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        double flap = Math.sin(phase * 1.15) * 0.14;
        int red = wingStyle == 2 ? 150 : wingStyle == 1 ? 220 : 255;
        int green = wingStyle == 2 ? 205 : wingStyle == 1 ? 155 : 190;
        int blue = 255;

        // Broad layered feathers begin behind the shoulder line and fan outward,
        // keeping the geometry clear of the torso instead of clipping into it.
        for (int side : new int[]{-1, 1}) {
            for (int feather = 0; feather < 9; feather++) {
                double t = feather / 8.0;
                double rootX = side * (0.17 + t * 0.045);
                double tipX = side * (0.48 + t * 0.78);
                double rootY = 0.02 - t * 0.025;
                double tipY = 0.43 + Math.sin(t * Math.PI) * 0.27 + flap * (1.0 - t);
                double rootZ = 0.035 - t * 0.012;
                double tipZ = -0.16 - t * 0.10;
                double midX = side * (0.28 + t * 0.39);
                double midY = rootY - 0.13 + Math.sin(t * Math.PI) * 0.06;
                int alpha = 232 - feather * 5;
                int featherRed = Math.min(255, red + (feather % 3) * 10);
                int featherGreen = Math.min(255, green + (feather % 4) * 13);
                int featherBlue = Math.min(255, blue - (feather % 3) * 7);
                vertex(out, matrix, rootX, rootY, rootZ, featherRed, featherGreen, featherBlue, alpha);
                vertex(out, matrix, tipX, tipY, tipZ, featherRed, featherGreen, featherBlue, alpha);
                vertex(out, matrix, midX, midY, rootZ + 0.055, 255, Math.min(255, featherGreen + 28), 255, alpha * 3 / 4);
                vertex(out, matrix, side * (0.21 + t * 0.08), rootY - 0.16, rootZ + 0.06, featherRed, featherGreen, featherBlue, alpha * 3 / 4);
            }
            // Fine luminous edge follows the outer wing silhouette.
            for (int segment = 0; segment < 8; segment++) {
                double t0 = segment / 8.0, t1 = (segment + 1) / 8.0;
                double x0 = side * (0.48 + t0 * 0.78), x1 = side * (0.48 + t1 * 0.78);
                double y0 = 0.43 + Math.sin(t0 * Math.PI) * 0.27 + flap * (1.0 - t0);
                double y1 = 0.43 + Math.sin(t1 * Math.PI) * 0.27 + flap * (1.0 - t1);
                vertex(out, matrix, x0, y0, -0.16 - t0 * 0.10, 255, 205, 235, 165);
                vertex(out, matrix, x1, y1, -0.16 - t1 * 0.10, 255, 205, 235, 165);
                vertex(out, matrix, x1, y1 + 0.018, -0.16 - t1 * 0.10, 255, 225, 245, 90);
                vertex(out, matrix, x0, y0 + 0.018, -0.16 - t0 * 0.10, 255, 225, 245, 90);
            }
        }
    }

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
