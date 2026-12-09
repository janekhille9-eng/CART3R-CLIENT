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
    public static int colorStyle = 0;
    /** 0 = animated wings, 1 = branded CART3R cape. */
    public static int cosmeticMode = 0;
    /** 0 = nebula, 1 = royal, 2 = cyber, 3 = solar. */
    public static int capeStyle = 0;

    private static final int SEGMENTS = 48;
    private static final double BRIM_RADIUS = 0.76;
    private static final double INNER_RADIUS = 0.15;
    private static final double CONE_HEIGHT = 0.52;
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
                    renderPos.y + player.getHeight() + 0.025 - camera.y,
                    renderPos.z - camera.z
            );
            // Do not render the local cosmetic hat in first person: the camera can clip
            // through the cone when looking upward and obscure the entire view.
            boolean firstPersonLocal = player == client.player && client.options.getPerspective().isFirstPerson();
            // Hide every cosmetic attached to the local player in first person.
            // Other players' cosmetics remain visible, and the local cosmetics return in F5.
            if (firstPersonLocal) {
                matrices.pop();
                continue;
            }
            if (enabled) drawHat(vertices, matrices);
            if (wingsEnabled) {
                matrices.push();
                matrices.translate(0.0, -player.getHeight() + 1.08, -0.20);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-player.getBodyYaw()));
                if (cosmeticMode == 1) {
                    drawCape(vertices, matrices, animationPhase + player.getId() * 0.41,
                            player.getVelocity().horizontalLength());
                } else {
                    drawWings(vertices, matrices, animationPhase + player.getId() * 0.41, player);
                }
                matrices.pop();
            }

            // Use entity velocity rather than per-render position deltas:
            // render-frame deltas become zero on most frames and make the
            // swoosh flicker at ordinary frame rates.
            Vec3d movement = player.getVelocity();
            double horizontalSpeed = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
            // No movement ribbons here: they looked like long detached streaks
            // when the player accelerated or changed direction.
            matrices.pop();
        }
    }

    private static void drawHat(VertexConsumer out, MatrixStack matrices) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f matrix = entry.getPositionMatrix();
        double brimRadius = switch (style) { case 1 -> 0.78; case 2 -> 0.54; case 3 -> 0.66; case 4 -> 0.48; case 5 -> 0.72; default -> BRIM_RADIUS; };
        double innerRadius = switch (style) { case 1 -> 0.19; case 2 -> 0.12; case 3 -> 0.08; case 4 -> 0.20; case 5 -> 0.14; default -> INNER_RADIUS; };
        double coneHeight = switch (style) { case 1 -> 0.29; case 2 -> 0.68; case 3 -> 0.08; case 4 -> 0.24; case 5 -> 0.52; default -> CONE_HEIGHT; };

        int[] hatColor = paletteColor(System.nanoTime() / 1_000_000_000.0);
        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2.0 * i / SEGMENTS;
            double a1 = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            float outerY = 0.025f;
            float innerY = 0.045f;
            int shade = (i % 4 == 0) ? 177 : 145;
            int brimBlue = Math.min(255, hatColor[2] + shade / 4);
            int brimRed = hatColor[0];
            int brimGreen = hatColor[1];

            vertex(out, matrix, brimRadius * Math.cos(a0), outerY, brimRadius * Math.sin(a0), brimRed, brimGreen, brimBlue, 220);
            vertex(out, matrix, brimRadius * Math.cos(a1), outerY, brimRadius * Math.sin(a1), brimRed, brimGreen, shade, 220);
            vertex(out, matrix, innerRadius * Math.cos(a1), innerY, innerRadius * Math.sin(a1), 35, 20, 52, 235);
            vertex(out, matrix, innerRadius * Math.cos(a0), innerY, innerRadius * Math.sin(a0), 35, 20, 52, 235);
        }

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2.0 * i / SEGMENTS;
            double a1 = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            int side = (i % 2 == 0) ? 202 : 157;

            int coneRed = Math.min(255, hatColor[0] + 28);
            int coneGreen = Math.min(255, hatColor[1] + 28);
            vertex(out, matrix, innerRadius * Math.cos(a0), 0.035, innerRadius * Math.sin(a0), 105, 61, side, 225);
            vertex(out, matrix, innerRadius * Math.cos(a1), 0.035, innerRadius * Math.sin(a1), 105, 61, side, 225);
            vertex(out, matrix, 0.0, coneHeight, 0.0, coneRed, coneGreen, hatColor[2], 235);
            vertex(out, matrix, 0.0, coneHeight, 0.0, coneRed, coneGreen, hatColor[2], 235);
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
    public static String getCosmeticName() {
        return cosmeticMode == 1 ? getCapeStyleName() + " CAPE" : getWingStyleName() + " WINGS";
    }
    public static String getCapeStyleName() {
        return switch (capeStyle) { case 1 -> "ROYAL"; case 2 -> "CYBER"; case 3 -> "SOLAR"; default -> "NEBULA"; };
    }
    public static void nextColorStyle() { colorStyle = (colorStyle + 1) % 6; }
    public static String getColorStyleName() { return switch (colorStyle) { case 1 -> "ICE"; case 2 -> "ROSE"; case 3 -> "GOLD"; case 4 -> "EMERALD"; case 5 -> "RAINBOW"; default -> "VIOLET"; }; }
    public static String getWingStyleName() { return switch (wingStyle) { case 1 -> "ETHEREAL"; case 2 -> "CYBER"; default -> "ANGEL"; }; }

    private static void drawWings(VertexConsumer out, MatrixStack matrices, double phase, PlayerEntity player) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Vec3d velocity = player.getVelocity();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        double speed = Math.min(1.0, horizontalSpeed * 3.2);
        // A slower, eased flap with a distinct recovery stroke feels less mechanical.
        double cycle = phase * (1.55 + speed * 0.48);
        double flap = Math.sin(cycle) * (0.105 + speed * 0.075)
                + Math.sin(cycle * 0.5 + 0.65) * 0.025
                + Math.max(-0.035, Math.min(0.035, velocity.y * 0.035));
        double fold = Math.min(0.16, speed * 0.12);
        int[] palette = paletteColor(phase * 0.45);
        for (int side : new int[]{-1, 1}) {
            // Primary flight feathers plus layered secondary feathers.
            for (int feather = 0; feather < 14; feather++) {
                double t = feather / 13.0;
                double rootX = side * (0.105 + t * 0.045);
                double span = (wingStyle == 1 ? 0.40 + t * 0.76
                        : wingStyle == 2 ? 0.48 + t * 0.72
                        : 0.42 + t * 0.88 - fold * t) * 1.20;
                double tipX = side * span;
                double rootY = 0.115 - t * 0.018;
                double featherWave = Math.sin(cycle * 0.82 - t * 2.0 + side * 0.25) * 0.018;
                double fan = Math.sin(t * Math.PI) * 0.075;
                double baseTipY = wingStyle == 1 ? 0.70 + fan
                        : wingStyle == 2 ? 0.40 + (feather % 2) * 0.075
                        : 0.56 + fan;
                double tipY = baseTipY + flap * (1.0 - t * 0.28) + featherWave;
                double rootZ = -0.025 - t * 0.012;
                double tipZ = (wingStyle == 1 ? -0.18 - t * 0.09
                        : wingStyle == 2 ? -0.055 - (feather % 2) * 0.055
                        : -0.12 - t * 0.065) + Math.cos(cycle * 0.72 + t * 1.7) * 0.018;
                int r = wingStyle == 2 ? (palette[0] + 105) / 2
                        : wingStyle == 1 ? (palette[0] + 178) / 2 : palette[0];
                int g = wingStyle == 2 ? (palette[1] + 205) / 2
                        : wingStyle == 1 ? (palette[1] + 155) / 2 : palette[1];
                int blue = wingStyle == 2 || wingStyle == 1 ? 255 : palette[2];
                int alpha = wingStyle == 1 ? Math.max(75, 170 - feather * 6)
                        : wingStyle == 2 ? 220 : Math.max(105, 228 - feather * 8);
                // Each feather is a tapered quad; the inner edge overlaps slightly for a natural fan.
                double innerX = rootX - side * (0.035 + t * 0.025);
                double innerY = rootY - 0.075;
                double outerX = tipX - side * (0.105 - t * 0.025);
                double outerY = tipY - (wingStyle == 2 ? 0.085 : 0.105);
                quad(out, matrix,
                        (float)rootX, (float)rootY, (float)rootZ,
                        (float)tipX, (float)tipY, (float)tipZ,
                        (float)outerX, (float)outerY, (float)(tipZ + 0.035),
                        (float)innerX, (float)innerY, (float)(rootZ + 0.035),
                        Math.min(255, r + 28), Math.min(255, g + 25), blue, alpha);
                // Fine luminous shaft, inset so it never produces stray vertex streaks.
                double shaftX = rootX + (tipX - rootX) * 0.58;
                double shaftY = rootY + (tipY - rootY) * 0.58;
                quad(out, matrix,
                        (float)(rootX - side * 0.008), (float)(rootY - 0.012), (float)(rootZ - 0.006),
                        (float)(shaftX - side * 0.006), (float)(shaftY - 0.012), (float)(tipZ - 0.002),
                        (float)(shaftX + side * 0.006), (float)(shaftY + 0.012), (float)(tipZ - 0.002),
                        (float)(rootX + side * 0.008), (float)(rootY + 0.012), (float)(rootZ - 0.006),
                        255, 242, 255, Math.max(25, alpha / 3));
            }
        }
    }

    /** Cloth mesh with a velocity-driven wave, luminous piping and a CART3R insignia. */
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
                double z00 = 0.025 + v0 * 0.12 + Math.sin(phase + u0 * 5.0 + v0 * 3.2) * sway * v0;
                double z10 = 0.025 + v0 * 0.12 + Math.sin(phase + u1 * 5.0 + v0 * 3.2) * sway * v0;
                double z01 = 0.025 + v1 * 0.12 + Math.sin(phase + u0 * 5.0 + v1 * 3.2) * sway * v1;
                double z11 = 0.025 + v1 * 0.12 + Math.sin(phase + u1 * 5.0 + v1 * 3.2) * sway * v1;
                int shade = 235 - row * 9 + ((col + row) % 3) * 5;
                quad(out,matrix,(float)x0,(float)y0,(float)z00,(float)x1,(float)y0,(float)z10,
                        (float)x1,(float)y1,(float)z11,(float)x0,(float)y1,(float)z01,
                        color[0]*shade/235,color[1]*shade/235,color[2]*shade/235,235);
            }
        }
        for (int side : new int[]{-1, 1}) {
            double x = side * 0.355;
            quad(out,matrix,(float)x,0.0f,0.045f,(float)(x-side*0.012),0.0f,0.045f,
                    (float)(x-side*0.012),-0.92f,0.17f,(float)x,-0.92f,0.17f,205,178,255,220);
        }
        // Three luminous bars and a central slash make the branded crest readable in-game.
        for (int bar = 0; bar < 3; bar++) {
            double y = -0.16 - bar * 0.055;
            double half = 0.105 - bar * 0.012;
            quad(out,matrix,(float)-half,(float)y,0.085f,(float)half,(float)y,0.085f,
                    (float)half,(float)(y-0.018),0.085f,(float)-half,(float)(y-0.018),0.085f,
                    245,230,255,245);
        }
        quad(out,matrix,-0.012f,-0.13f,0.09f,0.012f,-0.13f,0.09f,
                0.012f,-0.31f,0.11f,-0.012f,-0.31f,0.11f,255,255,255,235);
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

    private static int[] paletteColor(double phase) {
        return switch (colorStyle) {
            case 1 -> new int[]{135, 220, 255};
            case 2 -> new int[]{255, 125, 205};
            case 3 -> new int[]{255, 205, 105};
            case 4 -> new int[]{105, 235, 180};
            case 5 -> hsv(phase * 0.08, 0.62, 1.0);
            default -> new int[]{190, 132, 255};
        };
    }

    private static int[] hsv(double hue, double saturation, double value) {
        double h = (hue - Math.floor(hue)) * 6.0;
        int sector = (int) h;
        double f = h - sector, p = value * (1.0 - saturation);
        double q = value * (1.0 - saturation * f), t = value * (1.0 - saturation * (1.0 - f));
        double r, g, blue;
        switch (sector % 6) {
            case 0 -> { r = value; g = t; blue = p; }
            case 1 -> { r = q; g = value; blue = p; }
            case 2 -> { r = p; g = value; blue = t; }
            case 3 -> { r = p; g = q; blue = value; }
            case 4 -> { r = t; g = p; blue = value; }
            default -> { r = value; g = p; blue = q; }
        }
        return new int[]{(int)(r * 255), (int)(g * 255), (int)(blue * 255)};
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
