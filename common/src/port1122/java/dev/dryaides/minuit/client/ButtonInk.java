package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.GameArea;
import dev.dryaides.minuit.internal.WholeGame;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.event.GuiScreenEvent;

/**
 * The label of the game's buttons and sliders in the theme's button ink while the whole-game pack is loaded
 * ({@link WholeGame#buttonText}), through the button's own label colour: 1.12.2 has no mixin to reach the draw. A
 * colour another mod set stays; the ink is written again each frame, since a button turns on and off.
 */
public final class ButtonInk {

    private static GuiScreen screen;
    private static List<GuiButton> buttons;
    private static final Set<GuiButton> INKED = Collections.newSetFromMap(new WeakHashMap<GuiButton, Boolean>());

    private ButtonInk() {
    }

    public static void initialised(GuiScreenEvent.InitGuiEvent.Post event) {
        screen = event.getGui();
        buttons = event.getButtonList();
    }

    public static void draw(GuiScreenEvent.DrawScreenEvent.Pre event) {
        if (event.getGui() != screen || buttons == null) {
            return;
        }
        boolean on = WholeGame.on(GameArea.MENUS);
        for (GuiButton b : buttons) {
            boolean ours = INKED.contains(b);
            if (!ours && b.packedFGColour != 0) {
                continue;
            }
            if (on && b.enabled && hovered(b, event.getMouseX(), event.getMouseY())) {
                b.packedFGColour = 0; // the game's own hover yellow; the theme has no hover text role
                INKED.add(b);
            } else if (on) {
                int ink = WholeGame.buttonText(0xFFFFFFFF, b.enabled) & 0xFFFFFF;
                b.packedFGColour = ink == 0 ? 0x010101 : ink; // 0 reads as unset
                INKED.add(b);
            } else if (ours) {
                b.packedFGColour = 0;
                INKED.remove(b);
            }
        }
    }

    private static boolean hovered(GuiButton b, int mouseX, int mouseY) {
        return b.visible && mouseX >= b.x && mouseY >= b.y && mouseX < b.x + b.width && mouseY < b.y + b.height;
    }
}
