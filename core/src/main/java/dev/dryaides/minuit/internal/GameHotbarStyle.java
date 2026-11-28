package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;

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
