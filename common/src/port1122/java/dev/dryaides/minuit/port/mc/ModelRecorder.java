package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.ModelBounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * Records the posed vertices of one entity draw through GL feedback mode: 1.12.2 models are display lists
 * transformed on the GPU, so no Java buffer ever sees a transformed vertex. Client only, not API.
 */
final class ModelRecorder {

    /** Half the cube, in blocks, that the measure pass sees; feedback drops what the projection clips. */
    private static final float REACH = 64F;
    private static final int MAX_FLOATS = 1 << 22;

    private static FloatBuffer feedback = GLAllocation.createDirectFloatBuffer(1 << 18);
    private static final IntBuffer VIEWPORT = GLAllocation.createDirectIntBuffer(16);

    private ModelRecorder() {
    }

    /** Draws the entity once at the origin in its own space; false when the feedback buffer overflowed. */
    static boolean record(Entity entity, ModelBounds bounds) {
        while (true) {
            int used = pass(entity);
            if (used >= 0) {
                read(used, bounds);
                return true;
            }
            if (feedback.capacity() >= MAX_FLOATS) {
                return false;
            }
            feedback = GLAllocation.createDirectFloatBuffer(feedback.capacity() * 4);
        }
    }

    private static int pass(Entity entity) {
        VIEWPORT.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        feedback.clear();
        GL11.glFeedbackBuffer(GL11.GL_3D, feedback);
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(-REACH, REACH, -REACH, REACH, -REACH, REACH);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        manager.setRenderShadow(false);
        GL11.glRenderMode(GL11.GL_FEEDBACK);
        int used;
        try {
            manager.renderEntity(entity, 0D, 0D, 0D, 0F, 1F, false);
        } finally {
            used = GL11.glRenderMode(GL11.GL_RENDER);
            manager.setRenderShadow(true);
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.popMatrix();
        }
        return used;
    }

    /** Walks the GL_3D tokens and maps each window vertex back through the viewport and the ortho cube. */
    private static void read(int used, ModelBounds bounds) {
        float vx = VIEWPORT.get(0);
        float vy = VIEWPORT.get(1);
        float vw = Math.max(1, VIEWPORT.get(2));
        float vh = Math.max(1, VIEWPORT.get(3));
        int i = 0;
        while (i < used) {
            int token = (int) feedback.get(i++);
            int vertices;
            if (token == GL11.GL_POLYGON_TOKEN) {
                vertices = (int) feedback.get(i++);
            } else if (token == GL11.GL_LINE_TOKEN || token == GL11.GL_LINE_RESET_TOKEN) {
                vertices = 2;
            } else if (token == GL11.GL_POINT_TOKEN || token == GL11.GL_BITMAP_TOKEN
                    || token == GL11.GL_DRAW_PIXEL_TOKEN || token == GL11.GL_COPY_PIXEL_TOKEN) {
                vertices = 1;
            } else if (token == GL11.GL_PASS_THROUGH_TOKEN) {
                i++;
                continue;
            } else {
                return;
            }
            for (int v = 0; v < vertices && i + 2 < used; v++, i += 3) {
                float x = ((feedback.get(i) - vx) / vw * 2F - 1F) * REACH;
                float y = ((feedback.get(i + 1) - vy) / vh * 2F - 1F) * REACH;
                // glOrtho maps eye z to -z; the depth range is GL's default [0, 1].
                float z = -(feedback.get(i + 2) * 2F - 1F) * REACH;
                bounds.add(x, y, z);
            }
        }
    }
}
