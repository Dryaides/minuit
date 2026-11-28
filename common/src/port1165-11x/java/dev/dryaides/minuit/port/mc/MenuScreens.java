package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.client.MinuitContainerScreen;
import dev.dryaides.minuit.client.MinuitScreen;
import dev.dryaides.minuit.internal.MenuLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.ArrayList;
import java.util.List;

/** What {@link MenuLook} needs from a game screen on 1.16.5 to 1.19.2: its kind and its widget boxes. */
public final class MenuScreens {

    private MenuScreens() {
    }

    /** The screen's {@link MenuLook} kind, or null for minuit's own screens, containers and in-world screens but pause. */
    public static String kind(Object screen) {
        if (screen instanceof TitleScreen) {
            return MenuLook.TITLE;
        }
        if (screen instanceof PauseScreen) {
            return MenuLook.PAUSE;
        }
        if (screen instanceof MinuitScreen || screen instanceof MinuitContainerScreen<?>
                || screen instanceof AbstractContainerScreen<?> || Minecraft.getInstance().level != null) {
            return null;
        }
        return MenuLook.MENUS;
    }

    /** The screen's visible widgets in the order the screen added them, the anchors {@code button.<n>} count in. */
    public static List<Box> widgets(Screen screen) {
        List<Box> out = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget && ((AbstractWidget) child).visible) {
                AbstractWidget w = (AbstractWidget) child;
                out.add(new Box("button." + out.size(), w.x, w.y, w.getWidth(), w.getHeight()));
            }
        }
        return out;
    }
}
