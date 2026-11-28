package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A one-line countdown on the HUD, a small panel with a label and the time left as {@code m:ss}, made to sit
 * above the hotbar ("Round starts in 0:12"). The mod sets the time left each tick with {@link #remaining}; a
 * negative value hides the part. Under the {@link #warnUnder} threshold the time takes the palette's warn colour.
 * The text is built only when the second changes.
 *
 * <pre>{@code
 * HudCountdown start = HudLayer.main().add(new HudCountdown("mymod", "start", HudAnchor.BOTTOM_CENTER).label("Starts in"));
 * start.remaining(match.msUntilStart());
 * }</pre>
 */
public class HudCountdown extends HudPart {

    private static final int PAD = 3;
    private static final long BLINK_MS = 250;

    private String label = "";
    private long remaining = -1;
    private long warnUnder = 10_000;
    private String text = "";
    private long shownSecond = Long.MIN_VALUE;
    private boolean measure = true;
    private String flashText = "";
    private long flashStart = Long.MIN_VALUE;
    private long flashMs;
    private boolean wasFlashing;
    private String steady;

    public HudCountdown(String modId, String id, HudAnchor anchor) {
        super(modId, id, anchor, 2 * PAD + 1, 2 * PAD + 8);
        this.visible = () -> this.remaining >= 0 || this.steady != null || flashing();
    }

    public HudCountdown label(String words) {
        this.label = words == null ? "" : words;
        this.measure = true;
        return this;
    }

    /** Milliseconds left; negative hides the part. */
    public HudCountdown remaining(long ms) {
        if (ms >= 0 && (this.remaining < 0 || this.warnUnder > 0 && ms <= this.warnUnder)) {
            wake();
        }
        this.remaining = ms;
        return this;
    }

    /** The time turns the warn colour at or under this many milliseconds; 0 for never. */
    public HudCountdown warnUnder(long ms) {
        this.warnUnder = ms;
        return this;
    }

    /**
     * Text-only mode: shows {@code words} alone, with no time, blinking for {@code ms} milliseconds from now, then
     * the part goes back to the countdown (hidden when {@link #remaining} is negative). It stays steady under reduced motion.
     */
    public HudCountdown flash(String words, long ms) {
        this.flashText = words == null ? "" : words;
        this.flashMs = Math.max(0L, ms);
        this.flashStart = BaseComponent.clock().getAsLong();
        this.measure = true;
        wake();
        return this;
    }

    /**
     * Steady text-only mode: shows {@code words} alone, with no time, no blink and the usual text colour, until
     * {@code text(null)} goes back to the countdown ("Waiting for players", "Round over"). The part shows even with a
     * negative {@link #remaining}. A {@link #flash} still takes the part while it runs.
     */
    @Incubating
    public HudCountdown text(String words) {
        String now = words == null || words.isEmpty() ? null : words;
        if (now != null && !now.equals(this.steady)) {
            wake();
        }
        if (!java.util.Objects.equals(now, this.steady)) {
            this.measure = true;
        }
        this.steady = now;
        return this;
    }

    /** Whether a {@link #flash} is showing. */
    public boolean flashing() {
        return this.flashStart != Long.MIN_VALUE
                && BaseComponent.clock().getAsLong() - this.flashStart < this.flashMs;
    }

    @Override
    protected void update(Draw d, float partial) {
        if (fontChanged()) {
            this.measure = true;
        }
        boolean flash = flashing();
        if (flash != this.wasFlashing) {
            this.wasFlashing = flash;
            this.measure = true;
        }
        long second = (Math.max(0L, this.remaining) + 999L) / 1000L;
        if (second != this.shownSecond || this.measure) {
            this.shownSecond = second;
            this.measure = false;
            String time = CountdownComponent.format(this.remaining);
            this.text = flash ? this.flashText : this.steady != null ? this.steady
                    : this.label.isEmpty() ? time : this.label + " " + time;
            size(2 * PAD + d.width(this.text) + 1, this.h);
        }
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        Palette p = theme.palette();
        theme.frame().panel(d, p, x, y, this.w, this.h);
        boolean flash = flashing();
        if (flash && !BaseComponent.reducedMotion()
                && (BaseComponent.clock().getAsLong() - this.flashStart) / BLINK_MS % 2 == 1) {
            return;
        }
        boolean warn = flash || this.steady == null && this.warnUnder > 0 && this.remaining <= this.warnUnder;
        int ink = warn ? Shapes.readable(p.warn(), p.surface()) : Shapes.textFor(p, p.text(), p.surface());
        d.text(this.text, x + PAD, y + (this.h - 8) / 2 + 1, ink);
    }
}
