package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.FrameStyle;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Shapes;

/**
 * A family wearing the game's own art on the HUD hotbar and the inventory slot, under any palette: the bar, the held
 * cell's frame drawn 3 px out from the 18 px well, and the slot. Where the renderer has no game art
 * ({@link Draw#guiPart} false) the wrapped family draws its own. Not API; reach it through
 * {@code Theme#withGameHotbar}.
 */
public final class GameHotbarStyle extends DelegatingFrameStyle {
    public GameHotbarStyle(FrameStyle base) {
        super(base);
    }

    @Override
    public void hotbar(Draw d, Palette p, int x, int y) {
        if (!d.guiPart(GuiPart.HOTBAR, x, y, 182, 22, 1F)) {
            this.base.hotbar(d, p, x, y);
        }
    }

    @Override
    public void hotbarSelection(Draw d, Palette p, int x, int y) {
        if (!d.guiPart(GuiPart.HOTBAR_SELECTION, x - 3, y - 3, 24, 23, 1F)) {
            this.base.hotbarSelection(d, p, x, y);
        }
    }

    @Override
    public void slot(Draw d, Palette p, int x, int y, boolean hovered, boolean marked) {
        if (!d.guiPart(GuiPart.SLOT, x, y, 18, 18, 1F)) {
            this.base.slot(d, p, x, y, hovered, marked);
            return;
        }
        if (hovered) {
            d.fill(x + 1, y + 1, x + 17, y + 17, Shapes.SLOT_HOVER_BACK);
        }
        if (marked) {
            Shapes.ring(d, x, y, 18, 18, 0, p.accent());
        }
    }
}
