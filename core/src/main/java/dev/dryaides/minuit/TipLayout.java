package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Redraw;
import dev.dryaides.minuit.internal.ThemeGeneration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A {@link Tip} measured once and laid out as flat drawing steps, for renderers that draw minuit's tips themselves.
 * Card metrics follow idle-mc's shop card: a 16 px header icon and 4 px gap, a bold accent title, a badge pill on
 * the right, 10 px line pitch, half-size line icons on a 10 px advance, a 1 px rule.
 */
@Internal
public final class TipLayout {

    static final int PITCH = 10;
    /** How far a card's decor, mark and shine sit inside its frame when the padding allows: as at padding 5. */
    private static final int DECOR_INSET = 1;
    static final int ICON_ADVANCE = 20;
    static final int HALF_ADVANCE = 10;
    static final int HEAD_WITH_ICON = 18;
    static final int HEAD_TEXT = 9;
    /** A header whose picture sits in a framed square: the square's side and the head's least height. */
    static final int HEAD_FRAMED = 22;
    /** The picture's inset in its framed square: 16 px art in the middle of 22. */
    static final int FRAMED_INSET = 3;
    static final int ROW_GAP = 6;
    static final int BADGE_PAD = 3;
    static final int INLINE_ICON = 8;
    static final int CHIP_PAD = 2;
    static final int HINT_PITCH = KbdComponent.HEIGHT + 1;

    static final int TEXT = 0;
    static final int ICON = 1;
    static final int HALF_ICON = 2;
    static final int FILL = 3;
    static final int PART = 4;
    static final int HINT = 5;
    static final int RULE = 6;
    static final int ICON_FRAME = 7;
    /** A fading rule's ends reach full ink over this many pixels. */
    private static final int FADE = 20;
    private static final float DIM_ALPHA = 0.55F;
    /** A fill's right end at the content's right edge. */
    private static final int FULL = Integer.MIN_VALUE;

    private final Tip tip;
    private final Theme theme;
    private final int generation;
    private final int scale;
    private final ItemTipLook look;
    /** Where the header band ends below the content's top; 0 without one. */
    private final int band;
    /** When the shine started, on the clock; {@link #UNSHOWN} before the first draw. */
    private long shineFrom = UNSHOWN;
    private static final long UNSHOWN = Long.MIN_VALUE;
    /** Longer than this between two draws in the game's box, the tooltip was gone: its shine plays again. */
    private static final long SHOWN_GAP = 250L;
    /** When {@link #drawInGameBox} last drew in the game's box, on the clock. */
    private long boxDrawn;
    /** The size inside the frame's padding. */
    final int w;
    final int h;

    final int[] kind;
    final int[] xs;
    final int[] ys;
    final int[] as;
    final int[] bs;
    final int[] colors;
    final Object[] objs;

    private TipLayout(Tip tip, Theme theme, int scale, ItemTipLook look, int w, int h, int band, Ops ops) {
        this.tip = tip;
        this.band = band;
        this.theme = theme;
        this.generation = ThemeGeneration.get();
        this.scale = scale;
        this.look = look;
        this.w = w;
        this.h = h;
        int n = ops.kind.size();
        this.kind = new int[n];
        this.xs = new int[n];
        this.ys = new int[n];
        this.as = new int[n];
        this.bs = new int[n];
        this.colors = new int[n];
        this.objs = ops.objs.toArray();
        for (int i = 0; i < n; i++) {
            this.kind[i] = ops.kind.get(i);
            boolean right = ops.right.get(i);
            this.xs[i] = right ? w - ops.xs.get(i) : ops.xs.get(i);
            this.ys[i] = ops.ys.get(i);
            int a = ops.as.get(i);
            this.as[i] = this.kind[i] != FILL && this.kind[i] != RULE ? a : a == FULL ? w : right ? w - a : a;
            this.bs[i] = ops.bs.get(i);
            this.colors[i] = ops.colors.get(i);
        }
    }

    boolean matches(Tip tip, Theme theme, int scale) {
        return this.theme == theme && this.scale == scale && this.generation == ThemeGeneration.get()
                && this.tip.equals(tip);
    }

    /** As {@link #matches(Tip, Theme, int)} for {@code tip}'s long form when {@code held}. */
    boolean matches(Tip tip, Theme theme, int scale, boolean held) {
        return matches(tip.form(held), theme, scale);
    }

    boolean isEmpty() {
        return this.kind.length == 0;
    }

    /** Width of the parts alone, without frame or padding: what the game asks of a tooltip part. */
    @Internal
    public int partsWidth() {
        return this.w;
    }

    /** Height of the parts alone, without frame or padding. */
    @Internal
    public int partsHeight() {
        return this.h;
    }

    /** Frame and contents with the frame's outer corner at ({@code x}, {@code y}). */
    void draw(Draw d, int x, int y) {
        draw(d, x, y, 0);
    }

    /** As {@link #draw(Draw, int, int)} with the frame {@code extra} px further from the parts on every side. */
    void draw(Draw d, int x, int y, int extra) {
        int pad = ItemTipLook.PAD;
        int in = Math.min(extra, DECOR_INSET);
        int out = extra - in;
        int dx = x + in;
        int dy = y + in;
        int fw = this.w + 2 * out;
        int fh = this.h + 2 * out;
        d.nextLayer();
        this.look.frame(d, x + pad, y + pad, this.w + 2 * extra, this.h + 2 * extra);
        this.look.decor(d, this.tip, dx + pad, dy + pad, fw, fh, this.band > 0 ? this.band + out : 0);
        if (this.tip.shine() && TipShine.allowed()) {
            long now = Redraw.quietClock();
            if (this.shineFrom == UNSHOWN) {
                this.shineFrom = now;
            }
            Theme t = this.look.theme();
            int inset = t == null ? 1 : Math.max(1, t.frame().corner());
            TipShine.draw(d, dx, dy, fw + 2 * pad, fh + 2 * pad, inset, now - this.shineFrom);
        }
        drawParts(d, x + pad + extra, y + pad + extra, false);
        this.look.cornerMark(d, this.tip, dx + pad, dy + pad, fw, fh);
    }

    /**
     * The parts at ({@code ox}, {@code oy}) inside one of the game's tooltip boxes, as {@link #drawParts(Draw, int,
     * int)}, with {@code dress}'s frame dressing round the box {@link ItemTipLook#box} recorded: decor, shine and
     * corner mark as {@link #draw} puts them round a minuit card. The header band and bar reach from the box's top
     * when these parts open the box, else from just above them. Null {@code dress}, or no box round the parts: the
     * parts alone.
     */
    @Internal
    public void drawInGameBox(Draw d, Tip dress, int ox, int oy) {
        int[] box = dress == null ? null : ItemTipLook.boxAround(ox, oy);
        if (box == null) {
            drawParts(d, ox, oy);
            return;
        }
        int bx = box[0];
        int by = box[1];
        int bw = box[2];
        int bh = box[3];
        int top = oy - by;
        int bandTop = top <= 0 ? 2 - ItemTipLook.PAD : top - 1;
        this.look.decor(d, dress, bx, by, bw, bh, bandTop, this.band > 0 ? top + this.band : 0);
        if (dress.shine() && TipShine.allowed()) {
            long now = Redraw.quietClock();
            // the game's box has no show event: a gap in the draws means the tooltip shows anew
            if (this.shineFrom == UNSHOWN || now - this.boxDrawn > SHOWN_GAP) {
                this.shineFrom = now;
            }
            this.boxDrawn = now;
            Theme t = this.look.theme();
            int inset = t == null ? 1 : Math.max(1, t.frame().corner());
            int pad = ItemTipLook.PAD;
            TipShine.draw(d, bx - pad, by - pad, bw + 2 * pad, bh + 2 * pad, inset, now - this.shineFrom);
        }
        drawParts(d, ox, oy);
        this.look.cornerMark(d, dress, bx, by, bw, bh);
    }

    /** True when {@code tip} dresses its frame: decor, shine or a corner mark. */
    @Internal
    public static boolean dresses(Tip tip) {
        return tip != null && (!tip.decor().isEmpty() || tip.shine() || tip.cornerLetter() != null
                || tip.cornerIcon() != null);
    }

    /** How far the corner mark reaches past the frame's right and bottom outer edges; 0 without one. */
    int markReach() {
        return this.look.markReach(this.tip);
    }

    /**
     * Carries the shine's start over from {@code old}, a layout of the caller's same tip rebuilt for another form
     * (Shift), theme or item lines; a caller whose tip changed calls {@link #replayShine} on {@code old} first.
     */
    void keepShine(TipLayout old) {
        if (old != null && old != this) {
            this.shineFrom = old.shineFrom;
        }
    }

    /** The shine plays again from the next draw: the tip has just shown again. */
    void replayShine() {
        this.shineFrom = UNSHOWN;
    }

    /**
     * The parts alone, top left at ({@code ox}, {@code oy}), in the inks of this layout's theme; no frame. This is
     * what the game's tooltip pipeline draws: in the game's own box (no theme) the text takes the game's drop shadow,
     * as the game's lines around it do.
     */
    @Internal
    public void drawParts(Draw d, int ox, int oy) {
        drawParts(d, ox, oy, this.theme == null);
    }

    private void drawParts(Draw d, int ox, int oy, boolean shadow) {
        for (int i = 0; i < this.kind.length; i++) {
            int px = ox + this.xs[i];
            int py = oy + this.ys[i];
            switch (this.kind[i]) {
                case TEXT -> {
                    if (shadow) {
                        d.styled((String) this.objs[i], px + 1, py + 1, shadowOf(this.colors[i]), this.bs[i]);
                    }
                    d.styled((String) this.objs[i], px, py, this.colors[i], this.bs[i]);
                }
                case ICON -> d.icon((IconArt) this.objs[i], px, py, this.colors[i]);
                case HALF_ICON -> {
                    if (this.objs[i] instanceof PlacedIcon placed) {
                        placed.draw(d, px, py, this.colors[i], this.bs[i] == 1 ? DIM_ALPHA : 1F);
                        continue;
                    }
                    d.push(px, py, 0.5F);
                    ((IconArt) this.objs[i]).draw(d, 0, 0, this.colors[i], this.bs[i] == 1 ? DIM_ALPHA : 1F);
                    d.pop();
                }
                case HINT -> ((InputLine) this.objs[i]).draw(d, this.look.keyPalette(), this.look.keyFrame(), px, py,
                        this.colors[i]);
                case FILL -> d.fill(px, py, ox + this.as[i], oy + this.bs[i], this.colors[i]);
                case RULE -> rule(d, px, py, ox + this.as[i], this.bs[i], this.colors[i], (Integer) this.objs[i]);
                case ICON_FRAME -> this.look.iconFrame(d, px, py, this.as[i], this.colors[i]);
                default -> ((TipPart) this.objs[i]).draw(d, px, py, this.w, this.look);
            }
        }
    }

    /** The game's text shadow under {@code color}: the ink at a quarter brightness, as {@link Draw#shadowText}. */
    private static int shadowOf(int color) {
        int ink = (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
        return (ink & 0xFF000000) | (ink & 0xFCFCFC) >> 2;
    }

    /**
     * Lays out {@code tip}'s long form when {@code held}, else its short form, in {@code theme}'s inks or the game
     * box's for null.
     */
    @Internal
    public static TipLayout of(Draw d, Tip tip, Theme theme, boolean held) {
        return of(d, tip.form(held), theme);
    }

    /** Lays out {@code tip} in {@code theme}'s inks, or the game box's for null. */
    @Internal
    public static TipLayout of(Draw d, Tip tip, Theme theme) {
        ItemTipLook look = ItemTipLook.of(theme);
        Ops o = new Ops();
        int max = tip.width();
        int cw = 0;
        int y = 0;
        int bottom = 0;
        boolean header = tip.icon() != null || tip.title() != null || tip.badge() != null || tip.subtitle() != null;
        boolean framed = tip.iconFramed() && tip.icon() != null;
        boolean bar = header && tip.decor().contains(Tip.Decor.BAR);
        int headH = 0;
        int tx = 0;
        int titleW = 0;
        int badgeW = 0;
        int headNatural = 0;
        List<String> titleRows = List.of();
        int titleY = 0;
        String subtitle = null;
        int subY = 0;
        Atom titleChip = null;
        int chipW = 0;
        if (header) {
            if (tip.titleChip() != null && tip.title() != null) {
                titleChip = chip(d, look, tip.titleChip());
                chipW = titleChip.w() + 4;
            }
            headH = framed ? HEAD_FRAMED : tip.icon() != null || tip.subtitle() != null ? HEAD_WITH_ICON : HEAD_TEXT;
            if (tip.icon() != null) {
                tx = framed ? HEAD_FRAMED + 4 : ICON_ADVANCE;
            }
            titleW = tip.title() == null ? 0 : d.styledWidth(tip.title(), RichText.BOLD);
            badgeW = tip.badge() == null ? 0 : d.width(tip.badge()) + 2 * BADGE_PAD;
            int subW = 0;
            if (tip.subtitle() != null) {
                subtitle = d.ellipsize(tip.subtitle(), Math.max(1, max - tx));
                subW = d.width(subtitle);
            }
            headNatural = tx + Math.max(chipW + titleW + (badgeW > 0 ? badgeW + ROW_GAP : 0), subW);
            if (tip.title() != null) {
                int room = max - tx - chipW - (badgeW > 0 ? badgeW + 4 : 0);
                titleRows = titleRows(d, tip.title(), Math.max(1, room), tip.titleLines());
                if (titleRows.size() > 1) {
                    titleW = 0;
                    for (String row : titleRows) {
                        titleW = Math.max(titleW, d.styledWidth(row, RichText.BOLD));
                    }
                    headNatural = tx + Math.max(chipW + titleW + (badgeW > 0 ? badgeW + ROW_GAP : 0), subW);
                    int textH = titleRows.size() * PITCH - 2;
                    headH = Math.max(headH, textH + 2);
                    titleY = (headH - textH) / 2;
                }
            }
            if (subtitle != null) {
                int rows = (tip.title() == null ? 0 : Math.max(1, titleRows.size())) + 1;
                int textH = rows * PITCH - 2;
                headH = Math.max(headH, textH);
                titleY = (headH - textH) / 2;
                subY = titleY + (rows - 1) * PITCH;
            }
            bottom = headH;
            y = headH + 2;
        }
        boolean first = !header;
        int bandEnd = tip.decor().contains(Tip.Decor.BAND) && !tip.parts().isEmpty() && !header ? -1 : 0;
        for (Tip.Part part : tip.parts()) {
            if (part instanceof Tip.Text t) {
                if (t.text().isBlank()) {
                    continue;
                }
                int base = first ? look.get(Palette.Role.TEXT) : look.get(Palette.Role.TEXT_SOFT);
                boolean centred = t.centred() || t.style().align() == TextStyle.Align.CENTER;
                TextStyle style = centred ? t.style().withAlign(TextStyle.Align.LEFT) : t.style();
                TextLayout laid = TextLayout.lay(d, RichText.parse(t.text()), max, PITCH, style);
                if (style.align() != TextStyle.Align.LEFT) {
                    laid = TextLayout.lay(d, RichText.parse(t.text()), laid.widest(), PITCH, style);
                }
                for (TextLayout.Line row : laid.lines()) {
                    int start = o.size();
                    int rw = 0;
                    for (TextLayout.Placed p : row.runs()) {
                        rw = p.x() + o.runs(d, look, RichText.ofRuns(List.of(p.run())), p.x(), y + row.y(), base);
                    }
                    o.centre(centred, start, rw);
                    cw = Math.max(cw, rw);
                    bottom = y + row.y() + 8;
                }
                y += laid.height() + PITCH - 8;
            } else if (part instanceof Tip.Line l) {
                int base = look.get(Palette.Role.TEXT);
                List<Atom> atoms = atoms(d, look, theme, l.spans(), base);
                int indent = indent(atoms, max);
                List<List<Atom>> rows = wrap(d, atoms, max, indent);
                for (int i = 0; i < rows.size(); i++) {
                    int x = i == 0 ? 0 : indent;
                    boolean caps = hasCaps(rows.get(i));
                    y += caps ? CAPS_ABOVE : 0;
                    int start = o.size();
                    int rw = x + o.atoms(rows.get(i), x, y);
                    o.centre(l.centred(), start, rw);
                    cw = Math.max(cw, rw);
                    bottom = y + 8 + (caps ? CAPS_BELOW : 0);
                    y += PITCH + (caps ? CAPS_BELOW : 0);
                }
            } else if (part instanceof Tip.Row r) {
                int base = look.get(Palette.Role.TEXT);
                List<Atom> right = rightAtoms(d, look, theme, r.right(), base, Math.max(16, max - 16 - ROW_GAP));
                int rightW = 0;
                for (Atom a : right) {
                    rightW += a.w();
                }
                int room = Math.max(16, max - (rightW > 0 ? rightW + ROW_GAP : 0));
                List<Atom> left = atoms(d, look, theme, List.of(r.left()), base);
                int indent = indent(left, room);
                List<List<Atom>> rows = wrap(d, left, room, indent);
                for (int i = 0; i < rows.size(); i++) {
                    int x = i == 0 ? 0 : indent;
                    boolean caps = hasCaps(rows.get(i)) || i == 0 && hasCaps(right);
                    y += caps ? CAPS_ABOVE : 0;
                    int lw = x + o.atoms(rows.get(i), x, y);
                    if (i == 0 && rightW > 0) {
                        o.rightAtoms(right, rightW, y);
                        lw += ROW_GAP + rightW;
                    }
                    cw = Math.max(cw, lw);
                    bottom = y + 8 + (caps ? CAPS_BELOW : 0);
                    y += PITCH + (caps ? CAPS_BELOW : 0);
                }
            } else if (part instanceof Tip.Hint h) {
                InputLine line = InputLine.parse(h.template());
                int hw = line.width();
                int start = o.size();
                o.add(HINT, 0, y, 0, 0, look.get(h.ink() != null ? h.ink() : Palette.Role.TEXT_SOFT), line, false);
                o.centre(h.centred(), start, hw);
                cw = Math.max(cw, hw);
                bottom = y + KbdComponent.HEIGHT;
                y += HINT_PITCH;
            } else if (part instanceof Tip.Rule rule) {
                int line = look.fill(Palette.Role.LINE);
                int style = rule.style().ordinal();
                if (!rule.label().isEmpty()) {
                    String shown = d.ellipsize(rule.label(), Math.max(0, max - 2 * DividerComponent.LABEL_GAP - 16));
                    int lw = Math.max(0, d.width(shown) - 1);
                    int start = o.size();
                    o.add(TEXT, 0, y, 0, 0, look.get(Palette.Role.TEXT_SOFT), shown, false);
                    o.centre(true, start, lw);
                    o.add(RULE, 0, y + 4, FULL, style | lw << 2, line, null, false);
                    cw = Math.max(cw, lw + 2 * DividerComponent.LABEL_GAP + 16);
                    bottom = y + 8;
                    y += PITCH + 1;
                } else if (rule.style() == Tip.RuleStyle.ORNAMENT) {
                    o.add(RULE, 0, y + 2, FULL, style, line, look.mark(tip), false);
                    bottom = y + 5;
                    y += 8;
                } else {
                    o.add(RULE, 0, y, FULL, style, line, null, false);
                    bottom = y + 1;
                    y += 4;
                }
            } else if (part instanceof Tip.Gap g) {
                y += g.px();
            } else if (part instanceof Tip.Item it) {
                List<RichText> lines = itemLines(d, look, it.item());
                for (int i = 0; i < lines.size(); i++) {
                    int base = i == 0 ? look.get(Palette.Role.TEXT) : look.get(Palette.Role.TEXT_SOFT);
                    cw = Math.max(cw, o.runs(d, look, lines.get(i), 0, y, base));
                    bottom = y + 8;
                    y += PITCH;
                }
            } else if (part instanceof Tip.Custom c) {
                int ph = c.part().height(d);
                cw = Math.max(cw, c.part().width(d));
                o.add(PART, 0, y, 0, 0, 0, c.part(), false);
                bottom = y + ph;
                y += ph + 2;
            }
            first = false;
            if (bandEnd < 0) {
                bandEnd = bottom + 2;
            }
        }
        if (header) {
            cw = Math.max(cw, Math.min(headNatural, max));
            int ty = subtitle != null ? titleY : (headH - 8) / 2;
            int barFace = bar ? look.decorColor(tip) : 0;
            if (bar && theme == null) {
                // the game's box has no frame hook here: the bar is a fill inside its border, edge to edge
                o.add(FILL, -2, -2, FULL, headH + 1, barFace, null, false);
                o.add(FILL, 0, -2, -2, headH + 1, barFace, null, true);
            }
            if (tip.icon() != null) {
                if (framed) {
                    int sy = (headH - HEAD_FRAMED) / 2;
                    int ring = look.decorColor(tip) != 0 ? look.decorColor(tip) : look.fill(Palette.Role.LINE);
                    o.add(ICON_FRAME, 0, sy, HEAD_FRAMED, 0, ring, null, false);
                    int ix = (HEAD_FRAMED - tip.icon().width()) / 2;
                    int iy = (HEAD_FRAMED - tip.icon().height()) / 2;
                    o.add(ICON, ix, sy + iy, 0, 0, look.get(Palette.Role.TEXT), tip.icon(), false);
                } else {
                    o.add(ICON, 0, 1, 0, 0, look.get(Palette.Role.TEXT), tip.icon(), false);
                }
            }
            int ink = tip.titleInk() != null ? look.get(tip.titleInk())
                : tip.titleRgb() >= 0 ? look.inkOf(tip.titleRgb()) : look.get(Palette.Role.ACCENT);
            if (bar) {
                ink = look.readOn(tip.titleInk() == null && tip.titleRgb() < 0 ? look.chipInk(barFace) : ink, barFace);
            }
            if (titleChip != null) {
                o.atoms(List.of(titleChip), tx, titleRows.size() > 1 ? titleY : ty);
            }
            if (titleRows.size() > 1) {
                for (int i = 0; i < titleRows.size(); i++) {
                    o.add(TEXT, tx + chipW, titleY + i * PITCH, 0, RichText.BOLD, ink, titleRows.get(i), false);
                }
            } else if (tip.title() != null) {
                int room = cw - tx - chipW - (badgeW > 0 ? badgeW + 4 : 0);
                String title = titleW <= room ? tip.title() : fitBold(d, tip.title(), room);
                o.add(TEXT, tx + chipW, ty, 0, RichText.BOLD, ink, title, false);
            }
            if (subtitle != null) {
                int soft = look.get(Palette.Role.TEXT_SOFT);
                o.add(TEXT, tx, subY, 0, 0, bar ? look.readOn(soft, barFace) : soft, subtitle, false);
            }
            if (badgeW > 0) {
                boolean filled = tip.badgeFill() != null || tip.badgeFillRgb() >= 0;
                int pill = tip.badgeFill() != null ? look.chipFill(tip.badgeFill())
                    : tip.badgeFillRgb() >= 0 ? tip.badgeFillRgb() | 0xFF000000 : look.fill(Palette.Role.SECTION);
                o.add(FILL, badgeW, ty - 2, 0, ty + 9, pill, null, true);
                int badgeInk = tip.badgeInk() != null ? look.role(tip.badgeInk(), pill)
                    : filled ? look.chipInk(pill) : look.role(Palette.Role.TEXT_SOFT, pill);
                o.add(TEXT, badgeW - BADGE_PAD, ty, 0, 0, badgeInk, tip.badge(), true);
            }
        }
        o.applyCentring(cw);
        if (header && (tip.decor().contains(Tip.Decor.BAND) || bar)) {
            bandEnd = headH + 2;
        }
        if (bandEnd > 0 && !bar) {
            o.onBand(bandEnd, look, look.bandFace(look.decorColor(tip)));
        }
        // the corner mark straddles the frame's bottom right corner: the last line keeps clear of its inner half
        bottom += look.markRoom(tip);
        return new TipLayout(tip, theme, d.pixelScale(), look, cw, bottom, Math.max(0, bandEnd), o);
    }

    /**
     * A rule from {@code from} to {@code to} on row {@code y}, drawn as {@link DividerComponent} draws its line;
     * {@code packed} holds the style's ordinal and, above two bits, the width of a label left clear in the middle.
     */
    private static void rule(Draw d, int from, int y, int to, int packed, int color, Integer mark) {
        Tip.RuleStyle style = Tip.RuleStyle.values()[packed & 3];
        int label = packed >>> 2;
        boolean dashed = style == Tip.RuleStyle.DASHED;
        if (style == Tip.RuleStyle.ORNAMENT) {
            int mid = from + (to - from) / 2;
            int m = mark == null ? color : mark;
            d.fill(mid, y - 2, mid + 1, y - 1, m);
            d.fill(mid - 1, y - 1, mid + 2, y, m);
            d.fill(mid - 2, y, mid + 3, y + 1, m);
            d.fill(mid - 1, y + 1, mid + 2, y + 2, m);
            d.fill(mid, y + 2, mid + 1, y + 3, m);
            fading(d, from, mid - 4, y, color, true);
            fading(d, mid + 5, to, y, color, false);
        } else if (label > 0) {
            int left = from + (to - from - label) / 2;
            DividerComponent.line(d, from, left - DividerComponent.LABEL_GAP, y, color, dashed);
            DividerComponent.line(d, left + label + DividerComponent.LABEL_GAP, to, y, color, dashed);
        } else {
            DividerComponent.line(d, from, to, y, color, dashed);
        }
    }

    /** A 1 px line whose outer end, the left one when {@code fromLeft}, fades out. */
    private static void fading(Draw d, int from, int to, int y, int color, boolean fromLeft) {
        int len = to - from;
        if (len <= 0) {
            return;
        }
        int fade = Math.min(FADE, len / 2);
        int clear = color & 0x00FFFFFF;
        if (fromLeft) {
            d.gradient(from, y, from + fade, y + 1, clear, color, clear, color);
            d.fill(from + fade, y, to, y + 1, color);
        } else {
            d.fill(from, y, to - fade, y + 1, color);
            d.gradient(to - fade, y, to, y + 1, color, clear, color, clear);
        }
    }

    /**
     * A piece of a line the wrap keeps whole: a word, a run of spaces, an icon or a chip. A chip's {@code obj} is
     * its fill colour, an icon's {@code style} is 1 when it is dimmed.
     */
    private record Atom(int kind, String text, int style, int color, Object obj, int w) {
    }

    private static final int WORD = 0;
    private static final int SPACE = 1;
    private static final int A_ICON = 2;
    private static final int A_CHIP = 3;
    private static final int A_KEYS = 4;
    /** How far key caps in a text row reach above and below its 8 px of text. */
    private static final int CAPS_ABOVE = 3, CAPS_BELOW = 2;

    private static List<Atom> atoms(Draw d, ItemTipLook look, Theme theme, List<Span> spans, int base) {
        List<Atom> out = new ArrayList<>();
        for (Span s : spans) {
            if (s.isIcon()) {
                out.add(icon(s, look, theme, base));
                if (!s.text().isEmpty()) {
                    out.add(new Atom(WORD, s.text(), s.style(), base, null, d.styledWidth(s.text(), s.style())));
                }
            } else if (s.isChip()) {
                out.add(chip(d, look, s));
            } else {
                int color = ink(look, s, base);
                String t = s.text();
                int i = 0;
                while (i < t.length()) {
                    boolean space = t.charAt(i) == ' ';
                    int j = i;
                    while (j < t.length() && (t.charAt(j) == ' ') == space) {
                        j++;
                    }
                    int url = space ? -1 : RichText.urlEnd(t, i);
                    if (url > 0) {
                        String label = RichText.shortLabel(t.substring(i, url));
                        int style = s.style() | RichText.UNDERLINE;
                        out.add(new Atom(WORD, label, style, look.get(Palette.Role.LINK), null, d.styledWidth(label, style)));
                        j = url;
                    } else {
                        String piece = t.substring(i, j);
                        out.add(new Atom(space ? SPACE : WORD, piece, s.style(), color, null, d.styledWidth(piece, s.style())));
                    }
                    i = j;
                }
            }
        }
        return out;
    }

    private static Atom icon(Span s, ItemTipLook look, Theme theme, int base) {
        if (s.icon() instanceof InlineKeys k) {
            return new Atom(A_KEYS, "", 0, base, k.line, k.width() + 1);
        }
        IconArt art = s.icon() instanceof ThemedIcon t ? t.in(theme) : s.icon();
        int ink = s.ownColour() ? look.inkOf(s.rgb()) : s.role() != null && !s.dimmed() ? look.get(s.role()) : base;
        return new Atom(A_ICON, "", s.dimmed() ? 1 : 0, ink, art, INLINE_ICON + 1);
    }

    private static boolean hasCaps(List<Atom> row) {
        for (Atom a : row) {
            if (a.kind() == A_KEYS) {
                return true;
            }
        }
        return false;
    }

    private static Atom chip(Draw d, ItemTipLook look, Span s) {
        int fill = s.ownColour() ? s.rgb() | 0xFF000000 : look.chipFill(s.dimmed() ? null : s.chip());
        int ink = s.dimmed() ? look.role(Palette.Role.TEXT_FAINT, fill) : look.chipInk(fill);
        return new Atom(A_CHIP, s.text(), s.style(), ink, fill, d.styledWidth(s.text(), s.style()) + 2 * CHIP_PAD - 1);
    }

    /** The width of a line's leading icons and chips and the spaces after them: where its wrapped rows start. */
    private static int indent(List<Atom> atoms, int max) {
        int x = 0;
        boolean lead = false;
        for (Atom a : atoms) {
            if (a.kind() == WORD) {
                break;
            }
            lead |= a.kind() != SPACE;
            x += a.w();
        }
        return lead && x <= max / 2 ? x : 0;
    }

    /**
     * Rows of at most {@code max} px, broken at spaces; rows after the first have {@code max - indent} and drop their
     * leading spaces. A word wider than a row is broken where it overflows.
     */
    private static List<List<Atom>> wrap(Draw d, List<Atom> atoms, int max, int indent) {
        List<List<Atom>> rows = new ArrayList<>();
        List<Atom> row = new ArrayList<>();
        int rest = Math.max(16, max - indent);
        int pen = 0;
        int avail = max;
        int i = 0;
        while (i < atoms.size()) {
            int spacesFrom = i;
            int spaceW = 0;
            while (i < atoms.size() && atoms.get(i).kind() == SPACE) {
                spaceW += atoms.get(i).w();
                i++;
            }
            int segFrom = i;
            int segW = 0;
            while (i < atoms.size() && atoms.get(i).kind() != SPACE) {
                segW += atoms.get(i).w();
                i++;
            }
            if (segFrom == i) {
                break;
            }
            if (!row.isEmpty() && pen + spaceW + segW > avail) {
                rows.add(row);
                row = new ArrayList<>();
                pen = 0;
                avail = rest;
            } else if (!row.isEmpty() || rows.isEmpty()) {
                row.addAll(atoms.subList(spacesFrom, segFrom));
                pen += spaceW;
            }
            for (int k = segFrom; k < i; k++) {
                Atom a = atoms.get(k);
                if (pen + a.w() > avail && pen > 0) {
                    rows.add(row);
                    row = new ArrayList<>();
                    pen = 0;
                    avail = rest;
                }
                while (a.kind() == WORD && a.w() > avail - pen && a.text().length() > 1) {
                    int end = 1;
                    while (end < a.text().length() - 1
                            && d.styledWidth(a.text().substring(0, end + 1), a.style()) <= avail - pen) {
                        end++;
                    }
                    String head = a.text().substring(0, end);
                    String tail = a.text().substring(end);
                    row.add(new Atom(WORD, head, a.style(), a.color(), null, d.styledWidth(head, a.style())));
                    rows.add(row);
                    row = new ArrayList<>();
                    pen = 0;
                    avail = rest;
                    a = new Atom(WORD, tail, a.style(), a.color(), null, d.styledWidth(tail, a.style()));
                }
                row.add(a);
                pen += a.w();
            }
        }
        if (!row.isEmpty() || rows.isEmpty()) {
            rows.add(row);
        }
        return rows;
    }

    /** A row's right side, one piece per span; text cut with dots so the whole fits {@code budget}. */
    private static List<Atom> rightAtoms(Draw d, ItemTipLook look, Theme theme, List<Span> spans, int base, int budget) {
        List<Atom> out = new ArrayList<>(spans.size());
        int used = 0;
        for (Span s : spans) {
            Atom a;
            if (s.isIcon()) {
                a = icon(s, look, theme, base);
                if (!s.text().isEmpty()) {
                    out.add(a);
                    used += a.w();
                    a = new Atom(WORD, s.text(), s.style(), base, null, d.styledWidth(s.text(), s.style()));
                }
            } else if (s.isChip()) {
                a = chip(d, look, s);
            } else {
                String t = d.ellipsize(s.text(), Math.max(0, budget - used));
                a = new Atom(WORD, t, s.style(), ink(look, s, base), null, d.styledWidth(t, s.style()));
            }
            out.add(a);
            used += a.w();
        }
        return out;
    }

    private static int ink(ItemTipLook look, Span span, int fallback) {
        if (span.role() != null) {
            return look.get(span.role());
        }
        return look.inkOf(span.rgb());
    }

    private static RichText spans(ItemTipLook look, List<Span> spans, int fallback) {
        List<RichText.Run> runs = new ArrayList<>(spans.size());
        for (Span s : spans) {
            runs.add(new RichText.Run(s.text(), ink(look, s, fallback), s.style(), null));
        }
        return RichText.ofRuns(runs);
    }

    /** The game's lines for the item: as runs from the renderer, else as coded strings, else its name. */
    private static List<RichText> itemLines(Draw d, ItemTipLook look, ItemView item) {
        List<RichText> out = new ArrayList<>();
        List<List<Span>> lines = d.itemTip(item);
        if (lines != null) {
            for (int i = 0; i < lines.size(); i++) {
                int base = i == 0 ? look.get(Palette.Role.TEXT) : look.get(Palette.Role.TEXT_SOFT);
                out.add(spans(look, lines.get(i), base));
            }
            return out;
        }
        List<String> coded = d.itemTooltipLines(item);
        if (coded != null) {
            for (String line : coded) {
                out.add(RichText.parse(line));
            }
            return out;
        }
        String name = ItemArt.name(item);
        if (!name.isEmpty()) {
            out.add(RichText.parse(name));
        }
        return out;
    }

    /**
     * A bold title broken at spaces into at most {@code lines} rows of {@code room} px; a word wider than a row,
     * or what the last row cannot hold, ends in "...".
     */
    static List<String> titleRows(Draw d, String text, int room, int lines) {
        if (d.styledWidth(text, RichText.BOLD) <= room || lines <= 1) {
            return List.of(text);
        }
        List<String> rows = new ArrayList<>();
        String[] words = text.trim().split(" +");
        int i = 0;
        while (i < words.length) {
            if (rows.size() == lines - 1) {
                rows.add(fitWord(d, String.join(" ", Arrays.copyOfRange(words, i, words.length)), room));
                break;
            }
            StringBuilder row = new StringBuilder(words[i++]);
            while (i < words.length && d.styledWidth(row + " " + words[i], RichText.BOLD) <= room) {
                row.append(' ').append(words[i++]);
            }
            rows.add(fitWord(d, row.toString(), room));
        }
        return rows;
    }

    private static String fitWord(Draw d, String text, int room) {
        return d.styledWidth(text, RichText.BOLD) <= room ? text : fitBold(d, text, room);
    }

    private static String fitBold(Draw d, String text, int room) {
        String dots = "...";
        int end = text.length();
        while (end > 0 && d.styledWidth(text.substring(0, end) + dots, RichText.BOLD) > room) {
            end--;
        }
        return end == 0 ? "" : text.substring(0, end) + dots;
    }

    /** Drawing steps while measuring; right-aligned x are distances from the content's right edge. */
    private static final class Ops {
        final List<Integer> kind = new ArrayList<>();
        final List<Integer> xs = new ArrayList<>();
        final List<Integer> ys = new ArrayList<>();
        final List<Integer> as = new ArrayList<>();
        final List<Integer> bs = new ArrayList<>();
        final List<Integer> colors = new ArrayList<>();
        final List<Object> objs = new ArrayList<>();
        final List<Boolean> right = new ArrayList<>();
        /** Centred rows: first op, end op (exclusive), row width. */
        final List<int[]> centred = new ArrayList<>();

        int size() {
            return this.kind.size();
        }

        void centre(boolean on, int from, int width) {
            if (on && from < size()) {
                this.centred.add(new int[] {from, size(), width});
            }
        }

        /** Re-inks the words above {@code end} that sit on the header band so they read 4.5:1 on {@code band}. */
        void onBand(int end, ItemTipLook look, int band) {
            for (int i = 0; i < size(); i++) {
                int k = this.kind.get(i);
                boolean onPill = i > 0 && this.kind.get(i - 1) == FILL;
                if ((k == TEXT || k == HINT) && !onPill && this.ys.get(i) < end) {
                    this.colors.set(i, look.readOn(this.colors.get(i), band));
                }
            }
        }

        /** Moves each centred row's left-aligned steps to the middle of the final width {@code w}. */
        void applyCentring(int w) {
            for (int[] row : this.centred) {
                int dx = Math.max(0, (w - row[2]) / 2);
                for (int i = row[0]; i < row[1]; i++) {
                    if (this.right.get(i)) {
                        continue;
                    }
                    this.xs.set(i, this.xs.get(i) + dx);
                    if (this.kind.get(i) == FILL && this.as.get(i) != FULL) {
                        this.as.set(i, this.as.get(i) + dx);
                    }
                }
            }
        }

        /** One wrapped row of a line from {@code x}; returns its width. */
        int atoms(List<Atom> row, int x, int y) {
            int pen = x;
            for (Atom a : row) {
                place(a, pen, y, false);
                pen += a.w();
            }
            return pen - x;
        }

        /** A row's right side, its left end {@code width} from the content's right edge. */
        void rightAtoms(List<Atom> right, int width, int y) {
            int from = width;
            for (Atom a : right) {
                place(a, from, y, true);
                from -= a.w();
            }
        }

        /** {@code x} is a distance from the right edge when {@code fromRight}. */
        private void place(Atom a, int x, int y, boolean fromRight) {
            int dir = fromRight ? -1 : 1;
            switch (a.kind()) {
                case A_ICON -> add(HALF_ICON, x, Draw.iconTop(y, INLINE_ICON), 0, a.style(), a.color(), a.obj(), fromRight);
                case A_KEYS -> add(HINT, x, y - CAPS_ABOVE, 0, 0, a.color(), a.obj(), fromRight);
                case A_CHIP -> {
                    add(FILL, x, y - 1, x + dir * a.w(), y + 9, (Integer) a.obj(), null, fromRight);
                    add(TEXT, x + dir * CHIP_PAD, y, 0, a.style(), a.color(), a.text(), fromRight);
                }
                default -> add(TEXT, x, y, 0, a.style(), a.color(), a.text(), fromRight);
            }
        }

        void add(int k, int x, int y, int a, int b, int color, Object obj, boolean fromRight) {
            this.kind.add(k);
            this.xs.add(x);
            this.ys.add(y);
            this.as.add(a);
            this.bs.add(b);
            this.colors.add(color);
            this.objs.add(obj);
            this.right.add(fromRight);
        }

        /**
         * One wrapped row from {@code x}: a run in colour 0 takes {@code base}, a code colour that does not read on
         * the box falls back to it. Returns the row's width.
         */
        int runs(Draw d, ItemTipLook look, RichText row, int x, int y, int base) {
            int pen = x;
            for (RichText.Run run : row.runs()) {
                int c = run.color();
                int color = c == 0 ? base : look.inkOf(c);
                add(TEXT, pen, y, 0, run.style(), color, run.text(), false);
                pen += d.styledWidth(run.text(), run.style());
            }
            return pen - x;
        }
    }
}
