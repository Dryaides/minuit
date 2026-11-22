package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dryaides.minuit.internal.ModelBounds;
import net.minecraft.client.renderer.MultiBufferSource;

/** A buffer source that keeps the posed position of every vertex an entity draws. Client only, not API. */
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
        public VertexConsumer addVertex(float x, float y, float z) {
            if (this.bounds != null) {
                this.bounds.add(x, y, z);
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
