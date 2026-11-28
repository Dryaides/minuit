package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Theme;

/**
 * Damage numbers that pop where a hit landed, rise and fade. The caller gives the hit's point in the world, which the
 * part projects each frame with the camera the loader side feeds ({@link VanillaHud#camera}) so the number stays on
 * the mob as the player turns, or a position on the HUD in the layer's GUI pixels. The part draws over the whole HUD
 * and keeps no box; a world number out of view is not drawn. A normal
 * hit is white, a critical hit is twice the size in the palette's bad colour and pops in larger. At most
 * {@value #MAX} numbers live at once; a new one takes the oldest's place. Under reduced motion the numbers stay in
 * place and leave without fading.
 *
 * <pre>{@code
 * HudDamageNumbers hits = HudLayer.main().add(new HudDamageNumbers("mymod", "hits"));
 * hits.hit(mob.getX(), mob.getY() + mob.getBbHeight(), mob.getZ(), 162F, true);
 * }</pre>
 */
@Incubating
public class HudDamageNumbers extends HudPart {

    static final int MAX = 32;
    static final long LIFE_MS = 900L;
    static final int RISE = 18;
    private static final long POP_MS = 120L;
    private static final int STEP_X = 8;
    private static final int STEP_Y = 9;
    private static final int SHADOW = 0xFF3F3F3F;

    private final String[] texts = new String[MAX];
    private final int[] xs = new int[MAX];
    private final int[] ys = new int[MAX];
    private final long[] born = new long[MAX];
    private final boolean[] crits = new boolean[MAX];
    private final int[] dxs = new int[MAX];
    private final int[] dys = new int[MAX];
    private final boolean[] world = new boolean[MAX];
    private final double[] wxs = new double[MAX];
    private final double[] wys = new double[MAX];
    private final double[] wzs = new double[MAX];
    private final HudCamera.Point at = new HudCamera.Point();
    private int next;
    private long lifeMs = LIFE_MS;

    public HudDamageNumbers(String modId, String id) {
        super(modId, id, HudAnchor.TOP_LEFT, 1, 1);
        java.util.Arrays.fill(this.born, Long.MIN_VALUE);
        this.visible = this::active;
    }

    /** How long a number lives, 900 ms by default. */
    public HudDamageNumbers life(long ms) {
        this.lifeMs = Math.max(100L, ms);
        return this;
    }

    /** A hit of {@code amount} at ({@code x}, {@code y}), the number's centre. */
    public HudDamageNumbers hit(int x, int y, float amount, boolean crit) {
        return hit(x, y, format(amount), crit);
    }

    /** A hit shown as {@code text}, for a miss or an immune hit. */
    public HudDamageNumbers hit(int x, int y, String text, boolean crit) {
        int i = start(text, crit);
        this.world[i] = false;
        this.xs[i] = x;
        this.ys[i] = y;
        stagger(i);
        return this;
    }

    /** A hit of {@code amount} at a point in the world, the number's centre; projected again every frame. */
    public HudDamageNumbers hit(double x, double y, double z, float amount, boolean crit) {
        return hit(x, y, z, format(amount), crit);
    }

    public HudDamageNumbers hit(double x, double y, double z, String text, boolean crit) {
        int i = start(text, crit);
        this.world[i] = true;
        this.wxs[i] = x;
        this.wys[i] = y;
        this.wzs[i] = z;
        stagger(i);
        return this;
    }

    private int start(String text, boolean crit) {
        int i = this.next;
        this.next = (i + 1) % MAX;
        this.texts[i] = text;
        this.crits[i] = crit;
        this.born[i] = BaseComponent.clock().getAsLong();
        wake();
        return i;
    }

    private void stagger(int i) {
        long now = this.born[i];
        int n = 0;
        for (int k = 0; k < MAX; k++) {
            if (k != i && this.born[k] != Long.MIN_VALUE && now - this.born[k] < this.lifeMs && sameSpot(k, i)) {
                n++;
            }
        }
        this.dxs[i] = n == 0 ? 0 : (n % 2 == 1 ? STEP_X : -STEP_X);
        this.dys[i] = -STEP_Y * n;
    }

    private boolean sameSpot(int a, int b) {
        if (this.world[a] != this.world[b]) {
            return false;
        }
        if (this.world[a]) {
            return Math.abs(this.wxs[a] - this.wxs[b]) < 0.5 && Math.abs(this.wys[a] - this.wys[b]) < 0.5
                    && Math.abs(this.wzs[a] - this.wzs[b]) < 0.5;
        }
        return Math.abs(this.xs[a] - this.xs[b]) < 8 && Math.abs(this.ys[a] - this.ys[b]) < 8;
    }

    public HudDamageNumbers clear() {
        java.util.Arrays.fill(this.born, Long.MIN_VALUE);
        return this;
    }

    @Override
    protected boolean needsCamera() {
        return active();
    }

    /** Whether a number is still showing. */
    public boolean active() {
        long now = BaseComponent.clock().getAsLong();
        for (long b : this.born) {
            if (b != Long.MIN_VALUE && now - b < this.lifeMs) {
                return true;
            }
        }
        return false;
    }

    static String format(float amount) {
        float r = Math.round(amount * 100F) / 100F;
        if (r == Math.rint(r)) {
            return Long.toString((long) r);
        }
        String s = String.format(java.util.Locale.ROOT, "%.2f", r);
        return s.endsWith("0") ? s.substring(0, s.length() - 1) : s;
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        long now = BaseComponent.clock().getAsLong();
        boolean still = BaseComponent.reducedMotion();
        int bad = theme.palette().bad();
        int badShadow = Shapes.mix(bad, 0xFF000000, 0.75F);
        for (int k = 0; k < MAX; k++) {
            int i = (this.next + k) % MAX;
            long age = this.born[i] == Long.MIN_VALUE ? -1L : now - this.born[i];
            if (age < 0L || age >= this.lifeMs) {
                continue;
            }
            float px = this.xs[i];
            float py = this.ys[i];
            if (this.world[i]) {
                if (!project(this.wxs[i], this.wys[i], this.wzs[i], this.at) || !this.at.onScreen()) {
                    continue;
                }
                px = this.at.x();
                py = this.at.y();
            }
            px += this.dxs[i];
            py += this.dys[i];
            float t = age / (float) this.lifeMs;
            float rise = still ? 0F : RISE * (1F - (1F - t) * (1F - t));
            float fade = still || t < 0.6F ? 1F : 1F - (t - 0.6F) / 0.4F;
            int alpha = Math.round(fade * 255F);
            if (alpha < 8) {
                continue;
            }
            float scale = this.crits[i] ? 2F : 1F;
            if (this.crits[i] && !still && age < POP_MS) {
                scale += 0.8F * (1F - age / (float) POP_MS);
            }
            String text = this.texts[i];
            float tw = d.width(text) * scale;
            d.push(Math.round(px - tw / 2F), Math.round(py - rise - 4F * scale), scale);
            d.text(text, 1, 1, Shapes.alpha(this.crits[i] ? badShadow : SHADOW, alpha));
            d.text(text, 0, 0, Shapes.alpha(this.crits[i] ? bad : 0xFFFFFFFF, alpha));
            d.pop();
        }
    }
}
