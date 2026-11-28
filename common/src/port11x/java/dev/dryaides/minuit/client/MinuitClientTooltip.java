package dev.dryaides.minuit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.internal.TipRuns;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.entity.ItemRenderer;

/**
 * Minuit's parts of a tip (header, lines, rows, rules, a mod's {@code TipPart}) inside one of the game's tooltips on
 * 1.19.2 and 1.18.2, in the inks of the box the game drew: the theme's when {@link ItemTipLook} themes it, the game's
 * otherwise. Item parts are left out here; {@link TipPipe} hands those to the game.
 */
@Internal
public final class MinuitClientTooltip implements ClientTooltipComponent {

    private final Tip whole;
    private Tip tip;
    private boolean held;
    /** The tip whose frame dressing (decor, shine, corner mark) this part draws round the game's box; null: none. */
    private final Tip dress;
    private Theme theme;
    private TipLayout layout;

    /** Measured in {@code theme}, the one the box is expected to wear (null: the game's box). */
    MinuitClientTooltip(Tip tip, Theme theme) {
        this(tip, theme, tip);
    }

    /** As {@link #MinuitClientTooltip(Tip, Theme)}, the box dressed as {@code dress}'s frame (null: left as is). */
    MinuitClientTooltip(Tip tip, Theme theme, Tip dress) {
        this.dress = TipLayout.dresses(dress) ? dress : null;
        this.whole = tip;
        this.held = heldNow();
        this.tip = TipRuns.withoutItems(tip.form(this.held));
        this.theme = theme;
        this.layout = TipLayout.of(GuiDraw.measure(), this.tip, theme);
    }

    /** Shift as the game reads it now, for a tip with a long form; inventory screens leave Shift free while hovering. */
    private boolean heldNow() {
        return this.whole.hasHeld() && BaseComponent.heldKeys().shift();
    }

    /** Switches to the other form when Shift changed since the last layout; the game asks the size before drawing. */
    private void follow() {
        boolean now = heldNow();
        if (now != this.held) {
            this.held = now;
            this.tip = TipRuns.withoutItems(this.whole.form(now));
            this.layout = TipLayout.of(GuiDraw.measure(), this.tip, this.theme);
        }
    }

    @Override
    public int getHeight() {
        follow();
        return this.layout.partsHeight();
    }

    @Override
    public int getWidth(Font font) {
        follow();
        return this.layout.partsWidth();
    }

    /** The game draws images after popping the box's depth, handing it as {@code z}: the parts go back up to it. */
    @Override
    public void renderImage(Font font, int x, int y, PoseStack pose, ItemRenderer items, int z) {
        ItemTipLook look = ItemTipLook.current();
        Theme box = look == null ? null : look.theme();
        GuiDraw d = new GuiDraw(pose);
        follow();
        if (box != this.theme) {
            // the box wears another theme than the one measured: same text, other inks
            this.theme = box;
            this.layout = TipLayout.of(d, this.tip, box);
        }
        pose.pushPose();
        try {
            pose.translate(0.0D, 0.0D, z);
            this.layout.drawInGameBox(d, this.dress, x, y);
        } finally {
            pose.popPose();
        }
    }
}
