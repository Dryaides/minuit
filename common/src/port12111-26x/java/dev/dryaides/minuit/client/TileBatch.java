package dev.dryaides.minuit.client;

import dev.dryaides.minuit.port.mc.GameAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/**
 * The tiles of one repeated texture sent to the game's GUI render state as one group. The game places each element
 * above the highest earlier element its box touches, a walk over every element already queued; side by side tiles
 * touch, so a panel of hundreds of tiles nested hundreds of levels deep and the walk grew with the square of the
 * count (60 to 76 % of the render thread on a minuit screen, spark, 26.1.2).
 *
 * <p>The first tile is queued with the group's whole box as its bounds, so it lands above everything any tile
 * touches; the others join its level. Each tile is the quad {@code GuiGraphicsExtractor.blit} would queue, with the
 * same texture, colour, pose and scissor; a tile the game would drop (wholly outside the scissor) is dropped.
 * The pixels are the same: no tile covers another, and nothing earlier that a tile covers ends up above it.
 */
final class TileBatch {
    private TileBatch() {
    }

    /** False when this game version hides what the group needs: the caller then blits each tile itself. */
    static boolean add(GuiGraphicsExtractor g, Identifier id, int[] boxes, int count, int texW, int texH, int color) {
        GuiRenderState state = GameAccess.guiState(g);
        if (state == null) {
            return false;
        }
        ScreenRectangle scissor = GameAccess.scissor(g);
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(id);
        TextureSetup setup = TextureSetup.singleTexture(texture.getTextureView(), texture.getSampler());
        Matrix3x2f pose = new Matrix3x2f(g.pose());
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (int i = 0, at = 0; i < count; i++, at += 8) {
            left = Math.min(left, boxes[at]);
            top = Math.min(top, boxes[at + 1]);
            right = Math.max(right, boxes[at] + boxes[at + 2]);
            bottom = Math.max(bottom, boxes[at + 1] + boxes[at + 3]);
        }
        ScreenRectangle all = new BlitRenderState(RenderPipelines.GUI_TEXTURED, setup, pose, left, top, right, bottom,
                0F, 0F, 0F, 0F, color, scissor).bounds();
        if (all == null) {
            return true;
        }
        boolean placed = false;
        for (int i = 0, at = 0; i < count; i++, at += 8) {
            int x = boxes[at];
            int y = boxes[at + 1];
            int w = boxes[at + 2];
            int h = boxes[at + 3];
            float u = boxes[at + 4];
            float v = boxes[at + 5];
            // the texture coordinates exactly as GuiGraphicsExtractor.blit works them out
            float u0 = (u + 0F) / texW;
            float u1 = (u + boxes[at + 6]) / texW;
            float v0 = (v + 0F) / texH;
            float v1 = (v + boxes[at + 7]) / texH;
            BlitRenderState tile = new BlitRenderState(RenderPipelines.GUI_TEXTURED, setup, pose, x, y, x + w, y + h,
                    u0, u1, v0, v1, color, scissor);
            if (tile.bounds() == null) {
                continue;
            }
            if (placed) {
                state.addBlitToCurrentLayer(tile);
            } else {
                state.addGuiElement(new BlitRenderState(RenderPipelines.GUI_TEXTURED, setup, pose, x, y, x + w, y + h,
                        u0, u1, v0, v1, color, scissor, all));
                placed = true;
            }
        }
        return true;
    }

    /**
     * Boxes that do not overlap, x0, y0, x1, y1, argb each, as {@code GuiGraphicsExtractor.fill} would queue them one
     * by one, sent as one group the same way as the tiles above. False when the caller must fill each itself.
     */
    static boolean fills(GuiGraphicsExtractor g, int[] rects, int count) {
        GuiRenderState state = GameAccess.guiState(g);
        if (state == null) {
            return false;
        }
        ScreenRectangle scissor = GameAccess.scissor(g);
        TextureSetup none = TextureSetup.noTexture();
        Matrix3x2f pose = new Matrix3x2f(g.pose());
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (int i = 0, at = 0; i < count; i++, at += 5) {
            left = Math.min(left, rects[at]);
            top = Math.min(top, rects[at + 1]);
            right = Math.max(right, rects[at + 2]);
            bottom = Math.max(bottom, rects[at + 3]);
        }
        // fill() swaps each corner pair so the larger comes first; the states here are made the same way
        ScreenRectangle all = new ColoredRectangleRenderState(RenderPipelines.GUI, none, pose, right, bottom, left, top,
                0, 0, scissor).bounds();
        if (all == null) {
            return true;
        }
        boolean placed = false;
        for (int i = 0, at = 0; i < count; i++, at += 5) {
            int color = rects[at + 4];
            ColoredRectangleRenderState box = new ColoredRectangleRenderState(RenderPipelines.GUI, none, pose,
                    rects[at + 2], rects[at + 3], rects[at], rects[at + 1], color, color, scissor);
            if (box.bounds() == null) {
                continue;
            }
            if (placed) {
                state.addGlyphToCurrentLayer(box);
            } else {
                state.addGuiElement(new ColoredRectangleRenderState(RenderPipelines.GUI, none, pose,
                        rects[at + 2], rects[at + 3], rects[at], rects[at + 1], color, color, scissor, all));
                placed = true;
            }
        }
        return true;
    }

    private static ColoredRectangleRenderState[] segBoxes = new ColoredRectangleRenderState[0];
    private static Matrix3x2f[] segPoses = new Matrix3x2f[0];

    /**
     * Strokes x0, y0, x1, y1, width each, as {@code Draw.rotatedRect} would queue them one by one (the unit fill under
     * a turned pose), sent as one group the same way, in order. Unlike {@link #fills} they may overlap; the callers
     * send one ink pass per group, so the order inside a group only matters where two inks of one pass cross.
     */
    static boolean segments(GuiGraphicsExtractor g, float[] coords, int[] inks, int count) {
        GuiRenderState state = GameAccess.guiState(g);
        if (state == null) {
            return false;
        }
        ScreenRectangle scissor = GameAccess.scissor(g);
        TextureSetup none = TextureSetup.noTexture();
        if (segBoxes.length < count) {
            segBoxes = new ColoredRectangleRenderState[Math.max(count, segBoxes.length * 2)];
            segPoses = new Matrix3x2f[segBoxes.length];
        }
        ColoredRectangleRenderState[] boxes = segBoxes;
        Matrix3x2f[] poses = segPoses;
        java.util.Arrays.fill(boxes, 0, count, null);
        java.util.Arrays.fill(poses, 0, count, null);
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (int i = 0, at = 0; i < count; i++, at += 5) {
            float dx = coords[at + 2] - coords[at];
            float dy = coords[at + 3] - coords[at + 1];
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            float width = coords[at + 4];
            if (len < 1e-3F || width <= 0F) {
                continue;
            }
            float half = width / 2F / len;
            Matrix3x2f pose = new Matrix3x2f(g.pose())
                    .translate(coords[at] + dy * half, coords[at + 1] - dx * half)
                    .rotate((float) Math.atan2(dy, dx))
                    .scale(len, width);
            // fill(0, 0, 1, 1) swaps each corner pair so the larger comes first
            ColoredRectangleRenderState box = new ColoredRectangleRenderState(RenderPipelines.GUI, none, pose,
                    1, 1, 0, 0, inks[i], inks[i], scissor);
            ScreenRectangle b = box.bounds();
            if (b == null) {
                continue;
            }
            boxes[i] = box;
            poses[i] = pose;
            left = Math.min(left, b.left());
            top = Math.min(top, b.top());
            right = Math.max(right, b.right());
            bottom = Math.max(bottom, b.bottom());
        }
        if (left > right) {
            return true;
        }
        ScreenRectangle all = new ScreenRectangle(left, top, right - left, bottom - top);
        boolean placed = false;
        for (int i = 0; i < count; i++) {
            if (boxes[i] == null) {
                continue;
            }
            if (placed) {
                state.addGlyphToCurrentLayer(boxes[i]);
            } else {
                state.addGuiElement(new ColoredRectangleRenderState(RenderPipelines.GUI, none, poses[i],
                        1, 1, 0, 0, inks[i], inks[i], scissor, all));
                placed = true;
            }
        }
        return true;
    }
}
