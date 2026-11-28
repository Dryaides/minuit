package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A team score bar on the HUD: a timer centred on top and, under it, one segment per team whose widths follow the
 * scores, each in its team colour with the team's head and score at its start. A segment never gets narrower than
 * its head and score; with all scores at 0 the segments are equal. Shares ease over about a tenth of a second, at
 * once under reduced motion. A team can also carry a text {@link #label} after its score, and a {@link #roster} of
 * small heads in a row under its segment, each with a ring in a state colour (hiding, found), cut with "+N" when
 * they do not fit.
 *
 * <pre>{@code
 * HudScoreBar bar = HudLayer.main().add(new HudScoreBar("mymod", "score", HudAnchor.TOP_CENTER, 2, 160));
 * bar.team(0, 0xFFE05050).team(1, 0xFF4F7FE0).head(0, redSkin).head(1, blueSkin);
 * bar.score(0, 12).score(1, 7).timer("2:41");
 * }</pre>
 */
@Incubating
public class HudScoreBar extends HudPart {

    private static final int PAD = 4;
    private static final int SEG_H = 14;
    private static final int HEAD = 10;
    private static final int TIMER_H = 10;
    private static final long EASE_MS = 120;
    private static final int ROSTER_H = 12;
    private static final int ROSTER_HEAD = 8;
    private static final int ROSTER_STEP = 11;

    /**
     * One head of a {@link #roster}; {@code ring} is the ARGB of its state ring, 0 for none. An {@code out} head
     * (eliminated, dead, gone) is dimmed under a red cross and keeps no ring.
     */
    @Incubating
    public record Member(AsyncImage skin, int ring, boolean out) {
        public Member(AsyncImage skin, int ring) {
            this(skin, ring, false);
        }

        /** A head that is out of the round. */
        public static Member out(AsyncImage skin) {
            return new Member(skin, 0, true);
        }
    }

    private final int[] colors;
    private final AsyncImage[] heads;
    private final String[] labels;
    private final int[] labelWidth;
    private final java.util.List<Member>[] rosters;
    private final int[] scores;
    private final String[] scoreText;
    private final int[] scoreWidth;
    private final float[] share;
    private final float[] shown;
    private String timer;
    private int timerWidth;
    private boolean measure = true;
    private long lastMs = Long.MIN_VALUE;

    /** @param teams how many segments; @param width the whole part, panel included, in GUI pixels */
    public HudScoreBar(String modId, String id, HudAnchor anchor, int teams, int width) {
        super(modId, id, anchor, width, PAD + SEG_H + PAD);
        int n = Math.max(1, teams);
        this.colors = new int[n];
        this.heads = new AsyncImage[n];
        this.labels = new String[n];
        this.labelWidth = new int[n];
        @SuppressWarnings("unchecked")
        java.util.List<Member>[] lists = new java.util.List[n];
        this.rosters = lists;
        this.scores = new int[n];
        this.scoreText = new String[n];
        this.scoreWidth = new int[n];
        this.share = new float[n];
        this.shown = new float[n];
        for (int i = 0; i < n; i++) {
            this.colors[i] = 0xFF808080;
            this.scoreText[i] = "0";
            this.share[i] = 1F / n;
            this.shown[i] = this.share[i];
        }
    }

    /** The segment colour of team {@code index}. */
    public HudScoreBar team(int index, int argb) {
        if (index >= 0 && index < this.colors.length) {
            this.colors[index] = argb;
        }
        return this;
    }

    /** A head at the start of the team's segment; null for none. */
    public HudScoreBar head(int index, AsyncImage skin) {
        if (index >= 0 && index < this.heads.length) {
            this.heads[index] = skin;
            this.measure = true;
        }
        return this;
    }

    /** Text after the team's score, such as {@code "Chameleons 4/4"}; null for none. */
    public HudScoreBar label(int index, String words) {
        if (index >= 0 && index < this.labels.length) {
            this.labels[index] = words == null || words.isEmpty() ? null : words;
            this.measure = true;
        }
        return this;
    }

    /**
     * The heads under the team's segment, in order, each ringed in its state colour. Heads past the segment's width
     * give way to a "+N". Null or empty for none; the row appears while any team has a roster.
     */
    public HudScoreBar roster(int index, java.util.List<Member> members) {
        if (index >= 0 && index < this.rosters.length) {
            this.rosters[index] = members == null || members.isEmpty() ? null : java.util.List.copyOf(members);
            resize();
        }
        return this;
    }

    private boolean hasRoster() {
        for (java.util.List<Member> r : this.rosters) {
            if (r != null) {
                return true;
            }
        }
        return false;
    }

    private void resize() {
        size(this.w, PAD + (this.timer == null ? 0 : TIMER_H) + SEG_H + (hasRoster() ? ROSTER_H : 0) + PAD);
    }

    public HudScoreBar score(int index, int points) {
        if (index >= 0 && index < this.scores.length && this.scores[index] != points) {
            this.scores[index] = points;
            this.scoreText[index] = Integer.toString(points);
            this.measure = true;
            float total = 0F;
            for (int s : this.scores) {
                total += Math.max(0, s);
            }
            for (int i = 0; i < this.share.length; i++) {
                this.share[i] = total <= 0F ? 1F / this.share.length : Math.max(0, this.scores[i]) / total;
            }
        }
        return this;
    }

    /** The text on top, such as {@code "2:41"} (see {@link CountdownComponent#format}); null for none. */
    public HudScoreBar timer(String words) {
        if (words == null ? this.timer != null : !words.equals(this.timer)) {
            this.timer = words;
            this.measure = true;
            resize();
        }
        return this;
    }

    private int minWidth(int i) {
        return 2 + (this.heads[i] != null ? HEAD + 2 : 0) + this.scoreWidth[i] + 2
                + (this.labels[i] != null ? 3 + this.labelWidth[i] : 0);
    }

    @Override
    protected void update(Draw d, float partial) {
        if (fontChanged()) {
            this.measure = true;
        }
        if (this.measure) {
            this.measure = false;
            this.timerWidth = this.timer == null ? 0 : d.width(this.timer);
            for (int i = 0; i < this.scoreText.length; i++) {
                this.scoreWidth[i] = d.width(this.scoreText[i]);
                this.labelWidth[i] = this.labels[i] == null ? 0 : d.width(this.labels[i]);
            }
        }
        long now = BaseComponent.clock().getAsLong();
        float step = this.lastMs == Long.MIN_VALUE || BaseComponent.reducedMotion()
                ? 1F : Math.min(1F, (now - this.lastMs) / (float) EASE_MS);
        for (int i = 0; i < this.shown.length; i++) {
            this.shown[i] += (this.share[i] - this.shown[i]) * step;
        }
        this.lastMs = now;
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        Palette p = theme.palette();
        theme.frame().panel(d, p, x, y, this.w, this.h);
        int top = y + PAD;
        if (this.timer != null) {
            d.text(this.timer, x + (this.w - this.timerWidth) / 2, top + 1, p.text());
            top += TIMER_H;
        }
        int n = this.colors.length;
        int barW = this.w - 2 * PAD;
        int minSum = 0;
        for (int i = 0; i < n; i++) {
            minSum += minWidth(i);
        }
        float spare = Math.max(0F, barW - minSum);
        float at = x + PAD;
        float total = 0F;
        for (float s : this.shown) {
            total += s;
        }
        for (int i = 0; i < n; i++) {
            float width = minSum > barW ? barW / (float) n
                    : minWidth(i) + spare * (total <= 0F ? 1F / n : this.shown[i] / total);
            int left = Math.round(at);
            int right = i == n - 1 ? x + PAD + barW : Math.round(at + width);
            d.fill(left, top, right, top + SEG_H, this.colors[i]);
            int ink = Ink.on(p, this.colors[i]);
            int cx = left + 2;
            if (this.heads[i] != null) {
                PlayerHeadComponent.draw(d, p, this.heads[i], cx, top + (SEG_H - HEAD) / 2, HEAD);
                cx += HEAD + 2;
            }
            d.text(this.scoreText[i], cx, top + (SEG_H - 8) / 2 + 1, ink);
            if (this.labels[i] != null) {
                d.text(this.labels[i], cx + this.scoreWidth[i] + 3, top + (SEG_H - 8) / 2 + 1, ink);
            }
            if (this.rosters[i] != null) {
                roster(d, p, this.rosters[i], left + 2, right - 2, top + SEG_H + 2);
            }
            at += width;
        }
    }

    private void roster(Draw d, Palette p, java.util.List<Member> members, int from, int to, int y) {
        int n = members.size();
        int shown = 0;
        String more = null;
        for (int k = n; k >= 0; k--) {
            String tail = k < n ? "+" + (n - k) : null;
            int need = k == 0 ? 0 : k * ROSTER_STEP - (ROSTER_STEP - ROSTER_HEAD);
            if (tail != null) {
                need += (k > 0 ? ROSTER_STEP - ROSTER_HEAD : 0) + d.width(tail);
            }
            if (need <= to - from || k == 0) {
                shown = k;
                more = tail;
                break;
            }
        }
        int cx = from;
        for (int i = 0; i < shown; i++) {
            Member m = members.get(i);
            int ring = m.out() ? 0 : m.ring();
            if (ring != 0) {
                d.fill(cx - 1, y - 1, cx + ROSTER_HEAD + 1, y, ring);
                d.fill(cx - 1, y + ROSTER_HEAD, cx + ROSTER_HEAD + 1, y + ROSTER_HEAD + 1, ring);
                d.fill(cx - 1, y, cx, y + ROSTER_HEAD, ring);
                d.fill(cx + ROSTER_HEAD, y, cx + ROSTER_HEAD + 1, y + ROSTER_HEAD, ring);
            }
            PlayerHeadComponent.draw(d, p, m.skin(), cx, y, ROSTER_HEAD);
            if (m.out()) {
                d.fill(cx, y, cx + ROSTER_HEAD, y + ROSTER_HEAD, 0xB0000000 | (p.surface() & 0xFFFFFF));
                for (int k = 0; k < ROSTER_HEAD; k++) {
                    d.fill(cx + k, y + k, cx + k + 1, y + k + 1, p.bad());
                    d.fill(cx + ROSTER_HEAD - 1 - k, y + k, cx + ROSTER_HEAD - k, y + k + 1, p.bad());
                }
            }
            cx += ROSTER_STEP;
        }
        if (more != null) {
            d.text(more, cx, y, p.textSoft());
        }
    }
}
