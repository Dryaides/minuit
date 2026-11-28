package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.List;
import java.util.function.Function;

/**
 * A list row with a label that ends, on the right, with an optional small tag, a strip of item icons and a count
 * ("pack", four icons, "6 items"), for {@link #renderer}. The icons are drawn at the row's icon place size, at most
 * {@link #maxIcons} of them; the rest is summed up by the {@link #count} text, or by "+K" without one. The label is
 * cut with "..." before the strip, so it never runs under it. Any row height the list allows works; inks follow
 * the row's text ink, selected or not.
 *
 * <pre>{@code
 * new ListComponent<>(box, 20, RowItemStrip.renderer(g -> new RowItemStrip(g.name())
 *         .tag("pack").items(g.icons()).maxIcons(4).count(g.size() + " items")), this::pick);
 * }</pre>
 */
@Incubating
public final class RowItemStrip {
    private static final int PAD = 5;
    private static final int GAP = 4;
    private static final int ICON_GAP = 1;
    private static final int DEFAULT_MAX = 4;

    private final String label;
    private String tag = "";
    private String count;
    private List<ItemView> items = List.of();
    private int maxIcons = DEFAULT_MAX;

    public RowItemStrip(String label) {
        this.label = label == null ? "" : label;
    }

    /** A small soft text before the icons; null or empty adds nothing. */
    public RowItemStrip tag(String text) {
        this.tag = text == null ? "" : text;
        return this;
    }

    /** The items shown as icons, in order; at most {@link #maxIcons} are drawn. */
    public RowItemStrip items(List<ItemView> items) {
        this.items = items == null ? List.of() : items;
        return this;
    }

    /** The most icons drawn, 4 by default; under 0 counts as 0. */
    public RowItemStrip maxIcons(int max) {
        this.maxIcons = Math.max(0, max);
        return this;
    }

    /** The text after the icons ("6 items"); without it, items past the cap show as "+K". */
    public RowItemStrip count(String text) {
        this.count = text == null || text.isEmpty() ? null : text;
        return this;
    }

    /** A list row renderer drawing each item's label and strip. */
    public static <T> ListComponent.RowRenderer<T> renderer(Function<T, RowItemStrip> row) {
        return (d, theme, item, box, hovered, selected) -> row.apply(item).draw(d, theme, box, selected);
    }

    void draw(Draw d, Theme theme, Box row, boolean selected) {
        Palette p = theme.palette();
        int face = selected ? p.primary() : p.well();
        int ink = RowLook.ink(p, face, selected, true);
        int soft = selected ? ink : RowLook.softInk(p, ink);
        int ty = RowLook.textY(row.y(), row.h());
        int right = row.x() + row.w() - PAD;
        int shown = Math.min(this.maxIcons, this.items.size());
        String tail = this.count != null ? this.count : this.items.size() > shown ? "+" + (this.items.size() - shown) : "";
        if (!tail.isEmpty()) {
            right -= d.width(tail);
            d.text(tail, right, ty, soft);
            right -= GAP;
        }
        int room = row.h() - 2;
        int side = ItemArt.rowWidth(ItemView.of("minecraft:air"), room);
        if (shown > 0 && side > 0) {
            int left = right - shown * side - (shown - 1) * ICON_GAP;
            for (int i = 0; i < shown; i++) {
                ItemArt.inRow(d, p, this.items.get(i), left + i * (side + ICON_GAP), row.y(), row.h(), room, ink, true);
            }
            right = left - GAP;
        }
        if (!this.tag.isEmpty()) {
            right -= d.width(this.tag);
            d.text(this.tag, right, ty, soft);
            right -= GAP;
        }
        int left = row.x() + PAD;
        if (right - left > 0) {
            d.textFit(this.label, left, ty, right - left, ink);
        }
    }
}
