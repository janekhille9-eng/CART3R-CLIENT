package cart3r.client.visuals;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.world.World;
import org.joml.Matrix4f;

/**
 * CART3R's client-side overworld sky.  This renderer replaces the vanilla sky
 * pass through Fabric's dimension renderer hook; it is not a GUI backdrop.
 */
public final class Cart3rSkyRenderer {
    public static boolean enabled = true;
    /** 0 violet nebula, 1 aurora, 2 black void, 3 saturn, 4 eclipse, 5 moon, 6 galaxy, 7 red supernova, 8 blue horizon. */
    public static int style = 0;

    private Cart3rSkyRenderer() {}

    public static void register() {
        DimensionRenderingRegistry.registerSkyRenderer(World.OVERWORLD, Cart3rSkyRenderer::render);
    }

    public static String getStyleName() {
        return switch (style) {
            case 1 -> "EMERALD AURORA";
            case 2 -> "BLACK VOID";
            case 3 -> "SATURN";
            case 4 -> "ECLIPSE";
            case 5 -> "MOONLIGHT";
            case 6 -> "GALAXY";
            case 7 -> "RED SUPERNOVA";
            case 8 -> "BLUE HORIZON";
            default -> "VIOLET NEBULA";
        };
    }

    public static void nextStyle() { style = (style + 1) % 9; }

    private static void render(WorldRenderContext context) {
        if (context == null) return;
        Matrix4f matrix = context.positionMatrix();
        if (matrix == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        int top = enabled ? topColor() : 0xFF3977B8;
        int horizon = enabled ? horizonColor() : 0xFF8CB8E8;
        drawDome(matrix, top, horizon);
        if (enabled && style != 8) {
            drawNebulaBands(matrix);
            drawStars(matrix);
            if (style == 3) drawPlanet(matrix, 0.28f, 0.32f, 0.86f);
            if (style == 4) drawPlanet(matrix, -0.42f, 0.38f, 0.82f);
            if (style == 5) drawPlanet(matrix, 0.12f, 0.18f, 0.92f);
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int topColor() {
        return switch (style) {
            case 1 -> 0xFF071D28;
            case 2 -> 0xFF010104;
            case 3 -> 0xFF090B20;
            case 4 -> 0xFF090714;
            case 5 -> 0xFF111A2B;
            case 6 -> 0xFF100821;
            case 7 -> 0xFF18030A;
            case 8 -> 0xFF06162B;
            default -> 0xFF100D25;
        };
    }

    private static int horizonColor() {
        return switch (style) {
            case 1 -> 0xFF174A46;
            case 2 -> 0xFF080B14;
            case 3 -> 0xFF382447;
            case 4 -> 0xFF351B35;
            case 5 -> 0xFF344A68;
            case 6 -> 0xFF4A205D;
            case 7 -> 0xFF7D102C;
            case 8 -> 0xFF2475C7;
            default -> 0xFF49305F;
        };
    }

    private static void drawDome(Matrix4f matrix, int zenith, int horizon) {
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        int rings = 18, slices = 64;
        for (int r = 0; r < rings; r++) {
            double p0 = (Math.PI * 0.5) * r / rings;
            double p1 = (Math.PI * 0.5) * (r + 1) / rings;
            int c0 = blend(horizon, zenith, (float)r / rings);
            int c1 = blend(horizon, zenith, (float)(r + 1) / rings);
            for (int s = 0; s < slices; s++) {
                double a0 = Math.PI * 2.0 * s / slices;
                double a1 = Math.PI * 2.0 * (s + 1) / slices;
                vertex(b, matrix, sphere(a0, p0), c0);
                vertex(b, matrix, sphere(a1, p0), c0);
                vertex(b, matrix, sphere(a1, p1), c1);
                vertex(b, matrix, sphere(a0, p1), c1);
            }
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    private static void drawNebulaBands(Matrix4f matrix) {
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        int seed = style * 7919 + 17;
        for (int i = 0; i < 7; i++) {
            double angle = (i * 0.71 + seed * 0.0001);
            double elevation = 0.12 + (i % 3) * 0.075;
            double width = 0.035 + (i % 2) * 0.018;
            int color = style == 1 ? 0x6658F0B4 : style == 7 ? 0x66F04A65 : style == 2 ? 0x664A547A : 0x665E48A8;
            for (int j = 0; j < 42; j++) {
                double t0 = j / 42.0, t1 = (j + 1) / 42.0;
                double a0 = angle + t0 * 1.8, a1 = angle + t1 * 1.8;
                double e0 = elevation + Math.sin(t0 * 7.0 + i) * width;
                double e1 = elevation + Math.sin(t1 * 7.0 + i) * width;
                vertex(b, matrix, sphere(a0, e0), color);
                vertex(b, matrix, sphere(a1, e1), color);
                vertex(b, matrix, sphere(a1, e1 + width * 0.65), color);
                vertex(b, matrix, sphere(a0, e0 + width * 0.65), color);
            }
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    private static void drawStars(Matrix4f matrix) {
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < 240; i++) {
            double a = fract(Math.sin(i * 127.1 + 4.7) * 43758.5453) * Math.PI * 2.0;
            double p = 0.10 + fract(Math.sin(i * 311.7 + 2.1) * 9631.417) * 1.36;
            double size = i % 17 == 0 ? 0.0065 : 0.0028;
            double x = Math.cos(a) * Math.sin(p), y = Math.cos(p), z = Math.sin(a) * Math.sin(p);
            int color = i % 9 == 0 ? 0xFFE6D7FF : i % 5 == 0 ? 0xFFB6E9FF : 0xFFDCE7FF;
            quadBillboard(b, matrix, x, y, z, size, color);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    private static void drawPlanet(Matrix4f matrix, float x, float y, float z) {
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        double radius = 0.095;
        for (int i = 0; i < 24; i++) {
            double a0 = Math.PI * 2 * i / 24, a1 = Math.PI * 2 * (i + 1) / 24;
            int c = i % 3 == 0 ? 0xFFE7D8FF : 0xFF947BC5;
            b.vertex(matrix, x + (float)Math.cos(a0) * (float)radius, y, z + (float)Math.sin(a0) * (float)radius).color(c);
            b.vertex(matrix, x + (float)Math.cos(a1) * (float)radius, y, z + (float)Math.sin(a1) * (float)radius).color(c);
            b.vertex(matrix, x + (float)Math.cos(a1) * (float)radius, y + (float)radius * 0.22f, z + (float)Math.sin(a1) * (float)radius).color(c);
            b.vertex(matrix, x + (float)Math.cos(a0) * (float)radius, y + (float)radius * 0.22f, z + (float)Math.sin(a0) * (float)radius).color(c);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    private static void quadBillboard(BufferBuilder b, Matrix4f m, double x, double y, double z, double size, int color) {
        double len = Math.sqrt(x*x + y*y + z*z);
        x = x / len * 90; y = y / len * 90; z = z / len * 90;
        b.vertex(m, (float)(x-size), (float)(y-size), (float)z).color(color);
        b.vertex(m, (float)(x+size), (float)(y-size), (float)z).color(color);
        b.vertex(m, (float)(x+size), (float)(y+size), (float)z).color(color);
        b.vertex(m, (float)(x-size), (float)(y+size), (float)z).color(color);
    }

    private static double[] sphere(double a, double p) {
        return new double[]{Math.cos(a) * Math.cos(p) * 100.0, Math.sin(p) * 100.0, Math.sin(a) * Math.cos(p) * 100.0};
    }

    private static void vertex(BufferBuilder b, Matrix4f m, double[] p, int color) {
        b.vertex(m, (float)p[0], (float)p[1], (float)p[2]).color(color);
    }

    private static int blend(int a, int b, float t) {
        int r = (int)(((a >> 16) & 255) * (1-t) + ((b >> 16) & 255) * t);
        int g = (int)(((a >> 8) & 255) * (1-t) + ((b >> 8) & 255) * t);
        int bl = (int)((a & 255) * (1-t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static double fract(double x) { return x - Math.floor(x); }
}
