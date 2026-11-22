package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Maths;
import dev.dryaides.minuit.internal.ToastLeave;
import java.util.List;

/**
 * The look of a toast, after the game's advancement toast, shared by the game, the bench and the site:
 * a 160 by 32 card, the icon at (8, 8), the title in the accent over the body. A body too long for one
 * line shows the title alone for {@link #TITLE_MS}, then fades into the body, three lines at most, unless
 * {@link ToastSpec#stacked()} asks for the three rows at once. A {@link ToastSpec#count()} writes a number counting
 * up under the title.
 * A {@link ToastSpec#keyHint} adds a row of key caps under the text and the card grows to hold it
 * ({@link ToastSpec#cardHeight()}).
 */
public final class ToastArt {

    public static final int W = 160;
    public static final int H = 32;
    /** The narrowest card {@link ToastSpec#width(int)} gives. Incubating. */
    public static final int MIN_W = 96;
    public static final int TITLE_MS = 1500;
    public static final int FADE_MS = 300;
    /** Room above the first text row and below the last block of a card taller than {@link #H}. Incubating. */
    public static final int PAD = 3;
    /** One text row: 8 px of glyphs and 1 px of leading. Incubating. */
    public static final int LINE = 9;
    /** Between the text rows and the key hint row. Incubating. */
    public static final int GAP = 3;
    /** The most body lines a toast shows; the last one ends in an ellipsis when more follow. Incubating. */
    public static final int MAX_BODY_LINES = 3;

    private ToastArt() {
    }

    /** @param shownMs time since the toast came in */
    public static void draw(Draw d, Theme theme, ToastSpec toast, int x, int y, long shownMs) {
        draw(d, theme, toast, x, y, shownMs, false);
    }

    /**
     * As {@link #draw(Draw, Theme, ToastSpec, int, int, long)}; {@code highlight} adds the accent stripe of a rare
     * toast (a challenge advancement) when the spec has no variant. A null {@code theme} draws no card and uses the
     * game's toast colours (yellow title, pink when highlighted, white text): the caller has drawn the game's card.
     */
    @Internal
    public static void draw(Draw d, Theme theme, ToastSpec toast, int x, int y, long shownMs, boolean highlight) {
        int w = toast.cardWidth();
        InputLine hint = theme != null ? toast.keyHint() : null;
        int h = height(d, toast, hint != null);
        AlertComponent.Variant variant = toast.variant();
        int accent;
        int title;
        int text;
        int soft;
        int onAccent;
        if (theme != null) {
            Palette p = theme.palette();
            theme.frame().toast(d, p, x, y, w, h);
            accent = variant == null ? p.accent() : AlertComponent.colorOf(p, variant) | 0xFF000000;
            title = Ink.readable(p, accent, Ink.seen(p, p.surface()), Ink.TEXT);
            text = p.text();
            soft = p.textSoft();
            onAccent = Ink.on(p, accent);
        } else {
            accent = variant != null ? gameInk(variant) : highlight ? GAME_CHALLENGE : GAME_TITLE;
            title = accent;
            text = 0xFFFFFFFF;
            soft = 0xFFAAAAAA;
            onAccent = Shapes.contrast(0xFFFFFFFF, accent) >= Shapes.contrast(0xFF101010, accent) ? 0xFFFFFFFF : 0xFF101010;
        }
        int tx = x + (toast.icon() != null ? 30 : 10);
        if (variant != null || highlight && theme != null) {
            d.fill(x + 4, y + 5, x + 6, y + h - 5, accent);
        }
        if (toast.icon() != null) {
            toast.icon().draw(d, x + 8, y + 8, text, 1F);
        } else if (variant != null) {
            AlertComponent.drawArt(d, AlertComponent.art(variant), x + 10, y + (H - 9) / 2, accent, onAccent);
            tx = x + 24;
        }
        int room = x + w - 5 - tx;
        if (hint != null) {
            List<String> lines = rows(d, toast, room);
            int top = y + (h - (lines.size() * LINE - 1 + GAP + KbdComponent.HEIGHT)) / 2;
            if (toast.count() != null) {
                // As the count without a hint: the title in the text ink, the number in the title's, the body after it.
                String number = toast.count().textAt(shownMs);
                d.text(lines.get(0), tx, top, text);
                d.text(number, tx, top + LINE, title);
                int nw = d.width(number);
                if (!toast.body().isEmpty() && nw + 4 < room) {
                    d.text(d.ellipsize(toast.body(), room - nw - 4), tx + nw + 4, top + LINE, soft);
                }
            } else {
                d.text(lines.get(0), tx, top, title);
                for (int i = 1; i < lines.size(); i++) {
                    d.text(lines.get(i), tx, top + i * LINE, soft);
                }
            }
            int hy = top + lines.size() * LINE - 1 + GAP;
            d.scissor(tx, hy, tx + room, hy + KbdComponent.HEIGHT);
            hint.draw(d, theme, tx, hy, text);
            d.endScissor();
            return;
        }
        List<String> body = toast.body().isEmpty() ? List.of() : d.wrap(toast.body(), room);
        if (toast.count() != null) {
            // Title, then the number in the title's ink; the body, if any, rides after the number.
            String number = toast.count().textAt(shownMs);
            d.textFit(toast.title(), tx, y + 7, room, text);
            int nw = d.width(number);
            d.text(number, tx, y + 18, title);
            if (!toast.body().isEmpty() && nw + 4 < room) {
                d.text(d.ellipsize(toast.body(), room - nw - 4), tx + nw + 4, y + 18, soft);
            }
            return;
        }
        if (body.isEmpty()) {
            d.textFit(toast.title(), tx, y + 12, room, title);
            return;
        }
        if (body.size() == 1) {
            d.textFit(toast.title(), tx, y + 7, room, title);
            d.text(body.get(0), tx, y + 18, text);
            return;
        }
        if (toast.stacked()) {
            // 32 px holds three 9 px rows: title, two body lines, the second cut when more follow.
            d.textFit(toast.title(), tx, y + 3, room, title);
            d.text(body.get(0), tx, y + 13, text);
            String second = body.size() > 2 ? d.ellipsize(body.get(1) + " " + body.get(2), room) : body.get(1);
            d.text(second, tx, y + 22, text);
            return;
        }
        // The title fades out over the first half, the body in over the second: never both at once.
        float fade = Maths.clamp((shownMs - TITLE_MS) / (float) FADE_MS, 0F, 1F);
        float out = Maths.clamp(1F - 2F * fade, 0F, 1F);
        float in = Maths.clamp(2F * fade - 1F, 0F, 1F);
        if (out > 0F) {
            d.textFit(toast.title(), tx, y + 11, room, Shapes.alpha(title, Math.round(255 * out)));
        }
        if (in > 0F) {
            int color = Shapes.alpha(text, Math.round(255 * in));
            if (body.size() == 2) {
                int top = y + (H - 2 * 9) / 2 + 1;
                d.text(body.get(0), tx, top, color);
                d.text(body.get(1), tx, top + 9, color);
                return;
            }
            // Three lines fill the 32 px card from y 3, as the game's advancement toast; more are cut on the third.
            d.text(body.get(0), tx, y + 3, color);
            d.text(body.get(1), tx, y + 12, color);
            String third = body.size() > 3 ? d.ellipsize(String.join(" ", body.subList(2, body.size())), room)
                    : body.get(2);
            d.text(third, tx, y + 21, color);
        }
    }

    /**
     * As {@link #draw(Draw, Theme, ToastSpec, int, int, long, boolean)}, faded out over the last
     * {@link Effect#VISIBLE_MS} of {@code leftMs}, the time before the toast leaves; nothing once it has left, so the game's slide-out moves an
     * empty card. When the player chose {@link ToastLeave#SLIDE}, the card is drawn whole until the slide ends.
     */
    @Internal
    public static void draw(Draw d, Theme theme, ToastSpec toast, int x, int y, long shownMs, boolean highlight,
                            long leftMs) {
        if (HostState.toastLeave() == ToastLeave.SLIDE) {
            draw(d, theme, toast, x, y, shownMs, highlight);
            return;
        }
        if (leftMs <= 0) {
            return;
        }
        d.pushAlpha(leaveAlpha(leftMs));
        try {
            draw(d, theme, toast, x, y, shownMs, highlight);
        } finally {
            d.popAlpha();
        }
    }

    /** The opacity {@code leftMs} before the toast leaves: 1, then down to 0 on the effects' ease-out cubic. */
    static float leaveAlpha(long leftMs) {
        if (leftMs >= Effect.VISIBLE_MS) {
            return 1F;
        }
        return 1F - Glide.Easing.OUT_CUBIC.apply(1F - Math.max(0L, leftMs) / (float) Effect.VISIBLE_MS);
    }

    /**
     * The card's height for {@code toast} measured with {@code d}'s font: {@link #PAD} above and below the rows it
     * shows at once ({@link #LINE} each, the last without its leading), plus {@link #GAP} and a
     * {@link KbdComponent#HEIGHT} key hint row when {@code withHint}; never under {@link #H}. A toast with no hint
     * shows three rows at most (title, body lines or the count fading or stacked in turn), so it stays {@link #H}.
     */
    @Internal
    public static int height(Draw d, ToastSpec toast, boolean withHint) {
        if (!withHint || toast.keyHint() == null) {
            return H;
        }
        int room = toast.cardWidth() - 5 - textX(toast);
        int rows = rows(d, toast, room).size();
        return Math.max(H, PAD + rows * LINE - 1 + GAP + KbdComponent.HEIGHT + PAD);
    }

    private static int textX(ToastSpec toast) {
        return toast.icon() != null ? 30 : toast.variant() != null ? 24 : 10;
    }

    /**
     * The text rows over a key hint, each cut to {@code room}: the title, then the count's number (its final text,
     * the widest it gets) or the body lines, {@link #MAX_BODY_LINES} at most.
     */
    private static List<String> rows(Draw d, ToastSpec toast, int room) {
        List<String> rows = new java.util.ArrayList<>();
        rows.add(d.ellipsize(toast.title(), room));
        if (toast.count() != null) {
            rows.add(toast.count().textAt(Long.MAX_VALUE));
            return rows;
        }
        List<String> body = toast.body().isEmpty() ? List.of() : d.wrap(toast.body(), room);
        for (int i = 0; i < body.size() && i < MAX_BODY_LINES; i++) {
            boolean last = i == MAX_BODY_LINES - 1 && body.size() > MAX_BODY_LINES;
            rows.add(last ? d.ellipsize(String.join(" ", body.subList(i, body.size())), room) : body.get(i));
        }
        return rows;
    }

    private static final int GAME_TITLE = 0xFFFFFF00;
    private static final int GAME_CHALLENGE = 0xFFFF88FF;

    /** The game's chat colours for a severity, on the game's dark toast card. */
    private static int gameInk(AlertComponent.Variant variant) {
        return switch (variant) {
            case SUCCESS -> 0xFF55FF55;
            case WARNING -> 0xFFFFFF55;
            case ERROR -> 0xFFFF5555;
            default -> 0xFF55FFFF;
        };
    }
}
