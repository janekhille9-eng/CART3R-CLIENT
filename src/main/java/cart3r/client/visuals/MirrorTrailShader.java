package cart3r.client.visuals;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Captures the already-rendered scene and feeds it to the SILVER MIRROR trail shader.
 * The capture is a separate framebuffer to avoid sampling from the framebuffer currently
 * being drawn to (an undefined OpenGL feedback loop).
 */
public final class MirrorTrailShader {
    private static ShaderProgram shader;
    private static SimpleFramebuffer sceneCapture;

    private MirrorTrailShader() {}

    public static void register() {
        CoreShaderRegistrationCallback.EVENT.register(context ->
                context.register(Identifier.of("cart3r", "mirror_trail"),
                        VertexFormats.POSITION_COLOR,
                        program -> shader = program));
    }

    /** Copies the current world color buffer into a texture safe to sample while drawing trails. */
    public static boolean capture(MinecraftClient client) {
        if (shader == null || client.getFramebuffer() == null) return false;

        Framebuffer main = client.getFramebuffer();
        int width = client.getWindow().getFramebufferWidth();
        int height = client.getWindow().getFramebufferHeight();
        if (width <= 0 || height <= 0) return false;

        if (sceneCapture == null) {
            sceneCapture = new SimpleFramebuffer(width, height, false);
            sceneCapture.setTexFilter(GL11.GL_LINEAR);
        } else if (sceneCapture.textureWidth != width || sceneCapture.textureHeight != height) {
            sceneCapture.resize(width, height);
            sceneCapture.setTexFilter(GL11.GL_LINEAR);
        }

        RenderSystem.assertOnRenderThread();
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, sceneCapture.fbo);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
        // Restore Minecraft's main target before any subsequent world rendering.
        main.beginWrite(false);
        return true;
    }

    public static void draw(BufferBuilder builder) {
        if (shader == null || sceneCapture == null) {
            builder.endNullable();
            return;
        }
        BuiltBuffer built = builder.endNullable();
        if (built == null) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, sceneCapture.getColorAttachment());
        BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
