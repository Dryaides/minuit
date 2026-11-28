package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import dev.dryaides.minuit.internal.TileRaster;
import dev.dryaides.minuit.internal.port.SurfaceSink;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The HUD layer of {@link WorldBubbles} and {@link WorldTags}: draws the 1.21.1 client's {@link GameWorldView}; and
 * the world pass of surface tags. Render thread only.
 */
public final class BubbleLayer {
    /** Below this the quad is hardly seen but its depth would still cut translucent things drawn behind it. */
    private static final int MIN_ALPHA = 16;

    private static final Matrix4f IDENTITY = new Matrix4f();

    private BubbleLayer() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (WorldBubbles.quiet() && !WorldTags.any()) {
            return;
        }
        GuiDraw d = new GuiDraw(graphics);
        BubbleFrame.draw(d, new GameWorldView(Minecraft.getInstance(), d.guiWidth(), d.guiHeight(), partial), partial);
    }

    /**
     * Surface tags as flat quads on their faces, from the loader's world event after entities. On 1.21.1 the
     * camera's rotation is on the model-view stack there and entities draw with an identity pose, so the quads do
     * too, whatever pose the event carries; {@code camera} is the render camera's position. Map-in-a-frame render
     * type: depth tested, polygon offset, full bright; a panel's strings follow in the game font.
     */
    public static void surfaces(Vec3 camera) {
        if (WorldTags.surfacesIdle()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        float partial = client.getTimer().getGameTimeDeltaPartialTick(false);
        GameWorldView view = new GameWorldView(client, client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight(), partial);
        MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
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
                vertex(vc, corners, 0, camera, alpha, 0F, 1F);
                vertex(vc, corners, 3, camera, alpha, 1F, 1F);
                vertex(vc, corners, 6, camera, alpha, 1F, 0F);
                vertex(vc, corners, 9, camera, alpha, 0F, 0F);
                buffers.endBatch(type);
            }

            @Override
            public void text(String text, int argb, double[] origin, float yaw, float pitch, float scale) {
                SurfaceText.draw(client.font, buffers, IDENTITY, camera, text, argb, origin, yaw, pitch, scale);
            }
        });
        buffers.endBatch();
    }

    private static void vertex(VertexConsumer vc, double[] corners, int at, Vec3 camera, int alpha, float u, float v) {
        vc.addVertex(IDENTITY, (float) (corners[at] - camera.x), (float) (corners[at + 1] - camera.y),
                        (float) (corners[at + 2] - camera.z))
                .setColor(255, 255, 255, alpha).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }
}
