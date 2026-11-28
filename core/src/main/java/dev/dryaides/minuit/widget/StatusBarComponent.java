package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * A phone's status bar: one thin row with items run from the left edge, items run back from the right edge, and a
 * centred text such as a clock, all in one ink. Items are icons, short texts or a small meter (a battery body
 * filled from 0 to 1). Texts and meter levels are read again on every frame, so a mod refreshes them by changing
 * what its suppliers return. No interaction.
 *
 * <p>Layout: the first left item starts {@value #PAD} px in from the box's left edge, the last right item ends
 * {@value #PAD} px in from its right edge, items sit {@value #GAP} px apart, and the centre text is centred on the
 * box. Each item is centred on the box's height; icons are fitted to the height less 2.
 */
public class StatusBarComponent extends BaseComponent {

    /** Space between the box's side edges and the first item on each side. */
    public static final int PAD = 2;
    /** Space between two items on the same side. */
    public static final int GAP = 4;

    private static final int FONT_H = 8;

    /** One thing in the bar: an icon, a text or a meter. Made with {@link #icon}, {@link #text} or {@link #meter}. */
    @Incubating
    public static final class Item {
        private final IconArt art;
        private final Icon icon;
        private final Supplier<String> text;
        private final DoubleSupplier level;

        private Item(IconArt art, Icon icon, Supplier<String> text, DoubleSupplier level) {
            this.art = art;
            this.icon = icon;
            this.text = text;
            this.level = level;
        }
    }

    private final List<Item> left = new ArrayList<>();
    private final List<Item> right = new ArrayList<>();
    private Supplier<String> center = () -> "";
    private int ink;
    private int fill;

    @Incubating
    public StatusBarComponent(Box box) {
        super(box);
    }

    /** A built-in icon, drawn as the theme draws it ({@link Theme#icon}). */
    @Incubating
    public static Item icon(Icon icon) {
        return new Item(null, icon, null, null);
    }

    /** Any art as an icon. */
    @Incubating
    public static Item icon(IconArt art) {
        return new Item(art, null, null, null);
    }

    /** A short fixed text. */
    @Incubating
    public static Item text(String text) {
        return new Item(null, null, () -> text, null);
    }

    /** A short text read on every frame. */
    @Incubating
    public static Item text(Supplier<String> text) {
        return new Item(null, null, text, null);
    }

    /**
     * A battery: a body drawn with the theme's bar ({@link FrameStyle#bar}), filled to {@code level} (0 to 1, read
     * on every frame), with a terminal nub on its right in the ink.
     */
    @Incubating
    public static Item meter(DoubleSupplier level) {
        return new Item(null, null, null, level);
    }

    /** Adds items after the ones already on the left, running rightwards. */
    @Incubating
    public StatusBarComponent left(Item... items) {
        this.left.addAll(List.of(items));
        return this;
    }

    /** Adds items on the right; the first one given sits leftmost, the last one against the right edge. */
    @Incubating
    public StatusBarComponent right(Item... items) {
        this.right.addAll(List.of(items));
        return this;
    }

    /** The centred text. */
    @Incubating
    public StatusBarComponent center(String text) {
        this.center = () -> text;
        return this;
    }

    /** The centred text, read on every frame. */
    @Incubating
    public StatusBarComponent center(Supplier<String> text) {
        this.center = text == null ? () -> "" : text;
        return this;
    }

    /** The ink of every item and of the text, as 0xAARRGGBB; 0 (the default) takes the palette's text colour. */
    @Incubating
    public StatusBarComponent ink(int argb) {
        this.ink = argb;
        return this;
    }

    /** The meter's fill colour, as 0xAARRGGBB; 0 (the default) takes the palette's good colour. */
    @Incubating
    public StatusBarComponent meterFill(int argb) {
        this.fill = argb;
        return this;
    }

    private int room() {
        return Math.max(1, this.h - 2);
    }

    private int meterH() {
        return Math.max(4, room() * 2 / 3);
    }

    private IconArt art(Item item, Theme theme) {
        return item.icon != null ? theme.mark(item.icon) : item.art;
    }

    private static String text(Item item) {
        String s = item.text.get();
        return s == null ? "" : s;
    }

    private int width(Draw d, Theme theme, Item item) {
        if (item.text != null) {
            return d.width(text(item));
        }
        if (item.level != null) {
            return meterH() * 2 + 1;
        }
        IconArt art = art(item, theme);
        return art == null ? 0 : Math.round(art.width() * ItemArt.scale(d, art, room()));
    }

    private void drawItem(Draw d, Theme theme, Item item, int x, int ink, int fill) {
        if (item.text != null) {
            d.text(text(item), x, this.y + (this.h - FONT_H) / 2, ink);
        } else if (item.level != null) {
            int bh = meterH();
            int bw = bh * 2;
            int by = this.y + (this.h - bh) / 2;
            float value = (float) Math.max(0.0, Math.min(1.0, item.level.getAsDouble()));
            theme.frame().bar(d, theme.palette(), x, by, bw, bh, value, fill);
            int nub = Math.max(1, bh / 4);
            d.fill(x + bw, by + nub, x + bw + 1, by + bh - nub, ink);
        } else {
            ItemArt.inRow(d, theme.palette(), art(item, theme), x, this.y, this.h, room(), ink, this.active());
        }
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        int ink = this.ink != 0 ? this.ink : p.text();
        int fill = this.fill != 0 ? this.fill : p.good();
        int at = this.x + PAD;
        for (Item item : this.left) {
            drawItem(d, theme, item, at, ink, fill);
            at += width(d, theme, item) + GAP;
        }
        int end = this.x + this.w - PAD;
        for (int i = this.right.size() - 1; i >= 0; i--) {
            Item item = this.right.get(i);
            int w = width(d, theme, item);
            drawItem(d, theme, item, end - w, ink, fill);
            end -= w + GAP;
        }
        String c = this.center.get();
        if (c != null && !c.isEmpty()) {
            d.text(c, this.x + (this.w - d.width(c)) / 2, this.y + (this.h - FONT_H) / 2, ink);
        }
    }
}
