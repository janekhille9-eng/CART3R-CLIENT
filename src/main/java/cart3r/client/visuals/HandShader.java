package cart3r.client.visuals;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;

/** Client-side lavender tint applied only to the first-person arm model. */
public final class HandShader {
    public static boolean enabled = false;
    /** 0 lavender glass tint, 1 cool glass, 2 inverted RGB. */
    public static int style = 0;

    public static void nextStyle() { style = (style + 1) % 3; }
    public static String getStyleName() { return switch (style) { case 1 -> "GLASS"; case 2 -> "INVERT"; default -> "LAVENDER"; }; }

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
            if (style == 2) {
                delegate.color(255 - red, 255 - green, 255 - blue, alpha);
            } else if (style == 1) {
                delegate.color(clamp((int)(red * 0.66f + 70)), clamp((int)(green * 0.88f + 45)), clamp((int)(blue * 1.08f + 25)), alpha);
            } else {
                delegate.color(clamp((int)(red * 0.90f)), clamp((int)(green * 0.62f)), clamp((int)(blue * 1.08f)), alpha);
            }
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

    }
}
