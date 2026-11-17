package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * What one card row of a list shows, for {@link #renderer}: a title and a soft second line, an accent edge on the
 * left for the player's own entry, a stack of player heads, badges, and room kept on the right for a trailing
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
    private static final int EDGE = 2;
    private static final int PAD = 5;
    private static final int GAP = 4;
    private static final int MAX_HEADS = 4;
    private static final int HEAD_STEP = 3;
    private static final int MUTE_ALPHA = 0x70;

    private final String title;
    private String subtitle = "";
    private boolean accent;
    private int edge;
    private boolean edged;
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

    /** The accent edge on the left, marking the player's own entry. */
    public RowCard accent(boolean accent) {
        this.accent = accent;
        return this;
    }

    /** The left strip in {@code argb} (a phase colour), in the place of the accent edge and over it; it shows on its own. */
    public RowCard edge(int argb) {
        this.edge = argb;
        this.edged = true;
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
        f.plate(d, p, x, y, w, h, face, selected && live ? PressStyle.selectedEdge(p) : p.surfaceEdge());
        boolean strip = this.accent || this.edged;
        if (strip) {
            d.fill(x + 1, y + 1, x + 1 + EDGE, y + h - 1, this.edged ? this.edge : p.markInk());
        }
        int ink = RowLook.ink(p, face, false, live);
        int right = x + w - PAD - this.trailing - (this.trailing > 0 ? GAP : 0);
        right = drawBadges(d, theme, right, y + (h - BadgeComponent.HEIGHT) / 2);
        right = drawHeads(d, p, right, y, h, ink);
        int left = x + PAD + (strip ? EDGE : 0);
        int room = right - GAP - left;
        if (room <= 0) {
            veil(d, p, x, y, w, h);
            return;
        }
        boolean two = !this.subtitle.isEmpty() && h >= 24;
        if (two) {
            int top = y + (h - 19) / 2;
            d.textFit(this.title, left, top, room, ink);
            d.textFit(this.subtitle, left, top + 11, room, p.textSoft());
        } else {
            d.textFit(this.title, left, RowLook.textY(y, h), room, ink);
        }
        veil(d, p, x, y, w, h);
    }

    private void veil(Draw d, Palette p, int x, int y, int w, int h) {
        if (this.muted) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, Shapes.alpha(p.well(), MUTE_ALPHA));
        }
    }

    private int drawBadges(Draw d, Theme theme, int right, int top) {
        Palette p = theme.palette();
        for (int i = this.badges.size() - 1; i >= 0; i--) {
            String text = this.badges.get(i);
            int bw = TextMeasure.width(text) + 3;
            right -= bw;
            theme.frame().plate(d, p, right, top, bw, BadgeComponent.HEIGHT, p.section(), p.surfaceEdge());
            d.text(text, right + 2, top + 2, p.textSoft());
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
