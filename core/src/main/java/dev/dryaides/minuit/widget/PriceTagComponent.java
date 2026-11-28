package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.AmountFormat;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.List;
import java.util.function.LongFunction;

/**
 * A price in a colour of your choice, written short and shrunk to fit its box: "5B", "25K". A currency adds its
 * icon in front.
 *
 * <pre>{@code
 * Currency gems = Currency.of("Gems", ItemView.of("minecraft:emerald"));
 * add(new PriceTagComponent(at(new Box("price", 10, 10, 40, 11)), 25_000L).currency(gems).tint(0xFF7A4DD8));
 * }</pre>
 *
 * <p>{@link #tint(int)} is the era or tier colour; 0 takes the palette's {@link Palette#valueInk() value ink}. The text keeps at least a
 * 4.5 contrast against the panel, so a dark tint on a dark theme is lifted to stay readable. The amount is
 * written by {@link AmountFormat#compact} unless {@link #format} says otherwise; when the box is too narrow the
 * text shrinks to half size, then is cut with dots. Hovering shows the full amount when it was shortened.
 * {@link PriceTag} draws a price inside your own widget instead.
 */
@Incubating
public class PriceTagComponent extends BaseComponent {
    private static final float FLOOR = 0.5F;

    private long amount;
    private Currency currency;
    private int tint;
    private boolean alignRight;
    private LongFunction<String> format = AmountFormat::compact;

    public PriceTagComponent(Box box, long amount) {
        super(box);
        this.amount = amount;
    }

    public PriceTagComponent amount(long amount) {
        this.amount = amount;
        return this;
    }

    public long amount() {
        return amount;
    }

    /** The icon drawn before the amount and the name in the tooltip; null for no icon. */
    public PriceTagComponent currency(Currency currency) {
        this.currency = currency;
        return this;
    }

    /** The colour of the amount, as 0xAARRGGBB or 0xRRGGBB; 0 for the palette's {@link Palette#valueInk() value ink}. */
    public PriceTagComponent tint(int tint) {
        this.tint = tint;
        return this;
    }

    /** How the amount is written; null for {@link AmountFormat#compact}. */
    public PriceTagComponent format(LongFunction<String> format) {
        this.format = format == null ? AmountFormat::compact : format;
        return this;
    }

    /** True to keep the price against the box's right edge. */
    public PriceTagComponent alignRight(boolean alignRight) {
        this.alignRight = alignRight;
        return this;
    }

    @Override
    public PriceTagComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /** The width the price wants at full size in {@code t}: its icon, a gap and the text. */
    public int naturalWidth(Theme t) {
        return iconWidth(t) + Math.max(0, TextMeasure.width(format.apply(amount)) - 1);
    }

    private int iconWidth(Theme t) {
        return currency == null ? 0 : currency.icon(t).width() + PriceTag.GAP;
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Palette p = t.palette();
        int base = tint == 0 ? p.valueInk() : tint;
        int ink = active() ? Ink.readable(p, base, FormLook.surface(p), Ink.TEXT) : p.disabledText();
        String text = format.apply(amount);
        IconArt icon = currency == null ? null : currency.icon(t);
        int iconW = icon == null ? 0 : icon.width() + PriceTag.GAP;
        int room = w - iconW;
        if (room < 1) {
            return;
        }
        int textW = Math.min(Math.max(0, d.width(text) - 1), room);
        int left = alignRight ? x + w - iconW - textW : x;
        if (icon != null) {
            icon.draw(d, left, y + (h - icon.height()) / 2, ink, 1F);
        }
        d.textShrink(text, left + iconW, y, (alignRight ? textW : room) + 1, h, FLOOR, ink);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        if (tooltipLines() != null) {
            return tooltipLines();
        }
        String full = Currency.grouped(amount);
        if (full.equals(format.apply(amount))) {
            return null;
        }
        String name = currency == null ? "" : currency.name();
        return List.of(name.isEmpty() ? full : full + " " + name);
    }
}
