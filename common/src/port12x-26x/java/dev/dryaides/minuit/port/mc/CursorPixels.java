package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.MenuLook;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Optional;

/**
 * The modpack's pointer image as RGBA bytes, scaled up by its whole factor, for {@link GameCursor} to hand to the
 * window library (GLFW up to 26.2, SDL3 from 26.3).
 */
public final class CursorPixels implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger("minuit");

    public final int width;
    public final int height;
    public final int hotX;
    public final int hotY;
    /** RGBA, row by row, {@code width * 4} bytes per row; freed by {@link #close}. */
    public final ByteBuffer rgba;

    private CursorPixels(int width, int height, int hotX, int hotY, ByteBuffer rgba) {
        this.width = width;
        this.height = height;
        this.hotX = hotX;
        this.hotY = hotY;
        this.rgba = rgba;
    }

    /** The pixels of {@code c}, or null (logged) when its image is missing or not a PNG. */
    public static CursorPixels load(MenuLook.Cursor c) {
        byte[] png;
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(GameIds.id(c.art().image()));
            if (res.isEmpty()) {
                LOG.warn("minuit cursor image {} is missing; keeping the system arrow", c.art().image());
                return null;
            }
            try (InputStream in = res.get().open()) {
                png = in.readAllBytes();
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("minuit cursor image {} unreadable: {}", c.art().image(), e.getMessage());
            return null;
        }
        ByteBuffer file = MemoryUtil.memAlloc(png.length);
        ByteBuffer pixels = null;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            file.put(png).flip();
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer comp = stack.mallocInt(1);
            pixels = STBImage.stbi_load_from_memory(file, w, h, comp, 4);
            if (pixels == null) {
                LOG.warn("minuit cursor image {} is not a PNG: {}", c.art().image(), STBImage.stbi_failure_reason());
                return null;
            }
            int s = c.scale();
            int sw = w.get(0) * s;
            int sh = h.get(0) * s;
            ByteBuffer scaled = MemoryUtil.memAlloc(sw * sh * 4);
            for (int y = 0; y < sh; y++) {
                for (int x = 0; x < sw; x++) {
                    scaled.putInt((y * sw + x) * 4, pixels.getInt(((y / s) * w.get(0) + x / s) * 4));
                }
            }
            return new CursorPixels(sw, sh, c.hotX() * s, c.hotY() * s, scaled);
        } finally {
            MemoryUtil.memFree(file);
            if (pixels != null) {
                STBImage.stbi_image_free(pixels);
            }
        }
    }

    @Override
    public void close() {
        MemoryUtil.memFree(rgba);
    }
}
