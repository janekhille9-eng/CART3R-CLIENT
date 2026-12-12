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
        }
    }
}
