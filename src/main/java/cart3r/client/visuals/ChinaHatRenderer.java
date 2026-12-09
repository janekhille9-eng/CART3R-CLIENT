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
    /** 0 = animated wings, 1 = branded CART3R cape. */
    public static int cosmeticMode = 0;
    /** 0 = nebula, 1 = royal, 2 = cyber, 3 = sunset. */
    public static int capeStyle = 0;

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
        if ((!enabled && !wingsEnabled) || client.world == null || client.player == null) return;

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
            if (wingsEnabled) {
                matrices.push();
                matrices.translate(0.0, -player.getHeight() + 0.70, -0.20);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-player.getBodyYaw()));
                if (cosmeticMode == 1) {
                    drawCape(vertices, matrices, animationPhase + player.getId() * 0.41,
                            player.getVelocity().horizontalLength());
                } else {
                    drawWings(vertices, matrices, animationPhase + player.getId() * 0.41);
                }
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
    public static void nextCosmeticMode() { cosmeticMode = (cosmeticMode + 1) % 2; }
    public static void nextCapeStyle() { capeStyle = (capeStyle + 1) % 4; }
    public static String getCosmeticName() { return cosmeticMode == 1 ? getCapeStyleName() + " CAPE" : getWingStyleName() + " WINGS"; }
    public static String getCapeStyleName() {
        return switch (capeStyle) { case 1 -> "ROYAL"; case 2 -> "CYBER"; case 3 -> "SOLAR"; default -> "NEBULA"; };
    }
    public static String getWingStyleName() { return switch (wingStyle) { case 1 -> "ETHEREAL"; case 2 -> "CYBER"; default -> "ANGEL"; }; }

    /** Segmented cloth with a velocity-driven wave and a small CART3R emblem. */
    private static void drawCape(VertexConsumer out, MatrixStack matrices, double phase, double speed) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        int[][] palette = {{113,73,190},{55,91,190},{38,205,220},{235,105,72}};
        int[] color = palette[Math.floorMod(capeStyle, palette.length)];
        double sway = Math.sin(phase * 0.72) * 0.055 + Math.min(0.16, speed * 0.65);
        int columns = 8, rows = 9;
        for (int row = 0; row < rows; row++) {
            double v0 = row / (double) rows, v1 = (row + 1) / (double) rows;
            for (int col = 0; col < columns; col++) {
                double u0 = col / (double) columns, u1 = (col + 1) / (double) columns;
                double x0 = (u0 - 0.5) * 0.72, x1 = (u1 - 0.5) * 0.72;
                double y0 = -v0 * 0.92, y1 = -v1 * 0.92;
                double z00 = 0.02 + v0 * 0.12 + Math.sin(phase + u0 * 5.0 + v0 * 3.2) * sway * v0;
                double z10 = 0.02 + v0 * 0.12 + Math.sin(phase + u1 * 5.0 + v0 * 3.2) * sway * v0;
                double z01 = 0.02 + v1 * 0.12 + Math.sin(phase + u0 * 5.0 + v1 * 3.2) * sway * v1;
                double z11 = 0.02 + v1 * 0.12 + Math.sin(phase + u1 * 5.0 + v1 * 3.2) * sway * v1;
                int shade = 235 - row * 9 + ((col + row) % 3) * 5;
                vertex(out,matrix,x0,y0,z00,color[0]*shade/235,color[1]*shade/235,color[2]*shade/235,235);
                vertex(out,matrix,x1,y0,z10,color[0]*shade/235,color[1]*shade/235,color[2]*shade/235,235);
                vertex(out,matrix,x1,y1,z11,color[0]*shade/235,color[1]*shade/235,color[2]*shade/235,235);
                vertex(out,matrix,x0,y1,z01,color[0]*shade/235,color[1]*shade/235,color[2]*shade/235,235);
            }
        }
        for (int side : new int[]{-1, 1}) {
            double x = side * 0.355;
            vertex(out,matrix,x,0.0,0.04,205,178,255,255);
            vertex(out,matrix,x,-0.92,0.16,205,178,255,170);
            vertex(out,matrix,x - side * 0.012,-0.92,0.16,205,178,255,170);
            vertex(out,matrix,x - side * 0.012,0.0,0.04,205,178,255,255);
        }
        // Three luminous bars and a central slash form the CART3R insignia.
        for (int bar = 0; bar < 3; bar++) {
            double y = -0.16 - bar * 0.055;
            double half = 0.105 - bar * 0.012;
            quad(out,matrix,(float)-half,(float)y,0.075f,(float)half,(float)y,0.075f,
                    (float)half,(float)(y-0.018),0.075f,(float)-half,(float)(y-0.018),0.075f,
                    245,230,255,245);
        }
        quad(out,matrix,-0.012f,-0.13f,0.078f,0.012f,-0.13f,0.078f,
                0.012f,-0.31f,0.105f,-0.012f,-0.31f,0.105f,255,255,255,235);
    }

    private static void drawWings(VertexConsumer out, MatrixStack matrices, double phase) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        double flap = Math.sin(phase * 1.75) * 0.16;
        for (int side : new int[]{-1, 1}) {
            for (int feather = 0; feather < 7; feather++) {
                double t = feather / 6.0;
                double rootX = side * (0.10 + t * 0.06);
                double tipX = side * (0.34 + t * 0.48);
                double rootY = 0.19 - t * 0.035;
                double tipY = 0.52 + Math.sin(t * Math.PI) * 0.22 + flap * (1.0 - t);
                double rootZ = -0.015 - t * 0.018;
                double tipZ = -0.10 - t * 0.035;
                int r = wingStyle == 2 ? 100 : wingStyle == 1 ? 165 : 221;
                int g = wingStyle == 2 ? 195 : wingStyle == 1 ? 130 : 211;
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

                vertex(out, matrix, x0 - px * width0, y0, z0 - pz * width0, 190, 133, 255, alpha0);
                vertex(out, matrix, x0 + px * width0, y0, z0 + pz * width0, 116, 65, 220, alpha0);
                vertex(out, matrix, x1 + px * width1, y1, z1 + pz * width1, 190, 133, 255, alpha1);
                vertex(out, matrix, x1 - px * width1, y1, z1 - pz * width1, 116, 65, 220, alpha1);
            }
        }
    }

    private static void quad(VertexConsumer out, Matrix4f matrix,
                             float x0,float y0,float z0,float x1,float y1,float z1,
                             float x2,float y2,float z2,float x3,float y3,float z3,
                             int red,int green,int blue,int alpha) {
        vertex(out,matrix,x0,y0,z0,red,green,blue,alpha);
        vertex(out,matrix,x1,y1,z1,red,green,blue,alpha);
        vertex(out,matrix,x2,y2,z2,red,green,blue,alpha);
        vertex(out,matrix,x3,y3,z3,red,green,blue,alpha);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix,
                               double x, double y, double z,
                               int red, int green, int blue, int alpha) {
        out.vertex(matrix, (float) x, (float) y, (float) z)
                .color(red, green, blue, alpha)
                .normal(0.0f, 1.0f, 0.0f);
    }
}
