package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.ItemTipLook;
import dev.dryaides.minuit.Tip;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.TipLayout;
import dev.dryaides.minuit.internal.TipRuns;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/**
 * Minuit's parts of a tip (header, lines, rows, rules, a mod's {@code TipPart}) inside one of the game's tooltips, in
 * the inks of the box the game drew: the theme's when {@link ItemTipLook} themes it, the game's otherwise. Item parts
 * are left out here; {@link TipPipe} hands those to the game.
 */
@Internal
public final class MinuitClientTooltip implements ClientTooltipComponent {

    private final Tip tip;
    private Theme theme;
    private TipLayout layout;

    /** Measured in {@code theme}, the one the box is expected to wear (null: the game's box). */
    MinuitClientTooltip(Tip tip, Theme theme) {
        this.tip = TipRuns.withoutItems(tip);
        this.theme = theme;
        this.layout = TipLayout.of(GuiDraw.measure(), this.tip, theme);
    }

    @Override
    public int getHeight(Font font) {
        return this.layout.partsHeight();
    }

    @Override
    public int getWidth(Font font) {
        return this.layout.partsWidth();
    }

    @Override
    public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor g) {
        ItemTipLook look = ItemTipLook.current();
        Theme box = look == null ? null : look.theme();
        GuiDraw d = new GuiDraw(g);
        if (box != this.theme) {
            // the box wears another theme than the one measured: same text, other inks
            this.theme = box;
            this.layout = TipLayout.of(d, this.tip, box);
        }
        this.layout.drawParts(d, x, y);
    }
}
