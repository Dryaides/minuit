package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.MenuLook;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLPixels;
import org.lwjgl.sdl.SDLSurface;
import org.lwjgl.sdl.SDL_Surface;
import org.slf4j.LoggerFactory;

/**
 * The modpack's arrow pointer ({@link MenuLook#cursor}) as an SDL3 colour cursor (26.3 left GLFW), made again on each
 * resource reload, on the render thread. Without one the system arrow comes back.
 */
public final class GameCursor {

    private static long made;

    private GameCursor() {
    }

    /** The pack's cursor handle, or 0 for the system arrow. */
    public static long handle() {
        return made;
    }

    /** Makes the pack's cursor, or drops it, and sets it; SDL has one pointer for the app, so {@code window} is unused. */
    public static void reload(long window) {
        long old = made;
        MenuLook.Cursor c = MenuLook.cursor();
        made = c == null ? 0L : create(c);
        if (made != 0L || old != 0L) {
            SDLMouse.SDL_SetCursor(made != 0L ? made : SDLMouse.SDL_GetDefaultCursor());
        }
        if (old != 0L) {
            SDLMouse.SDL_DestroyCursor(old);
        }
    }

    private static long create(MenuLook.Cursor c) {
        CursorPixels p = CursorPixels.load(c);
        if (p == null) {
            return 0L;
        }
        try (p) {
            SDL_Surface surface = SDLSurface.SDL_CreateSurfaceFrom(p.width, p.height, SDLPixels.SDL_PIXELFORMAT_RGBA32, p.rgba, p.width * 4);
            if (surface == null) {
                LoggerFactory.getLogger("minuit").warn("minuit cursor {}: no SDL surface; keeping the system arrow", c.art().image());
                return 0L;
            }
            try {
                long handle = SDLMouse.SDL_CreateColorCursor(surface, p.hotX, p.hotY);
                LoggerFactory.getLogger("minuit").info("minuit cursor {} made, {}x{}, handle {}", c.art().image(), p.width, p.height, handle);
                return handle;
            } finally {
                SDLSurface.SDL_DestroySurface(surface);
            }
        }
    }
}
