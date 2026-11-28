package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.mixin.client.AdvancementToastIconAccessor;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * What the shared 12111-26x code reads from the game in a way each version reaches differently. 26.x: the GUI
 * render state by reflection (the 26.x jars keep Mojang names), the FOV from the camera, the toast icon by accessor.
 */
public final class GameAccess {
    private static final Field STATE;
    private static final Field SCISSOR;
    private static final Method PEEK;

    static {
        Field state = null;
        Field scissor = null;
        Method peek = null;
        try {
            state = GuiGraphicsExtractor.class.getDeclaredField("guiRenderState");
            state.setAccessible(true);
            scissor = GuiGraphicsExtractor.class.getDeclaredField("scissorStack");
            scissor.setAccessible(true);
            peek = scissor.getType().getDeclaredMethod("peek");
            peek.setAccessible(true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            state = null;
            LoggerFactory.getLogger("minuit").info("GUI tile batching off, panels blit tile by tile ({})", e.toString());
        }
        STATE = state;
        SCISSOR = scissor;
        PEEK = peek;
    }

    private GameAccess() {
    }

    /** Null when this game version hides it: the caller then blits each tile itself. */
    public static GuiRenderState guiState(GuiGraphicsExtractor g) {
        if (STATE == null) {
            return null;
        }
        try {
            return (GuiRenderState) STATE.get(g);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static ScreenRectangle scissor(GuiGraphicsExtractor g) {
        try {
            return (ScreenRectangle) PEEK.invoke(SCISSOR.get(g));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static float fov(Camera camera, float partialTick) {
        return camera.getFov();
    }

    public static ItemStack advancementIcon(Object toast, DisplayInfo display) {
        return ((AdvancementToastIconAccessor) toast).minuit$iconItem();
    }
}
