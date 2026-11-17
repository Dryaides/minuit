package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ItemTips;
import dev.dryaides.minuit.internal.Redraw;
import dev.dryaides.minuit.internal.port.Platform;
import java.util.ArrayList;
import java.util.List;

/** Holds a tooltip back until the same tip has stayed under the mouse for {@link #MS}, on {@link BaseComponent#clock()}. */
@Internal
public final class TipDelay {

    /** How long a tip waits under the mouse before it shows; 0 by default, a mod may set its own. */
    public static long MS = 0;

    private static final int PAD = ItemTipLook.PAD;

    private Tip tip;
    private long since;
    private List<String> fromLines;
    private Tip ofLines;
    private TipLayout layout;
    private Tip plainOf;
    private List<String> plain;

    /** Draws {@code shown} (null for none) in the game's tooltip once it has been the same tip for {@link #MS}. */
    public void draw(Draw d, List<String> shown, int mx, int my) {
        draw(d, null, shown, mx, my);
    }

    /**
     * Draws {@code shown} (null for none) once it has been the same tip for {@link #MS}: in {@code theme}'s popup
     * frame and inks, or in the game's tooltip for a null theme. Blank lines are dropped; a tip with none left
     * draws nothing.
     */
    public void draw(Draw d, Theme theme, List<String> shown, int mx, int my) {
        draw(d, theme, shown, mx, my, null);
    }

    /**
     * As {@link #draw(Draw, Theme, List, int, int)}, a themed popup kept inside {@code area} (the canvas a host
     * without a screen size gives) when it is not null, else inside the screen when its size is known.
     */
    public void draw(Draw d, Theme theme, List<String> shown, int mx, int my, Box area) {
        if (shown == null) {
            draw(d, theme, (Tip) null, mx, my, area);
            return;
        }
        if (!shown.equals(this.fromLines)) {
            this.fromLines = new ArrayList<>(shown);
            this.ofLines = Tip.lines(this.fromLines);
        }
        draw(d, theme, this.ofLines, mx, my, area);
    }

    /**
     * Draws {@code shown} (null for none) once it has been the same tip for {@link #MS}. A tip holding the game's
     * content goes to the game's own pipeline when the renderer has one; the rest is laid out here, in
     * {@code theme}'s popup, or in the game's box for a null theme. The layout is kept while the tip, the theme
     * and the GUI scale stay the same, so a steady tip draws without building anything.
     */
    public void draw(Draw d, Theme theme, Tip shown, int mx, int my, Box area) {
        if (HostState.itemTips() == ItemTips.VANILLA) {
            theme = null;
        }
        long now = Redraw.quietClock();
        if (shown == null ? this.tip != null : !shown.equals(this.tip)) {
            this.tip = shown;
            this.since = now;
        }
        if (shown == null || shown.isEmpty()) {
            return;
        }
        if (now - this.since < MS) {
            Redraw.ask();
            return;
        }
        if ((shown.hasGameContent() || theme == null && !plainLines(shown)) && d.tip(shown, mx, my, theme, area)) {
            return;
        }
        if (theme == null && plainLines(shown)) {
            if (!this.plain.isEmpty()) {
                d.tooltip(this.plain, mx, my);
            }
            return;
        }
        // An item's lines change under the same stack (damage, count, data), which Tip.equals cannot see.
        if (this.layout == null || shown.hasGameContent() || !this.layout.matches(shown, theme, d.pixelScale())) {
            this.layout = TipLayout.of(d, shown, theme);
        }
        if (this.layout.isEmpty()) {
            return;
        }
        int w = this.layout.w + 2 * PAD;
        int h = this.layout.h + 2 * PAD;
        int[] at = place(mx, my, w, h, area, (int) (Platform.screens().guiWidth() / d.atScale()),
                (int) (Platform.screens().guiHeight() / d.atScale()));
        this.layout.draw(d, at[0], at[1]);
    }

    /**
     * True when {@code tip} is plain coded lines, which the game's own tooltip draws as it always has; their
     * non-blank lines are then in {@link #plain}.
     */
    private boolean plainLines(Tip tip) {
        if (tip == this.plainOf) {
            return this.plain != null;
        }
        this.plainOf = tip;
        this.plain = null;
        if (tip.icon() != null || tip.title() != null || tip.badge() != null) {
            return false;
        }
        List<String> kept = new ArrayList<>();
        for (Tip.Part part : tip.parts()) {
            if (!(part instanceof Tip.Text t) || t.centred()) {
                return false;
            }
            if (!t.text().isBlank()) {
                kept.add(t.text());
            }
        }
        this.plain = kept;
        return true;
    }

    /**
     * Top-left of a {@code w} x {@code h} popup for a pointer at {@code mx},{@code my}: 12 px right and up, flipped
     * left of the pointer when it would cross the right edge, lifted when it would cross the bottom. The edges are
     * {@code area}'s when given, else the screen's; a size of 0 (no screen known) never clamps.
     */
    static int[] place(int mx, int my, int w, int h, Box area, int screenW, int screenH) {
        int left = 0;
        int top = 0;
        int right = screenW;
        int bottom = screenH;
        if (area != null) {
            left = area.x();
            top = area.y();
            right = area.right();
            bottom = area.bottom();
        }
        int x = mx + 12;
        int y = my - 12 - PAD;
        if (right > 0 && x + w > right - 2) {
            x = Math.max(left + 2, mx - 12 - w);
        }
        if (bottom > 0 && y + h > bottom - 2) {
            y = bottom - 2 - h;
        }
        y = Math.max(top + 2, y);
        return new int[] {x, y};
    }
}
