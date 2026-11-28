package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import dev.dryaides.minuit.internal.TileRaster;
import dev.dryaides.minuit.internal.port.SurfaceSink;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * The HUD layer of {@link WorldBubbles} and the world tags: bubbles first, then tags, over a {@link GameWorldView};
 * and the world pass of surface tags. Render thread only.
 */
public final class BubbleLayer {
    /** Below this the quad is hardly seen but its depth would still cut translucent things drawn behind it. */
    private static final int MIN_ALPHA = 16;

    private BubbleLayer() {
    }

    public static void render(float partial) {
        if (WorldBubbles.quiet() && !WorldTags.any()) {
            return;
        }
        GuiDraw d = new GuiDraw();
        BubbleFrame.draw(d, new GameWorldView(Minecraft.getMinecraft(), d.guiWidth(), d.guiHeight(), partial), partial);
    }

    /**
     * Surface tags as flat quads on their faces, from {@code RenderWorldLastEvent}: the GL origin is then the view
     * entity's interpolated position. Depth tested, polygon offset, full bright; a panel's strings follow in the
     * game font under the same offset.
     */
    public static void surfaces(float partial) {
        if (WorldTags.surfacesIdle()) {
            return;
        }
        Minecraft client = Minecraft.getMinecraft();
        Entity eye = client.getRenderViewEntity();
        if (eye == null) {
            return;
        }
        double cx = eye.lastTickPosX + (eye.posX - eye.lastTickPosX) * partial;
        double cy = eye.lastTickPosY + (eye.posY - eye.lastTickPosY) * partial;
        double cz = eye.lastTickPosZ + (eye.posZ - eye.lastTickPosZ) * partial;
        ScaledResolution screen = new ScaledResolution(client);
        GameWorldView view = new GameWorldView(client, screen.getScaledWidth(), screen.getScaledHeight(), partial);
        TileRaster.measure(client.fontRenderer::getStringWidth);
        GlStateManager.pushMatrix();
        GlStateManager.enableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.enablePolygonOffset();
        GlStateManager.doPolygonOffset(-3F, -3F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        WorldTags.surfaces(view, partial, new SurfaceSink() {
            @Override
            public void quad(String texture, int argb, double[] corners) {
                ResourceLocation id = GameIds.id(texture);
                int alpha = argb >>> 24;
                if (id == null || alpha < MIN_ALPHA) {
                    return;
                }
                client.getTextureManager().bindTexture(id);
                GlStateManager.color(1F, 1F, 1F, 1F);
                Tessellator tessellator = Tessellator.getInstance();
                BufferBuilder b = tessellator.getBuffer();
                b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
                b.pos(corners[0] - cx, corners[1] - cy, corners[2] - cz).tex(0, 1).color(255, 255, 255, alpha).endVertex();
                b.pos(corners[3] - cx, corners[4] - cy, corners[5] - cz).tex(1, 1).color(255, 255, 255, alpha).endVertex();
                b.pos(corners[6] - cx, corners[7] - cy, corners[8] - cz).tex(1, 0).color(255, 255, 255, alpha).endVertex();
                b.pos(corners[9] - cx, corners[10] - cy, corners[11] - cz).tex(0, 0).color(255, 255, 255, alpha).endVertex();
                tessellator.draw();
            }

            @Override
            public void text(String text, int argb, double[] origin, float yaw, float pitch, float scale) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(origin[0] - cx, origin[1] - cy, origin[2] - cz);
                GlStateManager.rotate(yaw, 0F, 1F, 0F);
                GlStateManager.rotate(pitch, 1F, 0F, 0F);
                GlStateManager.scale(scale, -scale, scale);
                client.fontRenderer.drawString(text, 0F, 0F, argb, false);
                GlStateManager.popMatrix();
            }
        });
        GlStateManager.disablePolygonOffset();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }
}
