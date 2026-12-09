package cart3r.client.visuals;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.RenderLayer;

/** Client-side lavender tint applied only to the first-person arm model. */
public final class HandShader {
    public static boolean enabled = false;

    private HandShader() {}

    public static VertexConsumerProvider tintProvider(VertexConsumerProvider original) {
        return layer -> new TintingConsumer(original.getBuffer(layer));
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static final class TintingConsumer implements VertexConsumer {
        private final VertexConsumer delegate;

        private TintingConsumer(VertexConsumer delegate) {
            this.delegate = delegate;
        }

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            delegate.color(clamp((int)(red * 0.90f)), clamp((int)(green * 0.62f)), clamp((int)(blue * 1.08f)), alpha);
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            delegate.texture(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            delegate.overlay(u, v);
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            delegate.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void next() {
            delegate.next();
        }
    }
}
