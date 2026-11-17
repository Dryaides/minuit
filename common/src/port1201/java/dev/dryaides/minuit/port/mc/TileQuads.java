package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * The tiles of one repeated texture in one buffer and one draw, 1.20.1. {@code GuiGraphics.blit} uploads and draws
 * each quad on its own; these are the same quads (corners, z 0, texture coordinates worked out as it does) with the
 * same shader and texture, so the pixels match. The caller sets the colour and blending, as for a blit.
 * Client only, not API.
 */
public final class TileQuads {

    private TileQuads() {
    }

    /** {@code boxes}: x, y, w, h, u, v, regionW, regionH per tile, as {@code Draw.blitTintedTiles} passes them. */
    public static void draw(GuiGraphics g, ResourceLocation id, int[] boxes, int count, int texW, int texH) {
        RenderSystem.setShaderTexture(0, id);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        Matrix4f pose = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0, at = 0; i < count; i++, at += 8) {
            int x1 = boxes[at];
            int y1 = boxes[at + 1];
            int x2 = x1 + boxes[at + 2];
            int y2 = y1 + boxes[at + 3];
            float u = boxes[at + 4];
            float v = boxes[at + 5];
            float u0 = (u + 0F) / texW;
            float u1 = (u + boxes[at + 6]) / texW;
            float v0 = (v + 0F) / texH;
            float v1 = (v + boxes[at + 7]) / texH;
            b.vertex(pose, x1, y1, 0F).uv(u0, v0).endVertex();
            b.vertex(pose, x1, y2, 0F).uv(u0, v1).endVertex();
            b.vertex(pose, x2, y2, 0F).uv(u1, v1).endVertex();
            b.vertex(pose, x2, y1, 0F).uv(u1, v0).endVertex();
        }
        BufferUploader.drawWithShader(b.end());
    }
}
