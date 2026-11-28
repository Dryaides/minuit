package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A combo readout on the HUD: a label, the combo's total damage drawn twice the size, the hit count as
 * {@code "41x Combo"} and, on the right, the last hits as {@code "+4.0"} lines stacked newest first, each fading
 * out. Every {@link #hit} adds to the combo; a hit later than the window after the previous one starts a new combo,
 * and the part fades out once the window has run out. The total pops a little on each hit, except under reduced
 * motion.
 *
 * <pre>{@code
 * HudCombo combo = HudLayer.main().add(new HudCombo("mymod", "combo", HudAnchor.TOP_RIGHT));
 * combo.hit(damage);
 * }</pre>
 */
@Incubating
public class HudCombo extends HudPart {

    static final long WINDOW_MS = 3000L;
    private static final long FADE_MS = 500L;
    private static final long DELTA_MS = 1500L;
    private static final long POP_MS = 150L;
    private static final int DELTAS = 4;
    private static final int PAD = 4;
    private static final int GAP = 6;

    private String label = "Damage";
    private long windowMs = WINDOW_MS;
    private float total;
    private int count;
    private long lastMs = Long.MIN_VALUE;
    private String totalText = "";
    private String countText = "";
    private final String[] deltas = new String[DELTAS];
    private final long[] deltaBorn = new long[DELTAS];
    private boolean measure = true;
    private int leftWidth;
    private int rightWidth;

    public HudCombo(String modId, String id, HudAnchor anchor) {
        super(modId, id, anchor, 1, PAD + 8 + 2 + 16 + 2 + 8 + PAD);
        this.visible = this::active;
    }

    /** The word over the total, "Damage" by default. */
    public HudCombo label(String text) {
        this.label = text == null ? "" : text;
        this.measure = true;
        return this;
    }

    /** The most time between two hits of one combo, 3 s by default. */
    public HudCombo window(long ms) {
        this.windowMs = Math.max(100L, ms);
        return this;
    }

    /** One hit of {@code amount}: adds to the running combo, or starts a new one when the window has run out. */
    public HudCombo hit(float amount) {
        long now = BaseComponent.clock().getAsLong();
        if (this.lastMs == Long.MIN_VALUE || now - this.lastMs > this.windowMs) {
            this.total = 0F;
            this.count = 0;
            java.util.Arrays.fill(this.deltas, null);
        }
        this.total += amount;
        this.count++;
        this.lastMs = now;
        System.arraycopy(this.deltas, 0, this.deltas, 1, DELTAS - 1);
        System.arraycopy(this.deltaBorn, 0, this.deltaBorn, 1, DELTAS - 1);
        this.deltas[0] = "+" + oneDecimal(amount);
        this.deltaBorn[0] = now;
        this.totalText = oneDecimal(this.total);
        this.countText = this.count + "x Combo";
        this.measure = true;
        wake();
        return this;
    }

    /** Ends the combo at once. */
    public HudCombo clear() {
        this.lastMs = Long.MIN_VALUE;
        return this;
    }

    /** The running combo's total damage, 0 once it has run out. */
    public float total() {
        return running() ? this.total : 0F;
    }

    /** The running combo's hit count, 0 once it has run out. */
    public int count() {
        return running() ? this.count : 0;
    }

    private boolean running() {
        return this.lastMs != Long.MIN_VALUE && BaseComponent.clock().getAsLong() - this.lastMs <= this.windowMs;
    }

    /** Whether it shows: during the combo and its fade out. */
    public boolean active() {
        return this.lastMs != Long.MIN_VALUE
                && BaseComponent.clock().getAsLong() - this.lastMs < this.windowMs + FADE_MS;
    }

    private static String oneDecimal(float v) {
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    @Override
    protected void update(Draw d, float partial) {
        if (fontChanged()) {
            this.measure = true;
        }
        if (this.measure) {
            this.measure = false;
            this.leftWidth = Math.max(d.width(this.label), Math.max((int) Math.ceil(d.width(this.totalText) * 2.25F), d.width(this.countText)));
            int right = d.width("+00.0");
            for (String s : this.deltas) {
                if (s != null) {
                    right = Math.max(right, d.width(s));
                }
            }
            this.rightWidth = Math.max(this.rightWidth, right);
            size(PAD + Math.max(this.leftWidth, 40) + GAP + this.rightWidth + PAD, this.h);
        }
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        long now = BaseComponent.clock().getAsLong();
        long since = now - this.lastMs;
        float fade = since <= this.windowMs || BaseComponent.reducedMotion() ? 1F
                : 1F - (since - this.windowMs) / (float) FADE_MS;
        if (fade <= 0.03F) {
            return;
        }
        Palette p = theme.palette();
        d.pushAlpha(fade);
        try {
            theme.frame().panel(d, p, x, y, this.w, this.h);
            int left = x + PAD;
            int top = y + PAD;
            d.text(this.label, left, top, p.textSoft());
            float scale = 2F;
            if (!BaseComponent.reducedMotion() && since < POP_MS) {
                scale += 0.25F * (1F - since / (float) POP_MS);
            }
            d.push(left, Math.round(top + 10 - 4F * (scale - 2F)), scale);
            d.text(this.totalText, 0, 0, p.text());
            d.pop();
            d.text(this.countText, left, top + 10 + 18, p.textSoft());
            int rx = x + this.w - PAD - this.rightWidth;
            int ry = top + 1;
            for (int i = 0; i < DELTAS; i++) {
                String s = this.deltas[i];
                if (s == null) {
                    continue;
                }
                long age = now - this.deltaBorn[i];
                if (age >= DELTA_MS && !BaseComponent.reducedMotion()) {
                    continue;
                }
                float a = BaseComponent.reducedMotion() || age < DELTA_MS / 2 ? 1F
                        : 1F - (age - DELTA_MS / 2) / (float) (DELTA_MS / 2);
                int alpha = Math.round(a * 255F);
                if (alpha >= 8) {
                    d.text(s, rx, ry + 9 * i, Shapes.alpha(p.good(), alpha));
                }
            }
        } finally {
            d.popAlpha();
        }
    }
}
