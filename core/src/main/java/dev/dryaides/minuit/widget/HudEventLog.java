package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * A feed of short event lines on the HUD, apart from the chat: a level up, loot picked up, a quest step. Each line
 * holds an optional item icon, a tone (good, bad or accent), its amount as {@code "+8"} in that tone and a text.
 * A line posted with the same key as a line updated less than the merge window ago adds its amount to that line and
 * starts its hold again, so {@code +3 Gold} then {@code +5 Gold} reads {@code +8 Gold}. Lines hold for 4 s, then
 * fade out; past the cap the oldest line leaves first. New lines push in at the bottom, or at the top with
 * {@link #newestOnTop}. Under reduced motion lines neither slide nor fade.
 *
 * <pre>{@code
 * HudEventLog log = HudLayer.main().add(new HudEventLog("mymod", "events", HudAnchor.BOTTOM_RIGHT));
 * log.post("gold", HudEventLog.Tone.GOOD, ItemView.of("minecraft:gold_nugget"), 3, "Gold");
 * }</pre>
 */
@Incubating
public class HudEventLog extends HudPart {

    /** The colour of a line's mark and amount, from the theme's palette. */
    public enum Tone { GOOD, BAD, ACCENT }

    static final long MERGE_MS = 1500L;
    static final long HOLD_MS = 4000L;
    static final int CAP = 5;
    private static final long FADE_MS = 500L;
    private static final long SLIDE_MS = 160L;
    private static final long BUMP_MS = 140L;
    private static final int ROW = 20;
    private static final int GAP = 1;
    private static final int PAD = 3;
    private static final int MIN_W = 70;

    private static final class Line {
        final String key;
        final Tone tone;
        final ItemView icon;
        final String text;
        long amount;
        long born;
        long updated;
        String shown;
        String amountText;
        String amountGap;

        Line(String key, Tone tone, ItemView icon, String text, long amount, long now) {
            this.key = key;
            this.tone = tone;
            this.icon = icon;
            this.text = text;
            this.amount = amount;
            this.born = now;
            this.updated = now;
            this.shown = format();
            cacheAmount();
        }

        void cacheAmount() {
            this.amountText = this.amount == 0L ? "" : (this.amount > 0L ? "+" : "") + this.amount;
            this.amountGap = this.amountText + " ";
        }

        String format() {
            if (this.amount == 0L) {
                return this.text;
            }
            return (this.amount > 0L ? "+" : "") + this.amount + " " + this.text;
        }
    }

    private final List<Line> lines = new ArrayList<>();
    private int cap = CAP;
    private long mergeMs = MERGE_MS;
    private long holdMs = HOLD_MS;
    private boolean newestOnTop;
    private boolean measure = true;

    public HudEventLog(String modId, String id, HudAnchor anchor) {
        super(modId, id, anchor, MIN_W, CAP * (ROW + GAP) - GAP);
        this.visible = this::active;
    }

    /** The most lines shown at once, 5 by default; past it the oldest leaves. */
    public HudEventLog cap(int lines) {
        this.cap = Math.max(1, lines);
        while (this.lines.size() > this.cap) {
            this.lines.remove(0);
        }
        this.measure = true;
        return this;
    }

    /** How soon after a line's last update a post with its key still merges into it, 1.5 s by default. */
    public HudEventLog mergeWindow(long ms) {
        this.mergeMs = Math.max(0L, ms);
        return this;
    }

    /** How long a line stays before it fades, 4 s by default. */
    public HudEventLog hold(long ms) {
        this.holdMs = Math.max(200L, ms);
        return this;
    }

    /** Newest line at the top, pushing older ones down, instead of at the bottom. */
    public HudEventLog newestOnTop(boolean on) {
        this.newestOnTop = on;
        return this;
    }

    /**
     * One event. {@code key} names its kind for merging ({@code null} never merges), {@code icon} may be null, an
     * {@code amount} of 0 shows the text alone.
     */
    public HudEventLog post(String key, Tone tone, ItemView icon, long amount, String text) {
        long now = BaseComponent.clock().getAsLong();
        prune(now);
        if (key != null) {
            for (Line l : this.lines) {
                if (key.equals(l.key) && now - l.updated <= this.mergeMs) {
                    l.amount += amount;
                    l.updated = now;
                    l.shown = l.format();
                    l.cacheAmount();
                    this.measure = true;
                    wake();
                    return this;
                }
            }
        }
        this.lines.add(new Line(key, tone == null ? Tone.ACCENT : tone, icon, text == null ? "" : text, amount, now));
        while (this.lines.size() > this.cap) {
            this.lines.remove(0);
        }
        this.measure = true;
        wake();
        return this;
    }

    /** Removes every line at once. */
    public HudEventLog clear() {
        this.lines.clear();
        return this;
    }

    /** The lines still shown, oldest first, as drawn (e.g. "+8 Gold"). */
    public List<String> lines() {
        prune(BaseComponent.clock().getAsLong());
        List<String> out = new ArrayList<>(this.lines.size());
        for (Line l : this.lines) {
            out.add(l.shown);
        }
        return out;
    }

    /** Whether any line shows, fade included. */
    public boolean active() {
        prune(BaseComponent.clock().getAsLong());
        return !this.lines.isEmpty();
    }

    private void prune(long now) {
        long life = this.holdMs + (BaseComponent.reducedMotion() ? 0L : FADE_MS);
        for (int i = this.lines.size() - 1; i >= 0; i--) {
            if (now - this.lines.get(i).updated >= life) {
                this.lines.remove(i);
            }
        }
    }

    @Override
    protected void update(Draw d, float partial) {
        if (fontChanged()) {
            this.measure = true;
        }
        if (this.measure) {
            this.measure = false;
            int width = MIN_W;
            for (Line l : this.lines) {
                width = Math.max(width, lineWidth(d, l));
            }
            size(Math.max(this.w == MIN_W ? 0 : this.w, width), this.cap * (ROW + GAP) - GAP);
        }
    }

    private static int lineWidth(Draw d, Line l) {
        return PAD + (l.icon != null ? 18 : 0) + d.width(l.shown) + PAD;
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        long now = BaseComponent.clock().getAsLong();
        prune(now);
        int n = this.lines.size();
        if (n == 0) {
            return;
        }
        boolean still = BaseComponent.reducedMotion();
        Palette p = theme.palette();
        int step = ROW + GAP;
        float slide = 0F;
        long newestAge = now - this.lines.get(n - 1).born;
        if (!still && newestAge < SLIDE_MS) {
            float t = newestAge / (float) SLIDE_MS;
            slide = (1F - t) * (1F - t) * step;
        }
        boolean right = this.anchor.name().endsWith("RIGHT");
        for (int i = 0; i < n; i++) {
            Line l = this.lines.get(i);
            int fromNewest = n - 1 - i;
            float off = fromNewest * step - slide;
            int ry = this.newestOnTop ? Math.round(y + off) : Math.round(y + this.h - ROW - off);
            long since = now - l.updated;
            float a = still || since < this.holdMs ? 1F : 1F - (since - this.holdMs) / (float) FADE_MS;
            if (i == n - 1 && slide > 0F) {
                a *= 1F - slide / step;
            }
            if (a <= 0.03F) {
                continue;
            }
            int lw = Math.min(this.w, lineWidth(d, l));
            int lx = right ? x + this.w - lw : x;
            d.pushAlpha(a);
            try {
                theme.frame().panel(d, p, lx, ry, lw, ROW);
                int tone = color(p, l.tone);
                int cx = lx + PAD;
                if (l.icon != null) {
                    d.push(cx, ry + (ROW - 16) / 2F, 1F);
                    d.item(l.icon, 0, 0);
                    d.pop();
                    cx += 18;
                }
                int ty = ry + (ROW - 8) / 2;
                float bump = !still && since < BUMP_MS && l.updated != l.born ? 1F - since / (float) BUMP_MS : 0F;
                String amount = l.amountText;
                if (!amount.isEmpty()) {
                    if (bump > 0F) {
                        float s = 1F + 0.3F * bump;
                        d.push(cx, ty - 4F * (s - 1F), s);
                        d.text(amount, 0, 0, tone);
                        d.pop();
                    } else {
                        d.text(amount, cx, ty, tone);
                    }
                    cx += d.width(l.amountGap);
                }
                d.text(l.text, cx, ty, p.text());
            } finally {
                d.popAlpha();
            }
        }
    }

    private static int color(Palette p, Tone tone) {
        switch (tone) {
            case GOOD:
                return p.good();
            case BAD:
                return p.bad();
            default:
                return p.accent();
        }
    }
}
