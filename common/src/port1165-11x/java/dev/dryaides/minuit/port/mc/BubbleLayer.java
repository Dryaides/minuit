package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import dev.dryaides.minuit.internal.TileRaster;
import dev.dryaides.minuit.internal.port.SurfaceSink;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * The HUD layer of {@link WorldBubbles} and the world tags: bubbles first, then tags, over a {@link GameWorldView};
 * and the world pass of surface tags. Render thread only.
 */
public final class BubbleLayer {
    /** Below this the quad is hardly seen but its depth would still cut translucent things drawn behind it. */
    private static final int MIN_ALPHA = 16;
    private static final int FULL_BRIGHT = 0xF000F0;
    /**
     * These versions have no polygon offset text type: the quad stands this far off the block face instead, enough
     * for the depth buffer at tag range.
     */
    private static final double OFF_FACE = 0.001;

    private BubbleLayer() {
    }

    public static void render(PoseStack pose, float partial) {
        if (WorldBubbles.quiet() && !WorldTags.any()) {
            return;
        }
        GuiDraw d = new GuiDraw(pose);
        BubbleFrame.draw(d, new GameWorldView(Minecraft.getInstance(), d.guiWidth(), d.guiHeight(), partial), partial);
    }

    /**
     * Surface tags as flat quads on their faces, from the loader's world event after entities: {@code pose} holds the
     * camera's rotation. Text render type: depth tested, full bright; a panel's strings follow in the game font.
     */
    public static void surfaces(PoseStack pose) {
        if (WorldTags.surfacesIdle()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        float partial = client.getFrameTime();
        Vec3 camera = client.gameRenderer.getMainCamera().getPosition();
        GameWorldView view = new GameWorldView(client, client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight(), partial);
        MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
        Matrix4f matrix = pose.last().pose();
        TileRaster.measure(client.font::width);
        WorldTags.surfaces(view, partial, new SurfaceSink() {
            @Override
            public void quad(String texture, int argb, double[] corners) {
                ResourceLocation id = GameIds.id(texture);
                if (id == null || argb >>> 24 < MIN_ALPHA) {
                    return;
                }
                double[] n = normal(corners);
                RenderType type = RenderType.text(id);
                VertexConsumer vc = buffers.getBuffer(type);
                int alpha = argb >>> 24;
                vertex(vc, matrix, corners, 0, n, camera, alpha, 0F, 1F);
                vertex(vc, matrix, corners, 3, n, camera, alpha, 1F, 1F);
                vertex(vc, matrix, corners, 6, n, camera, alpha, 1F, 0F);
                vertex(vc, matrix, corners, 9, n, camera, alpha, 0F, 0F);
                buffers.endBatch(type);
            }

            @Override
            public void text(String text, int argb, double[] origin, float yaw, float pitch, float scale) {
                pose.pushPose();
                pose.translate(origin[0] - camera.x, origin[1] - camera.y, origin[2] - camera.z);
                pose.mulPose(Vector3f.YP.rotationDegrees(yaw));
                pose.mulPose(Vector3f.XP.rotationDegrees(pitch));
                pose.scale(scale, -scale, scale);
                client.font.drawInBatch(text, 0F, 0F, argb, false, pose.last().pose(), buffers, false, 0, FULL_BRIGHT);
                pose.popPose();
            }
        });
        buffers.endBatch();
    }

    /** The face's outward normal times {@link #OFF_FACE}, from the quad's edges (u x v). */
    private static double[] normal(double[] c) {
        double ux = c[3] - c[0];
        double uy = c[4] - c[1];
        double uz = c[5] - c[2];
        double vx = c[9] - c[0];
        double vy = c[10] - c[1];
        double vz = c[11] - c[2];
        double nx = uy * vz - uz * vy;
        double ny = uz * vx - ux * vz;
        double nz = ux * vy - uy * vx;
        double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
        double k = length == 0 ? 0 : OFF_FACE / length;
        return new double[] {nx * k, ny * k, nz * k};
    }

    private static void vertex(VertexConsumer vc, Matrix4f matrix, double[] corners, int at, double[] n, Vec3 camera,
                               int alpha, float u, float v) {
        vc.vertex(matrix, (float) (corners[at] + n[0] - camera.x), (float) (corners[at + 1] + n[1] - camera.y),
                        (float) (corners[at + 2] + n[2] - camera.z))
                .color(255, 255, 255, alpha).uv(u, v).uv2(FULL_BRIGHT).endVertex();
    }
}
