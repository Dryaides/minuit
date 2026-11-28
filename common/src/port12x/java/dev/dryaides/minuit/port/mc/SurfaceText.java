package dev.dryaides.minuit.port.mc;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A flat tag's string on its face, for the world pass of {@link BubbleLayer}: game font, polygon offset, full bright. */
final class SurfaceText {

    private SurfaceText() {
    }

    /** {@code base} is the pose the pass draws its quads with; see {@code SurfaceSink.text} for the rest. */
    static void draw(Font font, MultiBufferSource buffers, Matrix4f base, Vec3 camera, String text, int argb,
                     double[] origin, float yaw, float pitch, float scale) {
        Matrix4f m = new Matrix4f(base)
                .translate((float) (origin[0] - camera.x), (float) (origin[1] - camera.y), (float) (origin[2] - camera.z))
                .rotateY((float) Math.toRadians(yaw)).rotateX((float) Math.toRadians(pitch))
                .scale(scale, -scale, scale);
        font.drawInBatch(text, 0F, 0F, argb, false, m, buffers, Font.DisplayMode.POLYGON_OFFSET, 0,
                LightTexture.FULL_BRIGHT);
    }
}
