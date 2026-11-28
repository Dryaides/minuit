package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.MenuLook;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import org.slf4j.LoggerFactory;

/**
 * The modpack's arrow pointer ({@link MenuLook#cursor}) as a GLFW cursor, made again on each resource reload, on the
 * render thread. Without one the window gets the system arrow back.
 */
public final class GameCursor {

    private static long made;

    private GameCursor() {
    }

    /** The pack's cursor handle, or 0 for the system arrow. */
    public static long handle() {
        return made;
    }

    /** Makes the pack's cursor, or drops it, and sets it on {@code window}. */
    public static void reload(long window) {
        long old = made;
        MenuLook.Cursor c = MenuLook.cursor();
        made = c == null ? 0L : create(c);
        if (made != 0L || old != 0L) {
            GLFW.glfwSetCursor(window, made);
        }
        if (old != 0L) {
            GLFW.glfwDestroyCursor(old);
        }
    }

    private static long create(MenuLook.Cursor c) {
        CursorPixels p = CursorPixels.load(c);
        if (p == null) {
            return 0L;
        }
        try (p; MemoryStack stack = MemoryStack.stackPush()) {
            GLFWImage image = GLFWImage.malloc(stack);
            image.set(p.width, p.height, p.rgba);
            long handle = GLFW.glfwCreateCursor(image, p.hotX, p.hotY);
            LoggerFactory.getLogger("minuit").info("minuit cursor {} made, {}x{}, handle {}", c.art().image(), p.width, p.height, handle);
            return handle;
        }
    }
}
