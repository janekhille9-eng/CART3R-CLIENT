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
                // Attach the wing roots to the upper back. Player model front faces -Z,
                // so +Z places the wings behind the torso instead of beside/in front.
                matrices.translate(0.0, -player.getHeight() + 0.82, 0.22);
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
        if (style >= 6) {
            drawHeadAccessory(out, matrices);
            return;
        }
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
        return switch (style) {
            case 1 -> "WIDE"; case 2 -> "PRISM"; case 3 -> "HALO";
            case 4 -> "BEANIE"; case 5 -> "CROWN"; case 6 -> "CAT EARS";
            case 7 -> "DEMON HORNS"; case 8 -> "DOUBLE HALO";
            case 9 -> "ROYAL CROWN"; default -> "CLASSIC";
        };
    }

    public static void nextStyle() { style = (style + 1) % 10; }

    /** Lightweight cosmetic head accessories, rendered in interpolated player space. */
    private static void drawHeadAccessory(VertexConsumer out, MatrixStack matrices) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        double time = System.nanoTime() / 1_000_000_000.0;
        if (style == 6 || style == 7) {
            for (int side : new int[]{-1, 1}) {
                double x = side * (style == 6 ? 0.30 : 0.27);
                double baseY = style == 6 ? 0.02 : 0.04;
                double tipY = style == 6 ? 0.48 : 0.58;
                double lean = style == 6 ? side * 0.08 : -side * 0.12;
                int red = style == 6 ? 255 : 164;
                int green = style == 6 ? 155 : 55;
                int blue = style == 6 ? 218 : 255;
                quad(out, m, x - 0.16, baseY, -0.02, x + 0.16, baseY, -0.02,
                        x + lean, tipY, -0.07, x - 0.035 + lean, tipY - 0.025, -0.07,
                        red, green, blue, 235);
                quad(out, m, x - 0.10, baseY + 0.035, -0.075, x + 0.10, baseY + 0.035, -0.075,
                        x + lean * 0.72, tipY * 0.78, -0.085, x - 0.025 + lean * 0.72, tipY * 0.78, -0.085,
                        255, 225, 246, 220);
            }
            return;
        }
        if (style == 8) {
            for (int ring = 0; ring < 2; ring++) {
                double radius = ring == 0 ? 0.38 : 0.48;
                double y = 0.22 + ring * 0.18 + Math.sin(time * 1.4 + ring) * 0.025;
                double tilt = time * (ring == 0 ? 0.42 : -0.31) + ring * 0.8;
                for (int i = 0; i < 48; i++) {
                    double a0 = Math.PI * 2.0 * i / 48.0 + tilt;
                    double a1 = Math.PI * 2.0 * (i + 1) / 48.0 + tilt;
                    double x0 = Math.cos(a0) * radius, z0 = Math.sin(a0) * radius * 0.62;
                    double x1 = Math.cos(a1) * radius, z1 = Math.sin(a1) * radius * 0.62;
                    quad(out, m, x0, y, z0, x1, y, z1,
                            x1, y + 0.025, z1, x0, y + 0.025, z0,
                            255, ring == 0 ? 175 : 225, ring == 0 ? 225 : 245, 220);
                }
            }
            return;
        }
        double radius = 0.56;
        for (int i = 0; i < 40; i++) {
            double a0 = Math.PI * 2.0 * i / 40.0;
            double a1 = Math.PI * 2.0 * (i + 1) / 40.0;
            quad(out, m, Math.cos(a0) * radius, 0.015, Math.sin(a0) * radius,
                    Math.cos(a1) * radius, 0.015, Math.sin(a1) * radius,
                    Math.cos(a1) * radius * 0.94, 0.10, Math.sin(a1) * radius * 0.94,
                    Math.cos(a0) * radius * 0.94, 0.10, Math.sin(a0) * radius * 0.94,
                    255, 190, 225, 230);
        }
        for (int point = 0; point < 10; point++) {
            double a = Math.PI * 2.0 * point / 10.0;
            double x = Math.cos(a) * radius, z = Math.sin(a) * radius;
            double peak = point % 2 == 0 ? 0.38 : 0.25;
            quad(out, m, x - 0.045, 0.075, z, x + 0.045, 0.075, z,
                    x + 0.012, peak, z - 0.018, x - 0.012, peak, z - 0.018,
                    255, 115 + point * 8, 205, 235);
        }
    }

    private static void quad(VertexConsumer out, Matrix4f m,
                             double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3,
                             int r, int g, int b, int a) {
        vertex(out, m, x0, y0, z0, r, g, b, a);
        vertex(out, m, x1, y1, z1, r, g, b, a);
        vertex(out, m, x2, y2, z2, r, g, b, a);
        vertex(out, m, x3, y3, z3, r, g, b, a);
    }
    public static void nextWingStyle() { wingStyle = (wingStyle + 1) % 5; }
    /** Select only the head-accessory variants, without cycling back through hats. */
    public static void nextAccessoryStyle() { style = style < 6 || style >= 9 ? 6 : style + 1; }
    public static String getWingStyleName() { return switch (wingStyle) {
        case 1 -> "ETHEREAL"; case 2 -> "CYBER"; case 3 -> "VOID"; case 4 -> "SOLAR";
        default -> "ANGEL";
    }; }

    private static void drawWings(VertexConsumer out, MatrixStack matrices, double phase) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        // Two-frequency motion gives the outer primaries a softer delayed flap.
        double flap = Math.sin(phase * 1.35) * 0.16;
        double secondaryFlap = Math.sin(phase * 1.35 - 0.55) * 0.075;

        // A translucent inner membrane ties the feather layers into one readable wing.
        int membraneGreen = wingStyle == 1 ? 174 : wingStyle == 2 ? 92 : 142;
        int membraneBlue = wingStyle == 1 ? 255 : wingStyle == 2 ? 255 : 220;
        for (int side : new int[]{-1, 1}) {
            double lift = flap * 0.32;
            vertex(out, matrix, side * 0.105, 0.18 + lift, -0.015, 255, membraneGreen, membraneBlue, 118);
            vertex(out, matrix, side * 0.53, 0.43 + flap, -0.20, 255, membraneGreen, membraneBlue, 82);
            vertex(out, matrix, side * 0.43, -0.015 + secondaryFlap, -0.13, 205, 105, 190, 68);
            vertex(out, matrix, side * 0.13, 0.035, -0.025, 255, 220, 244, 95);

            // Nine overlapping primaries create a layered feather silhouette.
            for (int feather = 0; feather < 9; feather++) {
                double t = feather / 8.0;
                double rootX = side * (0.12 + t * 0.10);
                double spread = wingStyle == 3 ? 0.62 : wingStyle == 4 ? 0.88 : 0.72;
                double tipX = side * (0.34 + t * spread);
                double rootY = 0.20 - t * (wingStyle == 3 ? 0.11 : 0.075) + secondaryFlap * (1.0 - t);
                double tipY = 0.43 + Math.sin(t * Math.PI * (wingStyle == 4 ? 1.15 : 0.92)) * (wingStyle == 3 ? 0.22 : 0.31)
                        + flap * (0.45 + t * 0.55) - t * (wingStyle == 3 ? 0.19 : 0.12);
                double rootZ = -0.025 - t * 0.018;
                double tipZ = -0.18 - t * 0.075;
                int r = wingStyle == 2 ? 115 : wingStyle == 3 ? 155 : wingStyle == 4 ? 255 : 255;
                int g = wingStyle == 1 ? 205 : wingStyle == 2 ? 105 : wingStyle == 3 ? 90 : wingStyle == 4 ? 195 : 145;
                int b = wingStyle == 2 || wingStyle == 3 ? 255 : wingStyle == 4 ? 85 : 220;
                int alpha = 218 - feather * 11;

                // Main feather blade.
                vertex(out, matrix, rootX, rootY, rootZ, 255, 230, 248, alpha);
                vertex(out, matrix, tipX, tipY, tipZ, r, g, b, alpha);
                vertex(out, matrix, side * (0.22 + t * 0.12), rootY - 0.14, rootZ + 0.035,
                        wingStyle == 2 ? 80 : wingStyle == 3 ? 80 : 225,
                        wingStyle == 2 ? 170 : wingStyle == 3 ? 70 : wingStyle == 4 ? 170 : 130,
                        wingStyle == 4 ? 65 : 215, alpha / 2);
                vertex(out, matrix, side * (0.18 + t * 0.11), rootY - 0.12, rootZ + 0.025,
                        r, g, b, alpha / 2);

                // Narrow luminous quill catches the light along the feather.
                if (feather % 2 == 0) {
                    double midX = (rootX + tipX) * 0.5;
                    double midY = (rootY + tipY) * 0.5;
                    double quill = 0.009;
                    vertex(out, matrix, midX - side * quill, midY, tipZ * 0.55, 255, 245, 255, alpha / 2);
                    vertex(out, matrix, midX + side * quill, midY + 0.025, tipZ * 0.55, 255, 210, 238, alpha / 2);
                    vertex(out, matrix, tipX, tipY, tipZ, 255, 245, 255, alpha / 3);
                    vertex(out, matrix, rootX, rootY, rootZ, 255, 245, 255, alpha / 3);
                }
            }

            // Short covert feathers fill the shoulder gap so the wings do not look
            // like disconnected spikes when viewed from behind or at an angle.
            for (int feather = 0; feather < 5; feather++) {
                double t = feather / 4.0;
                double x = side * (0.15 + t * 0.17);
                double y = 0.12 + Math.sin(t * Math.PI) * 0.11 + secondaryFlap;
                vertex(out, matrix, x, y, -0.01, 255, 220, 245, 165);
                vertex(out, matrix, side * (0.30 + t * 0.16), y + 0.19 + flap * 0.35, -0.11,
                        wingStyle == 2 || wingStyle == 3 ? 155 : 255,
                        wingStyle == 2 ? 115 : wingStyle == 3 ? 80 : wingStyle == 4 ? 205 : 165,
                        wingStyle == 4 ? 75 : 255, 175);
                vertex(out, matrix, side * (0.25 + t * 0.12), y - 0.045, 0.015, 225, 115, 190, 125);
                vertex(out, matrix, x, y, -0.01, 255, 220, 245, 125);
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

                vertex(out, matrix, x0 - px * width0, y0, z0 - pz * width0, 255, 135, 205, alpha0);
                vertex(out, matrix, x0 + px * width0, y0, z0 + pz * width0, 220, 55, 145, alpha0);
                vertex(out, matrix, x1 + px * width1, y1, z1 + pz * width1, 255, 135, 205, alpha1);
                vertex(out, matrix, x1 - px * width1, y1, z1 - pz * width1, 220, 55, 145, alpha1);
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
