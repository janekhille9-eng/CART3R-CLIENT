package cart3r.client.visuals;

import com.mojang.blaze3d.systems.RenderSystem;
import cart3r.client.mixin.ShaderProgramKeysAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormats;
import cart3r.client.mixin.ShaderProgramKeysAccessor;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Captures the rendered scene into a separate texture and samples it on SILVER MIRROR trails.
 */
public final class MirrorTrailShader {
    private static ShaderProgramKey shaderKey;
    private static SimpleFramebuffer sceneCapture;

    private MirrorTrailShader() {}

    public static void register() {
        // Minecraft 1.21.4 moved custom core shaders to ShaderProgramKeys/ShaderLoader.
        // The invoker calls the same private registry method used by vanilla.
        if (shaderKey == null) {
            shaderKey = new ShaderProgramKey(
                    Identifier.of("cart3r", "mirror_trail"),
                    VertexFormats.POSITION_COLOR,
                    Defines.EMPTY);
            if (!ShaderProgramKeysAccessor.cart3r$getAll().contains(shaderKey)) {
                ShaderProgramKeysAccessor.cart3r$getAll().add(shaderKey);
            }
        }
    }

    /** Copies the current world color buffer into a texture safe to sample while drawing trails. */
    public static boolean capture(MinecraftClient client) {
        if (shaderKey == null) return false;
        ShaderProgram shader = client.getShaderLoader().getOrCreateProgram(shaderKey);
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
        main.beginWrite(false);
        return true;
    }

    public static void draw(BufferBuilder builder, MinecraftClient client) {
        if (shaderKey == null || sceneCapture == null) {
            builder.endNullable();
            return;
        }
        ShaderProgram shader = client.getShaderLoader().getOrCreateProgram(shaderKey);
        if (shader == null) {
            builder.endNullable();
            return;
        }
        BuiltBuffer built = builder.endNullable();
        if (built == null) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(shader);
        shader.addSamplerTexture("SceneSampler", sceneCapture.getColorAttachment());
        RenderSystem.setShaderTexture(0, sceneCapture.getColorAttachment());
        BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
