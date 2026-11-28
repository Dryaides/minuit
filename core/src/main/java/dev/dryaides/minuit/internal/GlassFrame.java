package dev.dryaides.minuit.internal;


import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.FillFold;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.CheckboxComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A family's shapes in the glass mode: each part is drawn by the family into a recorder, the layers of every pixel
 * are blended into one colour, and the result goes out as rects, rows merged. A translucent face would otherwise
 * stack with the bevel rows, rims and shadows drawn over it into dark seams; flattened, every pixel blends once over
 * what is behind the panel, and the family keeps its silhouette, corners and relief.
 *
 * <p>Plans are kept per part, size, state and palette, as {@link FillFold} keeps its folds. A part that draws text,
 * an image or a clip is drawn by the family as it is.
 *
 * <p>Flattening keeps every family's look, so with {@code -Dminuit.raster=true} every drawn family wears this
 * frame, and a part of many rects is baked once and blitted ({@link RasterCache}).
 */
@Internal
public final class GlassFrame implements FrameStyle {
    private static final int PLANS = 512;
    private static final int MAX_AREA = 1 << 20;

    private final FrameStyle base;
    private final Map<Key, int[]> plans = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, int[]> eldest) {
            return size() > PLANS;
        }
    };
    int plansBuilt;

    public GlassFrame(FrameStyle base) {
        this.base = base;
    }

    /** The family's own shapes. */
    public FrameStyle base() {
        return this.base;
    }

    private boolean hit(Draw d, int x, int y, Key key) {
        int[] plan;
        synchronized (this.plans) {
            plan = this.plans.get(key);
        }
        if (plan == null || plan.length == 0) {
            return false;
        }
        draw(d, key, plan, x, y);
        return true;
    }

    private void draw(Draw d, Key key, int[] plan, int x, int y) {
        if (RasterCache.draw(d, this, key, plan, x, y)) {
            return;
        }
        for (int i = 1; i < plan.length; i += 5) {
            d.fill(x + plan[i], y + plan[i + 1], x + plan[i + 2], y + plan[i + 3], plan[i + 4]);
        }
    }

    private void paint(Draw d, Palette p, int x, int y, Key probe, Consumer<Draw> part) {
        Key key = probe.frozen();
        int[] plan;
        synchronized (this.plans) {
            plan = this.plans.get(key);
        }
        if (plan == null) {
            plan = flatten(part);
            synchronized (this.plans) {
                this.plans.put(key, plan);
                this.plansBuilt++;
            }
        }
        if (plan.length == 0) {
            d.push(x, y, 1F);
            part.accept(d);
            d.pop();
            return;
        }
        draw(d, key, plan, x, y);
    }

    public static int[] flatten(Consumer<Draw> part) {
        Recorder rec = new Recorder();
        part.accept(rec);
        if (rec.impure) {
            return new int[0];
        }
        if (rec.rects.isEmpty()) {
            return new int[] {0};
        }
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int[] r : rec.rects) {
            minX = Math.min(minX, r[0]);
            minY = Math.min(minY, r[1]);
            maxX = Math.max(maxX, r[2]);
            maxY = Math.max(maxY, r[3]);
        }
        int w = maxX - minX;
        int h = maxY - minY;
        if ((long) w * h > MAX_AREA) {
            return new int[0];
        }
        int[] grid = new int[w * h];
        for (int[] r : rec.rects) {
            for (int yy = r[1]; yy < r[3]; yy++) {
                int at = (yy - minY) * w - minX;
                for (int xx = r[0]; xx < r[2]; xx++) {
                    grid[at + xx] = over(r[4], grid[at + xx]);
                }
            }
        }
        List<int[]> done = new ArrayList<>();
        Map<Long, int[]> open = new LinkedHashMap<>();
        for (int row = 0; row < h; row++) {
            Map<Long, int[]> next = new LinkedHashMap<>();
            int col = 0;
            while (col < w) {
                int c = grid[row * w + col];
                int end = col + 1;
                while (end < w && grid[row * w + end] == c) {
                    end++;
                }
                if (c >>> 24 != 0) {
                    long run = (long) col << 48 | (long) end << 32 | c & 0xFFFFFFFFL;
                    int[] rect = open.remove(run);
                    if (rect == null) {
                        rect = new int[] {col + minX, row + minY, end + minX, 0, c};
                    }
                    rect[3] = row + minY + 1;
                    next.put(run, rect);
                }
                col = end;
            }
            done.addAll(open.values());
            open = next;
        }
        done.addAll(open.values());
        int[] plan = new int[1 + 5 * done.size()];
        int i = 1;
        for (int[] r : done) {
            System.arraycopy(r, 0, plan, i, 5);
            i += 5;
        }
        return plan;
    }

    static int over(int top, int under) {
        int ta = top >>> 24;
        if (ta == 0xFF || under >>> 24 == 0) {
            return top;
        }
        if (ta == 0) {
            return under;
        }
        float a = ta / 255F;
        float b = (under >>> 24) / 255F * (1F - a);
        float out = a + b;
        int rgb = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            float c = ((top >> shift & 0xFF) * a + (under >> shift & 0xFF) * b) / out;
            rgb |= Math.min(255, Math.round(c)) << shift;
        }
        return Math.round(out * 255F) << 24 | rgb;
    }

    private static final ThreadLocal<Key> PROBE = ThreadLocal.withInitial(Key::new);

    private static Key key(String part, Palette palette) {
        Key k = PROBE.get();
        k.part = part;
        k.palette = palette;
        k.n = 0;
        return k;
    }

    static final class Key {
        private String part;
        private Palette palette;
        private int[] state = new int[8];
        private int n;

        Key i(int v) {
            this.state[this.n++] = v;
            return this;
        }

        Key b(boolean v) {
            return i(v ? 1 : 0);
        }

        Key f(float v) {
            return i(Float.floatToIntBits(v));
        }

        Key e(Enum<?> v) {
            return i(v == null ? -1 : v.ordinal());
        }

        Key frozen() {
            Key k = new Key();
            k.part = this.part;
            k.palette = this.palette;
            k.state = Arrays.copyOf(this.state, this.n);
            k.n = this.n;
            return k;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Key k) || k.palette != this.palette || k.n != this.n || !k.part.equals(this.part)) {
                return false;
            }
            for (int j = 0; j < this.n; j++) {
                if (k.state[j] != this.state[j]) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public int hashCode() {
            int h = 31 * (31 * this.part.hashCode() + System.identityHashCode(this.palette)) + this.n;
            for (int j = 0; j < this.n; j++) {
                h = 31 * h + this.state[j];
            }
            return h;
        }
    }

    private static final class Recorder extends Draw {
        final List<int[]> rects = new ArrayList<>();
        boolean impure;

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            this.rects.add(new int[] {x0, y0, x1, y1, argb});
        }

        @Override protected void string(String text, int x, int y, int argb) { this.impure = true; }
        @Override public int width(String text) { return 0; }
        @Override public String cut(String text, int maxWidth) { return text; }
        @Override public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH,
                                   float alpha) { this.impure = true; }
        @Override protected void pushPose(float x, float y, float scale) { this.impure = true; }
        @Override protected void popPose() { }
        @Override public void scissor(int x0, int y0, int x1, int y1) { this.impure = true; }
        @Override public void endScissor() { }
        @Override public void tooltip(List<String> lines, int x, int y) { this.impure = true; }
    }

    @Override
    public Insets bleed() {
        return this.base.bleed();
    }

    @Override
    public int corner() {
        return this.base.corner();
    }

    @Override
    public void shadow(Draw d, Palette p, int x, int y, int w, int h, int color) {
        Key key = key("shadow", p).i(w).i(h).i(color);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.shadow(r, p, 0, 0, w, h, color));
        }
    }

    @Override
    public void dropShadow(Draw d, Palette p, int x, int y, int w, int h, int depth) {
        Key key = key("dropShadow", p).i(w).i(h).i(depth);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.dropShadow(r, p, 0, 0, w, h, depth));
        }
    }

    @Override
    public Insets panelInsets() {
        return this.base.panelInsets();
    }

    @Override
    public int panelShadow() {
        return this.base.panelShadow();
    }

    @Override
    public void panel(Draw d, Palette p, int x, int y, int w, int h) {
        Key key = key("panel", p).i(w).i(h);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.panel(r, p, 0, 0, w, h));
        }
    }

    @Override
    public void header(Draw d, Palette p, int x, int y, int w, int h) {
        Key key = key("header", p).i(w).i(h);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.header(r, p, 0, 0, w, h));
        }
    }

    @Override
    public void section(Draw d, Palette p, int x, int y, int w, int h) {
        Key key = key("section", p).i(w).i(h);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.section(r, p, 0, 0, w, h));
        }
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        Key key = key("well", p).i(w).i(h).b(focused);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.well(r, p, 0, 0, w, h, focused));
        }
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused, boolean lit) {
        Key key = key("well", p).i(w).i(h).b(focused).b(lit);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.well(r, p, 0, 0, w, h, focused, lit));
        }
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, boolean highlight) {
        Key key = key("raised", p).i(w).i(h).i(color).b(highlight);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.raised(r, p, 0, 0, w, h, color, highlight));
        }
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, Shapes.Relief relief) {
        Key key = key("raisedRelief", p).i(w).i(h).i(color).e(relief);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.raised(r, p, 0, 0, w, h, color, relief));
        }
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h,
            ButtonComponent.Role role, int color, Shapes.Relief relief) {
        Key key = key("button", p).i(w).i(h).e(role).i(color).e(relief);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.button(r, p, 0, 0, w, h, role, color, relief));
        }
    }

    @Override
    public int selectedFace(Palette p, float hover) {
        return this.base.selectedFace(p, hover);
    }

    @Override
    public void selectedMark(Draw d, Palette p, int x, int y, int w, int h, int color) {
        this.base.selectedMark(d, p, x, y, w, h, color);
    }

    @Override
    public Shapes.Relief selectedRelief() {
        return this.base.selectedRelief();
    }

    @Override
    public int pressTravel() {
        return this.base.pressTravel();
    }

    @Override
    public int buttonLip(int h) {
        return this.base.buttonLip(h);
    }

    @Override
    public int pressMs() {
        return this.base.pressMs();
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h,
            ButtonComponent.Role role, int color, Shapes.Relief relief, int sunk) {
        Key key = key("button", p).i(w).i(h).e(role).i(color).e(relief).i(sunk);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.button(r, p, 0, 0, w, h, role, color, relief, sunk));
        }
    }

    @Override
    public int pressShiftX() {
        return this.base.pressShiftX();
    }

    @Override
    public int selectedTravel() {
        return this.base.selectedTravel();
    }

    @Override
    public void bar(Draw d, Palette p, int x, int y, int w, int h, float value, int color) {
        Key key = key("bar", p).i(w).i(h).f(value).i(color);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.bar(r, p, 0, 0, w, h, value, color));
        }
    }

    @Override
    public void knob(Draw d, Palette p, int x, int y, boolean lit) {
        Key key = key("knob", p).b(lit);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.knob(r, p, 0, 0, lit));
        }
    }

    @Override
    public void track(Draw d, Palette p, int x, int y, int w, int h, int color) {
        Key key = key("track", p).i(w).i(h).i(color);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.track(r, p, 0, 0, w, h, color));
        }
    }

    /**
     * The smoke takes the groove's fill and its dark outline melts into it, Bedrock's included: in glass every
     * family's off groove gets the rim, square on Bedrock.
     */
    @Override
    public void trackEdge(Draw d, Palette p, int x, int y, int w, int h, int color) {
        if (FrameStyles.isBedrock(this.base)) {
            Shapes.ring(d, x, y, w, h, 0, color);
        } else {
        Key key = key("trackEdge", p).i(w).i(h).i(color);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.trackEdge(r, p, 0, 0, w, h, color));
        }
        }
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active) {
        Palette m = GlassPalette.marks(p);
        Key key = key("toggleKnob", m).i(face).b(active);
        if (!hit(d, x, y, key)) {
            paint(d, m, x, y, key,
                    r -> this.base.toggleKnob(r, m, 0, 0, face, active));
        }
    }

    @Override
    public void groove(Draw d, Palette p, int x, int y, int w, int h, int filled, int steps, boolean active) {
        Key key = key("groove", p).i(w).i(h).i(filled).i(steps).b(active);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.groove(r, p, 0, 0, w, h, filled, steps, active));
        }
    }

    @Override
    public void grooveSpan(Draw d, Palette p, int x, int y, int w, int h, int from, int to, int steps, boolean active) {
        Key key = key("grooveSpan", p).i(w).i(h).i(from).i(to).i(steps).b(active);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.grooveSpan(r, p, 0, 0, w, h, from, to, steps, active));
        }
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active, boolean lit) {
        Palette m = GlassPalette.marks(p);
        Key key = key("toggleKnob", m).i(face).b(active).b(lit);
        if (!hit(d, x, y, key)) {
            paint(d, m, x, y, key,
                    r -> this.base.toggleKnob(r, m, 0, 0, face, active, lit));
        }
    }

    @Override
    public void slot(Draw d, Palette p, int x, int y, boolean hovered, boolean marked) {
        Key key = key("slot", p).b(hovered).b(marked);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.slot(r, p, 0, 0, hovered, marked));
        }
    }

    @Override
    public void field(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        Key key = key("field", p).i(w).i(h).b(focused);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.field(r, p, 0, 0, w, h, focused));
        }
    }

    @Override
    public int fieldText(Palette p) {
        return this.base.fieldText(p);
    }

    @Override
    public int fieldHint(Palette p) {
        return this.base.fieldHint(p);
    }

    @Override
    public void hotbar(Draw d, Palette p, int x, int y) {
        Key key = key("hotbar", p);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.hotbar(r, p, 0, 0));
        }
    }

    @Override
    public void hotbarSelection(Draw d, Palette p, int x, int y) {
        Key key = key("hotbarSelection", p);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.hotbarSelection(r, p, 0, 0));
        }
    }

    @Override
    public boolean gameWidgets() {
        return this.base.gameWidgets();
    }

    @Override
    public boolean smooth() {
        return this.base.smooth();
    }

    @Override
    public boolean selectedKeepsRelief() {
        return this.base.selectedKeepsRelief();
    }

    @Override
    public void chosenSegment(Draw d, Palette p, int x, int y, int w, int h, int face) {
        this.base.chosenSegment(d, p, x, y, w, h, face);
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        Key key = key("checkbox", p).i(side).b(on).b(lit).b(active);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.checkbox(r, p, 0, 0, side, on, lit, active));
        }
    }

    @Override
    public void sliderBar(Draw d, Palette p, int x, int y, int w, int h, boolean lit, boolean active) {
        Key key = key("sliderBar", p).i(w).i(h).b(lit).b(active);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.sliderBar(r, p, 0, 0, w, h, lit, active));
        }
    }

    @Override
    public void sliderHandle(Draw d, Palette p, int x, int y, int h, boolean lit) {
        Key key = key("sliderHandle", p).i(h).b(lit);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.sliderHandle(r, p, 0, 0, h, lit));
        }
    }

    @Override
    public void tab(Draw d, Palette p, int x, int y, int w, int h, boolean selected, boolean lit) {
        Key key = key("tab", p).i(w).i(h).b(selected).b(lit);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.tab(r, p, 0, 0, w, h, selected, lit));
        }
    }

    @Override
    public int buttonHeight() {
        return this.base.buttonHeight();
    }

    @Override
    public int tabHeight(int base) {
        return this.base.tabHeight(base);
    }

    @Override
    public int tabInset(int h, boolean selected) {
        return this.base.tabInset(h, selected);
    }

    @Override
    public void tabRule(Draw d, Palette p, int x, int y, int w, int h) {
        Key key = key("tabRule", p).i(w).i(h);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.tabRule(r, p, 0, 0, w, h));
        }
    }

    @Override
    public int tabGap() {
        return this.base.tabGap();
    }

    @Override
    public int tabText(Palette p, boolean selected, boolean active) {
        return this.base.tabText(p, selected, active);
    }

    @Override
    public int scrollerGap() {
        return this.base.scrollerGap();
    }

    @Override
    public void scroller(Draw d, Palette p, int x, int y, int h, int thumbY, int thumbH, boolean lit) {
        int thumbAt = thumbY - y;
        Key key = key("scroller", p).i(h).i(thumbAt).i(thumbH).b(lit);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.scroller(r, p, 0, 0, h, thumbAt, thumbH, lit));
        }
    }

    @Override
    public void plate(Draw d, Palette p, int x, int y, int w, int h, int fill, int edge) {
        Key key = key("plate", p).i(w).i(h).i(fill).i(edge);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.plate(r, p, 0, 0, w, h, fill, edge));
        }
    }

    @Override
    public void ringAround(Draw d, Palette p, int x, int y, int w, int h, int outset, int color) {
        Key key = key("ringAround", p).i(w).i(h).i(outset).i(color);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.ringAround(r, p, 0, 0, w, h, outset, color));
        }
    }

    @Override
    public int buttonCorner() {
        return this.base.buttonCorner();
    }

    @Override
    public void panelEdge(Draw d, Palette p, int x, int y, int w, int h, int thickness, int color) {
        Key key = key("panelEdge", p).i(w).i(h).i(thickness).i(color);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.panelEdge(r, p, 0, 0, w, h, thickness, color));
        }
    }

    @Override
    public void plateEdge(Draw d, Palette p, int x, int y, int w, int h, int thickness, int color) {
        Key key = key("plateEdge", p).i(w).i(h).i(thickness).i(color);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.plateEdge(r, p, 0, 0, w, h, thickness, color));
        }
    }

    @Override
    public int plateCorner(int w, int h) {
        return this.base.plateCorner(w, h);
    }

    @Override
    public void dot(Draw d, Palette p, int x, int y, int side, int fill, int edge) {
        Key key = key("dot", p).i(side).i(fill).i(edge);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.dot(r, p, 0, 0, side, fill, edge));
        }
    }

    @Override
    public void row(Draw d, Palette p, int x, int y, int w, int h, int face) {
        Key key = key("row", p).i(w).i(h).i(face);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.row(r, p, 0, 0, w, h, face));
        }
    }

    @Override
    public void popup(Draw d, Palette p, int x, int y, int w, int h) {
        Key key = key("popup", p).i(w).i(h);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.popup(r, p, 0, 0, w, h));
        }
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side,
            CheckboxComponent.State state, boolean lit, boolean active) {
        Key key = key("checkbox", p).i(side).e(state).b(lit).b(active);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.checkbox(r, p, 0, 0, side, state, lit, active));
        }
    }

    @Override
    public void radio(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        Palette m = GlassPalette.marks(p);
        Key key = key("radio", m).i(side).b(on).b(lit).b(active);
        if (!hit(d, x, y, key)) {
            paint(d, m, x, y, key,
                    r -> this.base.radio(r, m, 0, 0, side, on, lit, active));
        }
    }

    @Override
    public void toast(Draw d, Palette p, int x, int y, int w, int h) {
        Key key = key("toast", p).i(w).i(h);
        if (!hit(d, x, y, key)) {
            paint(d, p, x, y, key,
                    r -> this.base.toast(r, p, 0, 0, w, h));
        }
    }
}
