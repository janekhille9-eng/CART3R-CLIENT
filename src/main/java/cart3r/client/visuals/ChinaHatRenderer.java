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
    /** 0 = none, 1 = halo, 2 = cat ears, 3 = bunny ears, 4 = demon horns, 5 = antlers. */
    public static int accessoryStyle = 0;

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
        if ((!enabled && !wingsEnabled && accessoryStyle == 0) || client.world == null || client.player == null) return;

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
            if (accessoryStyle != 0) drawHeadAccessory(vertices, matrices, accessoryStyle, animationPhase + player.getId() * 0.31);
            if (wingsEnabled) {
                matrices.push();
                matrices.translate(0.0, -player.getHeight() + 0.78, -0.48);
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
            int brimRed = style == 2 ? 255 : style == 3 ? 245 : style == 4 ? 230 : style == 5 ? 255 : 255;
            int brimGreen = style == 2 ? 115 : style == 3 ? 175 : style == 4 ? 105 : style == 5 ? 120 : 105;

            vertex(out, matrix, brimRadius * Math.cos(a0), outerY, brimRadius * Math.sin(a0), brimRed, brimGreen, shade, 220);
            vertex(out, matrix, brimRadius * Math.cos(a1), outerY, brimRadius * Math.sin(a1), brimRed, brimGreen, shade, 220);
            vertex(out, matrix, innerRadius * Math.cos(a1), innerY, innerRadius * Math.sin(a1), 35, 20, 52, 235);
            vertex(out, matrix, innerRadius * Math.cos(a0), innerY, innerRadius * Math.sin(a0), 35, 20, 52, 235);
        }

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2.0 * i / SEGMENTS;
            double a1 = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            int side = (i % 2 == 0) ? 202 : 157;

            int coneRed = style == 3 ? 255 : style == 4 ? 255 : style == 5 ? 255 : style == 2 ? 255 : 255;
            int coneGreen = style == 3 ? 170 : style == 4 ? 145 : style == 5 ? 180 : style == 1 ? 145 : 155;
            vertex(out, matrix, innerRadius * Math.cos(a0), 0.035, innerRadius * Math.sin(a0), 105, 61, side, 225);
            vertex(out, matrix, innerRadius * Math.cos(a1), 0.035, innerRadius * Math.sin(a1), 105, 61, side, 225);
            vertex(out, matrix, 0.0, coneHeight, 0.0, coneRed, coneGreen, 190, 235);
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
    public static void nextAccessoryStyle() { accessoryStyle = (accessoryStyle + 1) % 6; }
    public static String getAccessoryStyleName() { return switch (accessoryStyle) { case 1 -> "HALO"; case 2 -> "CAT EARS"; case 3 -> "BUNNY EARS"; case 4 -> "DEMON HORNS"; case 5 -> "ANTLERS"; default -> "NONE"; }; }

    private static void drawHeadAccessory(VertexConsumer out, MatrixStack matrices, int type, double phase) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        if (type == 1) {
            double y = 0.22 + Math.sin(phase * 1.4) * 0.025;
            drawAccessoryRing(out, m, 0.34, y, 255, 190, 225, 225);
            drawAccessoryRing(out, m, 0.29, y + 0.018, 255, 245, 255, 150);
            return;
        }
        for (int side : new int[]{-1, 1}) {
            double x = side * 0.22;
            if (type == 2 || type == 3) { // pointed cat ears / tall bunny ears
                double h = type == 2 ? 0.43 : 0.62;
                double spread = type == 2 ? 0.19 : 0.12;
                accessoryTriangle(out, m, x - spread, 0.02, -0.02, x + spread, 0.02, -0.02,
                        x + side * 0.015, h, 0.0, 255, 115, 185, 225);
                accessoryTriangle(out, m, x - spread * 0.48, 0.055, -0.035, x + spread * 0.48, 0.055, -0.035,
                        x + side * 0.015, h * 0.78, -0.018, 255, 220, 240, 235);
            } else if (type == 4) { // curved demon horns
                for (int i = 0; i < 7; i++) {
                    double t0 = i / 7.0, t1 = (i + 1) / 7.0;
                    double x0 = side * (0.20 + 0.22 * t0), x1 = side * (0.20 + 0.22 * t1);
                    double y0 = 0.02 + 0.38 * t0 - 0.07 * t0 * t0, y1 = 0.02 + 0.38 * t1 - 0.07 * t1 * t1;
                    double w0 = 0.065 * (1 - t0), w1 = 0.065 * (1 - t1);
                    quadAccessory(out, m, x0-w0,y0,-0.01,x0+w0,y0,-0.01,x1+w1,y1,-0.01,x1-w1,y1,-0.01, 95,35,65,235);
                }
            } else if (type == 5) { // branching antlers
                for (int branch = 0; branch < 3; branch++) {
                    double bx = side * (0.18 + branch * 0.10), by = 0.06 + branch * 0.10;
                    accessoryLine(out, m, bx, by, 0, bx + side * 0.08, by + 0.20, 0, 255, 205, 230, 225);
                    accessoryLine(out, m, bx + side * 0.04, by + 0.10, 0, bx + side * 0.15, by + 0.16, 0, 255, 175, 215, 210);
                }
            }
        }
    }

    private static void drawAccessoryRing(VertexConsumer out, Matrix4f m, double radius, double y, int r, int g, int b, int a) {
        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2 * i / SEGMENTS, a1 = Math.PI * 2 * (i + 1) / SEGMENTS;
            accessoryLine(out, m, radius*Math.cos(a0), y, radius*Math.sin(a0), radius*Math.cos(a1), y, radius*Math.sin(a1), r,g,b,a);
        }
    }
    private static void accessoryLine(VertexConsumer out, Matrix4f m, double x0,double y0,double z0,double x1,double y1,double z1,int r,int g,int b,int a) {
        double dx=x1-x0, dy=y1-y0, dz=z1-z0, len=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if (len < 1e-6) return;
        double w=0.018, ox=-dz/len*w, oz=dx/len*w;
        vertex(out,m,x0+ox,y0,z0+oz,r,g,b,a); vertex(out,m,x0-ox,y0,z0-oz,r,g,b,a);
        vertex(out,m,x1-ox,y1,z1-oz,r,g,b,a); vertex(out,m,x1+ox,y1,z1+oz,r,g,b,a);
    }
    private static void accessoryTriangle(VertexConsumer out, Matrix4f m,double x0,double y0,double z0,double x1,double y1,double z1,double x2,double y2,double z2,int r,int g,int b,int a) {
        vertex(out,m,x0,y0,z0,r,g,b,a); vertex(out,m,x1,y1,z1,r,g,b,a); vertex(out,m,x2,y2,z2,r,g,b,a); vertex(out,m,x2,y2,z2,r,g,b,a);
    }
    private static void quadAccessory(VertexConsumer out, Matrix4f m,double x0,double y0,double z0,double x1,double y1,double z1,double x2,double y2,double z2,double x3,double y3,double z3,int r,int g,int b,int a) {
        vertex(out,m,x0,y0,z0,r,g,b,a); vertex(out,m,x1,y1,z1,r,g,b,a); vertex(out,m,x2,y2,z2,r,g,b,a); vertex(out,m,x3,y3,z3,r,g,b,a);
    }
    public static String getWingStyleName() { return switch (wingStyle) { case 1 -> "ETHEREAL"; case 2 -> "CYBER"; default -> "ANGEL"; }; }

    private static void drawWings(VertexConsumer out, MatrixStack matrices, double phase) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        double flap = Math.sin(phase * 1.35) * 0.10;
        for (int side : new int[]{-1, 1}) {
            for (int feather = 0; feather < 7; feather++) {
                double t = feather / 6.0;
                double rootX = side * (0.14 + t * 0.07);
                double tipX = side * (0.42 + t * 0.58);
                double rootY = 0.19 - t * 0.035;
                double tipY = 0.58 + Math.sin(t * Math.PI) * 0.22 + flap * (1.0 - t);
                double rootZ = -0.015 - t * 0.018;
                double tipZ = -0.24 - t * 0.055;
                int r = wingStyle == 2 ? 220 : wingStyle == 1 ? 225 : 235;
                int g = wingStyle == 2 ? 105 : wingStyle == 1 ? 170 : 205;
                int b = wingStyle == 2 ? 255 : wingStyle == 1 ? 255 : 255;
                int alpha = 205 - feather * 13;
                vertex(out, matrix, rootX, rootY, rootZ, r, g, b, alpha);
                vertex(out, matrix, tipX, tipY, tipZ, r, g, b, alpha);
                vertex(out, matrix, side * (0.20 + t * 0.12), rootY - 0.13, rootZ + 0.025, r / 2 + 90, g / 2 + 80, b, alpha);
                vertex(out, matrix, side * (0.18 + t * 0.12), rootY - 0.13, rootZ + 0.025, r, g, b, alpha / 2);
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

                vertex(out, matrix, x0 - px * width0, y0, z0 - pz * width0, 255, 150, 205, alpha0);
                vertex(out, matrix, x0 + px * width0, y0, z0 + pz * width0, 225, 80, 155, alpha0);
                vertex(out, matrix, x1 + px * width1, y1, z1 + pz * width1, 255, 105, 185, alpha1);
                vertex(out, matrix, x1 - px * width1, y1, z1 - pz * width1, 205, 55, 130, alpha1);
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
