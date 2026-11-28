package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.PressStyle;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * What one card row of a list shows, for {@link #renderer}: a title and a soft second line, a tinted frame for the
 * player's own entry or a phase, a stack of player heads, badges, and room kept on the right for a trailing
 * widget the list's {@link ListComponent#rowWidgets} places there (a Join button). A rooms list and a room rail
 * built from the same cards share one look.
 *
 * <pre>{@code
 * new ListComponent<>(box, 30, RowCard.renderer(room -> new RowCard(room.name())
 *         .subtitle(room.map()).accent(room.isMine()).heads(room.skins()).badge(room.phase()).trailing(44)), this::open);
 * }</pre>
 */
@Incubating
public final class RowCard {
    private static final int PAD = 5;
    private static final int GAP = 4;
    private static final int MAX_HEADS = 4;
    private static final int HEAD_STEP = 3;
    private static final int MUTE_ALPHA = 0x70;

    private final String title;
    private String subtitle = "";
    private boolean accent;
    private int tint;
    private int titleColour;
    private IconArt icon;
    private Icon kitIcon;
    private int leaderRing;
    private boolean ringed;
    private boolean muted;
    private List<AsyncImage> heads = List.of();
    private final List<String> badges = new ArrayList<>(2);
    private int trailing;

    public RowCard(String title) {
        this.title = title == null ? "" : title;
    }

    public RowCard subtitle(String text) {
        this.subtitle = text == null ? "" : text;
        return this;
    }

    /** The frame tinted in the theme's accent, marking the player's own entry. */
    public RowCard accent(boolean accent) {
        this.accent = accent;
        return this;
    }

    /** The frame tinted toward {@code argb} (a phase colour), in the place of the accent tint and over it; 0 for none. */
    public RowCard tint(int argb) {
        this.tint = argb;
        return this;
    }

    /** The title in {@code argb}, shifted in lightness where needed to stay readable on the card; 0 for the theme's ink. */
    public RowCard titleColour(int argb) {
        this.titleColour = argb;
        return this;
    }

    /** An icon before the title (an item or a sprite); null for none. */
    public RowCard icon(IconArt icon) {
        this.icon = icon;
        this.kitIcon = null;
        return this;
    }

    /** A built-in icon before the title, in the theme's art (a smooth family's rounded strokes); null for none. */
    public RowCard icon(Icon icon) {
        this.kitIcon = icon;
        this.icon = null;
        return this;
    }

    /** A ring in {@code argb} around the first head, the leader's (gold for the one in front). */
    public RowCard leaderRing(int argb) {
        this.leaderRing = argb;
        this.ringed = true;
        return this;
    }

    /** The row shown but unusable: its text goes faint, no hover or selection wash, and a veil dims the heads and badges. */
    public RowCard muted(boolean muted) {
        this.muted = muted;
        return this;
    }

    /** Player skins drawn as an overlapping stack before the badges; past four, a "+n" follows. */
    public RowCard heads(List<AsyncImage> skins) {
        this.heads = skins == null ? List.of() : skins;
        return this;
    }

    /** A badge after the heads, in the order added; null or empty adds nothing. */
    public RowCard badge(String text) {
        if (text != null && !text.isEmpty()) {
            this.badges.add(text);
        }
        return this;
    }

    /** Pixels kept free at the right for a widget the list places on the row. */
    public RowCard trailing(int width) {
        this.trailing = Math.max(0, width);
        return this;
    }

    /** A list row renderer drawing each item's card; rows of 26 or more fit a second line. */
    public static <T> ListComponent.RowRenderer<T> renderer(Function<T, RowCard> card) {
        return (d, theme, item, row, hovered, selected) -> card.apply(item).draw(d, theme, row, hovered, selected);
    }

    void draw(Draw d, Theme theme, Box row, boolean hovered, boolean selected) {
        Palette p = theme.palette();
        FrameStyle f = theme.frame();
        int x = row.x();
        int y = row.y();
        int w = row.w();
        int h = row.h() - 2;
        boolean live = !this.muted;
        int face = RowLook.face(p, true, true, false, hovered && live, 1F);
        int tone = this.tint != 0 ? this.tint : this.accent ? p.markInk() : 0;
        f.plate(d, p, x, y, w, h, face, selected && live ? PressStyle.selectedEdge(p) : FrameTint.edge(p, tone));
        int ink = selected && live ? p.primaryText() : RowLook.ink(p, face, false, live);
        int titleInk = selected && live || this.titleColour == 0 ? ink : Shapes.readable(this.titleColour, face);
        int right = x + w - PAD - this.trailing - (this.trailing > 0 ? GAP : 0);
        right = drawBadges(d, theme, right, y + (h - BadgeComponent.HEIGHT) / 2, selected && live);
        right = drawHeads(d, p, right, y, h, ink);
        int left = x + PAD;
        IconArt lead = this.kitIcon != null ? theme.icon(this.kitIcon) : this.icon;
        if (lead != null) {
            lead.draw(d, left, y + (h - lead.height()) / 2, ink, 1F);
            left += lead.width() + GAP;
        }
        int room = right - GAP - left;
        if (room <= 0) {
            veil(d, p, x, y, w, h);
            return;
        }
        boolean two = !this.subtitle.isEmpty() && h >= 24;
        if (two) {
            int top = y + (h - 19) / 2;
            d.textFit(this.title, left, top, room, titleInk);
            d.textFit(this.subtitle, left, top + 11, room, p.textSoft());
        } else {
            d.textFit(this.title, left, RowLook.textY(y, h), room, titleInk);
        }
        veil(d, p, x, y, w, h);
    }

    private void veil(Draw d, Palette p, int x, int y, int w, int h) {
        if (this.muted) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, Shapes.alpha(p.well(), MUTE_ALPHA));
        }
    }

    private int drawBadges(Draw d, Theme theme, int right, int top, boolean selected) {
        Palette p = theme.palette();
        for (int i = this.badges.size() - 1; i >= 0; i--) {
            String text = this.badges.get(i);
            int bw = TextMeasure.width(text) + 3;
            right -= bw;
            theme.frame().plate(d, p, right, top, bw, BadgeComponent.HEIGHT, selected ? 0 : p.section(),
                    selected ? Shapes.alpha(p.primaryText(), 0x80) : p.surfaceEdge());
            d.text(text, right + 2, top + 2, selected ? p.primaryText() : p.textSoft());
            right -= GAP;
        }
        return right;
    }

    private int drawHeads(Draw d, Palette p, int right, int y, int h, int ink) {
        if (this.heads.isEmpty()) {
            return right;
        }
        int size = Math.min(12, h - 6);
        if (size < 6) {
            return right;
        }
        int shown = Math.min(MAX_HEADS, this.heads.size());
        int extra = this.heads.size() - shown;
        if (extra > 0) {
            String more = "+" + extra;
            right -= TextMeasure.width(more);
            d.text(more, right, RowLook.textY(y, h), ink);
            right -= 2;
        }
        int step = size - HEAD_STEP;
        int left = right - size - step * (shown - 1);
        int top = y + (h - size) / 2;
        for (int i = 0; i < shown; i++) {
            PlayerHeadComponent.draw(d, p, this.heads.get(i), left + i * step, top, size);
        }
        if (this.ringed) {
            Shapes.ring(d, left - 1, top - 1, size + 2, size + 2, 1, this.leaderRing);
        }
        return left - GAP;
    }
}
