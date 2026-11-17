package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Maths;
import java.util.ArrayList;
import java.util.List;

/**
 * A reward opening on the HUD: the container of a {@link RewardReveal} shakes and opens in the middle of a card, then
 * the lines of what came out fill in one by one, their amounts counting up, and the card stays a while and fades.
 * It is a {@link HudPart}, so it reaches the screen on every port the HUD does, and it takes no input: the player
 * keeps moving, typing and clicking. The mod calls {@link #skip} from its own key or click handler to jump to the
 * end state.
 *
 * <pre>{@code
 * HudRewardReveal reveal = HudLayer.main().add(new HudRewardReveal("mymod", "reward", HudAnchor.CENTER));
 * // on the payload, render thread:
 * reveal.show(RewardReveal.of("Gold crate").container(ItemView.of("minecraft:chest"))
 *         .amount(ItemView.of("minecraft:gold_nugget"), "Coins", 1250, "$"));
 * }</pre>
 *
 * <p>A {@link #show} while a reveal is on screen folds into it ({@link RewardReveal#merge}): new lines join the end
 * of the list, a line with the same icon, label and unit counts on from where it was, and the stay starts again,
 * so five crates opened at once read as one list. With motion {@link MotionStyle#NONE} (the player's choice or
 * reduced motion) the end state shows at once and leaves without fading.
 */
@Incubating
public class HudRewardReveal extends HudPart {

    /** How long the container shakes before the list shows. */
    public static final int OPEN_MS = 700;
    /** Time between two lines coming in. */
    public static final int LINE_MS = 180;
    /** How long the full card stays before it fades, by default; {@link #stay(long)} changes it. */
    public static final int STAY_MS = 3500;
    /** How long the card takes to fade out. */
    public static final int FADE_MS = 300;
    private static final int FLASH_MS = 160;
    private static final int PAD = 6;
    private static final int HEAD = 20;
    private static final int ROW = 18;
    private static final int MIN_W = 120;
    private static final int MAX_W = 220;
    private static final long NEVER = Long.MIN_VALUE;

    private RewardReveal reveal = RewardReveal.of("");
    private final List<Long> lineAt = new ArrayList<>();
    private final List<Long> countAt = new ArrayList<>();
    private final List<Double> countFrom = new ArrayList<>();
    private long startMs = NEVER;
    private long skippedAt = NEVER;
    private long stayMs = STAY_MS;
    private int maxLines = 6;
    private String more = "+%d more";
    private MotionStyle style;
    private boolean measure;
    private int moreFor = -1;
    private String moreShown;

    /** A reveal part for the HUD layer, hidden until {@link #show}; {@code modId} and {@code id} name it as every {@link HudPart}. */
    @Incubating
    public HudRewardReveal(String modId, String id, HudAnchor anchor) {
        super(modId, id, anchor, 1, 1);
        this.visible = this::showing;
        // the card answers an event: it shows in every mode but HIDDEN, and wakes the immersive HUD itself
        showIn(HudMode.FULL, HudMode.MINIMAL, HudMode.IMMERSIVE);
    }

    /** Shows the reveal only while {@code when} also answers true; it still shows only while a reveal is on. */
    @Override
    public HudRewardReveal visibleWhen(java.util.function.BooleanSupplier when) {
        if (when == null) {
            super.visibleWhen(this::showing);
        } else {
            super.visibleWhen(() -> showing() && when.getAsBoolean());
        }
        return this;
    }

    /** How long the full list stays before it fades, {@link #STAY_MS} by default. */
    @Incubating
    public HudRewardReveal stay(long ms) {
        this.stayMs = Math.max(0L, ms);
        return this;
    }

    /** The most lines shown; the rest fold into one "+N more" line. 6 by default. */
    @Incubating
    public HudRewardReveal maxLines(int lines) {
        this.maxLines = Math.max(1, lines);
        this.measure = true;
        return this;
    }

    /** The folded line's text, with {@code %d} for the count, "+%d more" unless set; pass a translated string. */
    @Incubating
    public HudRewardReveal moreText(String format) {
        String checked = "+%d more";
        if (format != null) {
            try {
                String.format(format, 2);
                checked = format;
            } catch (RuntimeException e) {
                // a translation with a stray % would throw in every HUD frame: keep the default instead
            }
        }
        this.more = checked;
        this.moreFor = -1;
        this.measure = true;
        return this;
    }

    /** The folded line's text for {@code folded} lines, made again only when the count changes. */
    private String moreLine(int folded) {
        if (folded != this.moreFor) {
            this.moreFor = folded;
            this.moreShown = String.format(this.more, folded);
        }
        return this.moreShown;
    }

    /** The motion this reveal uses when the player has not picked one; {@link MotionStyle#SUBTLE} when null. */
    @Incubating
    public HudRewardReveal motionStyle(MotionStyle style) {
        this.style = style;
        return this;
    }

    /** Opens {@code reveal} now, or folds it into the one on screen. */
    @Incubating
    public HudRewardReveal show(RewardReveal reveal) {
        if (reveal == null) {
            return this;
        }
        long now = BaseComponent.clock().getAsLong();
        if (!showing()) {
            this.reveal = RewardReveal.of(reveal.title()).container(reveal.container());
            this.lineAt.clear();
            this.countAt.clear();
            this.countFrom.clear();
            this.startMs = now;
            this.skippedAt = motion() == MotionStyle.NONE ? now : NEVER;
            fold(reveal.lines(), 0L);
        } else {
            long t = now - this.startMs;
            if (this.skippedAt != NEVER) {
                this.skippedAt = now;
            }
            // New and summed lines start at t or later, so the fill end, and the stay after it, move with them.
            fold(reveal.lines(), t);
        }
        this.measure = true;
        wake();
        return this;
    }

    /** Jumps to the end state: every line in, every amount at its total; the stay starts now. */
    @Incubating
    public HudRewardReveal skip() {
        if (showing() && this.skippedAt == NEVER) {
            this.skippedAt = BaseComponent.clock().getAsLong();
        }
        return this;
    }

    /** Ends it at once. */
    @Incubating
    public HudRewardReveal clear() {
        this.startMs = NEVER;
        return this;
    }

    /** Whether a reveal is on screen, fading out included. */
    @Incubating
    public boolean showing() {
        if (this.startMs == NEVER) {
            return false;
        }
        long now = BaseComponent.clock().getAsLong();
        long fade = motion() == MotionStyle.NONE ? 0L : FADE_MS;
        if (this.skippedAt != NEVER) {
            return now - this.skippedAt < this.stayMs + fade;
        }
        return now - this.startMs < fillEnd() + this.stayMs + fade;
    }

    /** The lines shown now, merged, in order. */
    @Incubating
    public RewardReveal reveal() {
        return this.reveal;
    }

    private void fold(List<RewardReveal.Line> lines, long t) {
        long open = this.reveal.container() == null ? 0L : OPEN_MS;
        List<RewardReveal.Line> next = new ArrayList<>(this.reveal.lines());
        long last = this.lineAt.isEmpty() ? open - LINE_MS : this.lineAt.get(this.lineAt.size() - 1);
        for (RewardReveal.Line line : lines) {
            int at = RewardReveal.indexSumming(next, line);
            if (at >= 0) {
                RewardReveal.Line old = next.get(at);
                this.countFrom.set(at, value(at, old, t));
                this.countAt.set(at, Math.max(t, this.lineAt.get(at)));
                next.set(at, new RewardReveal.Line(old.icon(), old.label(), new ToastSpec.Count(
                        old.count().amount() + line.count().amount(), old.count().unit(), old.count().ms(), old.count().format())));
                continue;
            }
            last = Math.max(t, last + LINE_MS);
            next.add(line);
            this.lineAt.add(last);
            this.countAt.add(last);
            this.countFrom.add(0D);
        }
        this.reveal = new RewardReveal(this.reveal.title(), this.reveal.container(), next);
    }

    /** When, from the start, the last line is in and its amount settled. */
    private long fillEnd() {
        long end = this.reveal.container() == null ? 0L : OPEN_MS;
        List<RewardReveal.Line> lines = this.reveal.lines();
        int rows = shownRows();
        boolean folded = lines.size() > rows;
        // only the rows drawn count: lines folded into "+N more" never delay the stay
        for (int i = 0; i < rows; i++) {
            if (folded && i == rows - 1) {
                end = Math.max(end, this.lineAt.get(i));
                break;
            }
            ToastSpec.Count c = lines.get(i).count();
            end = Math.max(end, Math.max(this.lineAt.get(i), this.countAt.get(i)) + (c == null ? 0 : c.ms()));
        }
        return end;
    }

    private double value(int i, RewardReveal.Line line, long t) {
        ToastSpec.Count c = line.count();
        double from = this.countFrom.get(i);
        if (this.skippedAt != NEVER || c.ms() == 0) {
            return c.amount();
        }
        float f = Maths.clamp((t - this.countAt.get(i)) / (float) c.ms(), 0F, 1F);
        double eased = 1D - Math.pow(1D - f, 3);
        return f >= 1F ? c.amount() : from + (c.amount() - from) * eased;
    }

    private static String text(ToastSpec.Count c, double v) {
        String n = c.format().apply(v);
        return c.unit().isEmpty() ? n : n + " " + c.unit();
    }

    private MotionStyle motion() {
        return MotionStyle.resolve(BaseComponent.reducedMotion(), BaseComponent.playerMotion(), this.style, null);
    }

    private int shownRows() {
        int n = this.reveal.lines().size();
        return n <= this.maxLines ? n : this.maxLines;
    }

    @Override
    protected void update(Draw d, float partial) {
        if (!showing()) {
            return;
        }
        if (fontChanged()) {
            this.measure = true;
        }
        if (!this.measure) {
            return;
        }
        this.measure = false;
        int widest = d.width(this.reveal.title()) + (this.reveal.container() != null ? 20 : 0);
        List<RewardReveal.Line> lines = this.reveal.lines();
        for (int i = 0; i < lines.size(); i++) {
            RewardReveal.Line line = lines.get(i);
            int lw = d.width(line.label()) + (line.icon() != null ? 18 : 0);
            if (line.count() != null) {
                lw += 8 + d.width(text(line.count(), line.count().amount()));
            }
            widest = Math.max(widest, lw);
        }
        int rows = shownRows();
        int body = Math.max(rows * ROW, this.reveal.container() != null ? 34 : 0);
        size(Maths.clamp(widest + 2 * PAD, MIN_W, MAX_W), PAD + HEAD + body + PAD - 2);
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        if (!showing()) {
            return;
        }
        // in the immersive HUD the card would slide away 2.5 s after the last wake, before its stay ends
        wake();
        long now = BaseComponent.clock().getAsLong();
        long t = now - this.startMs;
        boolean still = motion() == MotionStyle.NONE;
        boolean skipped = this.skippedAt != NEVER;
        long open = this.reveal.container() == null ? 0L : OPEN_MS;
        float alpha = 1F;
        if (!still) {
            long out = skipped ? now - this.skippedAt - this.stayMs : t - fillEnd() - this.stayMs;
            alpha = out <= 0 ? 1F : Maths.clamp(1F - out / (float) FADE_MS, 0F, 1F);
        }
        if (alpha <= 0F) {
            return;
        }
        Palette p = theme.palette();
        d.pushAlpha(alpha);
        theme.frame().toast(d, p, x, y, this.w, this.h);
        int titleInk = Ink.readable(p, p.accent(), Ink.seen(p, p.surface()), Ink.TEXT);
        boolean opening = !skipped && !still && t < open;
        if (opening) {
            drawOpening(d, p, x, y, t, titleInk);
            d.popAlpha();
            return;
        }
        int tx = x + PAD;
        if (this.reveal.container() != null) {
            this.reveal.container().draw(d, x + PAD, y + PAD, p.text(), 1F);
            tx += 20;
        }
        d.textFit(this.reveal.title(), tx, y + PAD + 4, x + this.w - PAD - tx, titleInk);
        drawLines(d, p, x, y + PAD + HEAD, skipped ? Long.MAX_VALUE / 4 : t);
        long flash = t - open;
        if (open > 0 && !skipped && !still && flash < FLASH_MS) {
            int a = Math.round(160F * (1F - flash / (float) FLASH_MS));
            d.fill(x + 2, y + 2, x + this.w - 2, y + this.h - 2, Shapes.alpha(0xFFFFFFFF, a));
        }
        d.popAlpha();
    }

    private void drawOpening(Draw d, Palette p, int x, int y, long t, int titleInk) {
        d.textFit(this.reveal.title(), x + PAD, y + PAD + 4, this.w - 2 * PAD, titleInk);
        IconArt art = this.reveal.container();
        int size = 2 * art.height();
        int cx = x + (this.w - 2 * art.width()) / 2;
        int cy = y + PAD + HEAD + (this.h - PAD - HEAD - PAD - size) / 2;
        float f = t / (float) OPEN_MS;
        int dx = 0;
        int dy = 0;
        if (f > 0.25F) {
            // The shake quickens towards the opening: one pixel each side, the swap time shrinking from 90 to 40 ms.
            long period = Math.max(1, Math.round(90 - 50 * f));
            dx = (t / period) % 2 == 0 ? -1 : 1;
        }
        if (motion() == MotionStyle.BOUNCY && f > 0.85F) {
            dy = -2;
        }
        d.push(cx + dx, cy + dy, 2F);
        art.draw(d, 0, 0, p.text(), 1F);
        d.pop();
    }

    private void drawLines(Draw d, Palette p, int x, int top, long t) {
        List<RewardReveal.Line> lines = this.reveal.lines();
        int rows = shownRows();
        int folded = lines.size() > rows ? lines.size() - rows + 1 : 0;
        int right = x + this.w - PAD;
        int numberInk = Ink.readable(p, p.accent(), Ink.seen(p, p.surface()), Ink.TEXT);
        for (int i = 0; i < rows; i++) {
            int ry = top + i * ROW;
            if (folded > 0 && i == rows - 1) {
                if (t >= this.lineAt.get(i)) {
                    d.textFit(moreLine(folded), x + PAD, ry + 4, right - x - PAD, p.textSoft());
                }
                break;
            }
            if (t < this.lineAt.get(i)) {
                break;
            }
            RewardReveal.Line line = lines.get(i);
            int lx = x + PAD;
            if (line.icon() != null) {
                IconArt icon = line.icon();
                if (icon.width() > 16 || icon.height() > 16) {
                    ItemArt.fit(d, p, icon, lx, ry, 16, p.text(), true);
                } else {
                    icon.draw(d, lx, ry, p.text(), 1F);
                }
                lx += 18;
            }
            int room = right - lx;
            if (line.count() != null) {
                String n = text(line.count(), value(i, line, t));
                int nw = d.width(n);
                d.text(n, right - nw, ry + 4, numberInk);
                room -= nw + 8;
            }
            d.textFit(line.label(), lx, ry + 4, Math.max(0, room), p.text());
        }
    }
}
