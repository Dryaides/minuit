package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import dev.dryaides.minuit.internal.TileRaster;
import dev.dryaides.minuit.internal.port.SurfaceSink;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The HUD layer of {@link WorldBubbles} and {@link WorldTags}: draws the 1.20.1 to 1.20.4 client's {@link GameWorldView}; and
 * the world pass of surface tags. Render thread only.
 */
public final class BubbleLayer {
    /** Below this the quad is hardly seen but its depth would still cut translucent things drawn behind it. */
    private static final int MIN_ALPHA = 16;

    private BubbleLayer() {
    }

    public static void render(GuiGraphics graphics, float partial) {
        if (WorldBubbles.quiet() && !WorldTags.any()) {
            return;
        }
        GuiDraw d = new GuiDraw(graphics);
        BubbleFrame.draw(d, new GameWorldView(Minecraft.getInstance(), d.guiWidth(), d.guiHeight(), partial), partial);
    }

    /**
     * Surface tags as flat quads on their faces, from the loader's world event after entities: {@code pose} holds the
     * camera's rotation, {@code camera} is the render camera's position. Map-in-a-frame render type: depth tested,
     * polygon offset, full bright; a panel's strings follow in the game font.
     */
    public static void surfaces(PoseStack pose, Vec3 camera) {
        if (WorldTags.surfacesIdle()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        float partial = client.getFrameTime();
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
                RenderType type = RenderType.textPolygonOffset(id);
                VertexConsumer vc = buffers.getBuffer(type);
                int alpha = argb >>> 24;
                vertex(vc, matrix, corners, 0, camera, alpha, 0F, 1F);
                vertex(vc, matrix, corners, 3, camera, alpha, 1F, 1F);
                vertex(vc, matrix, corners, 6, camera, alpha, 1F, 0F);
                vertex(vc, matrix, corners, 9, camera, alpha, 0F, 0F);
                buffers.endBatch(type);
            }

            @Override
            public void text(String text, int argb, double[] origin, float yaw, float pitch, float scale) {
                SurfaceText.draw(client.font, buffers, matrix, camera, text, argb, origin, yaw, pitch, scale);
            }
        });
        buffers.endBatch();
    }

    private static void vertex(VertexConsumer vc, Matrix4f matrix, double[] corners, int at, Vec3 camera, int alpha,
                               float u, float v) {
        vc.vertex(matrix, (float) (corners[at] - camera.x), (float) (corners[at + 1] - camera.y),
                        (float) (corners[at + 2] - camera.z))
                .color(255, 255, 255, alpha).uv(u, v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
