package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dryaides.minuit.internal.ModelBounds;
import net.minecraft.client.renderer.MultiBufferSource;

/** A buffer source that keeps the posed position of every vertex an entity draws. */
final class ModelRecorder {

    private ModelRecorder() {
    }

    /** Name tags and leashes reach the same source; their render types are dropped by name. */
    static MultiBufferSource source(ModelBounds bounds) {
        Recorder recorder = new Recorder(bounds);
        Recorder skip = new Recorder(null);
        return type -> {
            String name = type.toString();
            return name.startsWith("RenderType[text") || name.startsWith("RenderType[leash") ? skip : recorder;
        };
    }

    private static final class Recorder implements VertexConsumer {
        private final ModelBounds bounds;

        Recorder(ModelBounds bounds) {
            this.bounds = bounds;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            if (this.bounds != null) {
                this.bounds.add((float) x, (float) y, (float) z);
            }
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        // No @Override: VertexConsumer declares these two from 1.18.2 on; on 1.16.5 they are plain methods.
        public void defaultColor(int r, int g, int b, int a) {
        }

        public void unsetDefaultColor() {
        }
    }
}
