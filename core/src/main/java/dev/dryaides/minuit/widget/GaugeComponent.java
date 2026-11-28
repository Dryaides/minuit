package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Redraw;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleFunction;

/**
 * A value on a radial dial with thresholds: the arc fills up to the value in the colour of the zone it is in,
 * and a thin band outside the arc shows every zone.
 *
 * <pre>{@code
 * GaugeComponent load = add(new GaugeComponent(at(new Box("load", 10, 10, 70, 60)), 0, 100, 42)
 *         .zones(60, 85)
 *         .label(words.get("mymod.load"))
 *         .unit("%"));
 * load.setValue(current);
 * }</pre>
 *
 * <p>{@link #zones(double...)} takes the limits between the zones. One limit gives good and bad, two give good, warn and
 * bad; {@link #zoneColors(int...)} gives other colours. Without limits the arc takes the theme's primary colour. A
 * value change glides, and jumps under {@link BaseComponent#reducedMotion}. {@link #range(double, double)} changes the
 * range while it shows and {@link #mark(int, double, Mark)} puts a limit line or a bug on the arc. NaN or an infinity
 * shows a dash and an empty arc, and a value outside the range stops at the arc's ends, while the text says the true
 * value.
 *
 * <p>{@link #ticks(double)} adds a scale outside the arc, with {@link #minorEvery(int)}, {@link #labelEvery(int)} and
 * {@link #labelFormat(DoubleFunction)} as on {@link TapeComponent}; the numbers sit inside the arc and go first when
 * the room runs out. {@link #bare(boolean)} leaves a hairline track, the fill, ticks and shadowed text, to read over
 * the world. {@code sweep(180).ticks(10).labelEvery(5).bare(true)} is a speed dial.
 *
 * <p>The arc is whole pixels, worked out once for a size, and a frame allocates nothing at rest. It only shows: no focus,
 * no keys. A box too small for the words drops the label, then the value, then the band; the tooltip then tells what
 * was dropped.
 */
public class GaugeComponent extends BaseComponent {
    private static final int BUCKETS = 720;
    private static final int BAND_W = 2;
    private static final int BAND_GAP = 1;
    private static final int MIN_R_FOR_BAND = 12;
    private static final int LINE_PITCH = 10;
    private static final int LABEL_H = 8;
    private static final int CENTER_PAD = 2;
    private static final double SEPARATOR = 0.55D;
    private static final double GLIDE_MS = 70D;
    static final int SMOOTH_BUDGET = 750;
    /** Slots for {@link #mark(int, double, Mark)}: 0 to 7. */
    @Incubating
    public static final int MARK_SLOTS = 8;
    private static final int TICK = 2;
    private static final int TICK_STEP = 3;
    private static final int TICK_LONG = 4;
    private static final int MAX_TICKS = 200;
    private static final int MIN_R_FOR_LABELS = 18;

    private double min;
    private double max;
    private final double[] markValue = new double[MARK_SLOTS];
    private final Mark[] markKind = new Mark[MARK_SLOTS];
    private final int[] markColor = new int[MARK_SLOTS];
    private double target;
    private double shown;
    private long lastStep = Long.MIN_VALUE;
    private boolean firstFrame = true;

    private double[] cuts = new double[0];
    private int[] zoneColors = new int[0];
    private int sweep = 270;
    private int thickness;
    private String label = "";
    private String unit = "";
    private DoubleFunction<String> valueFormat;
    private double tickStep;
    private int minorEvery = 1;
    private int labelEvery = 2;
    private DoubleFunction<String> labelFormat = DataLook::number;
    private boolean bare;
    private final Ticks tickLabels = new Ticks();

    private boolean dirty = true;
    private int laidW = -1;
    private int laidH = -1;
    private int laidGen = -1;
    private final int[] boxes = new int[4 * (MAX_TICKS + 5)];
    private int side;
    private int radius;
    private int discX;
    private int discY;
    private int inner;
    private boolean band;
    private int tickRoom;
    private int rim;
    private boolean labelsShow;
    private int[] cells = new int[0];
    private final int[] colours = new int[2 * BUCKETS];
    private double colouredAt = Double.NaN;
    private Palette colouredFor;
    private boolean colouredActive;
    private int[] zoneInks = new int[0];
    private int trackInk;
    private boolean smooth;
    private final Smooth layer = new Smooth();
    private boolean detailsInLayer;
    private int layerSub;
    private int bareInk;
    private int bareShadow;
    private boolean bareOnFace;
    private double[] cutSines = new double[0];
    private double[] cutCosines = new double[0];
    private long smoothKey = Long.MIN_VALUE;
    private boolean smoothShown;

    private boolean textDirty = true;
    private String valueText = "";
    private String fitValue = "";
    private String fitLabel = "";
    private boolean showValue;
    private boolean showLabel;
    private int textY;
    private List<String> tip;

    /** @param value the value at the start; it shows at once */
    public GaugeComponent(Box box, double min, double max, double value) {
        super(box);
        this.min = Math.min(min, max);
        this.max = Math.max(min, max);
        this.target = value;
        this.shown = Double.isFinite(value) ? clamp(value) : this.min;
        Arrays.fill(markValue, Double.NaN);
    }

    /** The limits between the zones, in value units, in any order. */
    public GaugeComponent zones(double... limits) {
        cuts = limits == null ? new double[0] : limits.clone();
        Arrays.sort(cuts);
        dirty = true;
        return this;
    }

    /** The zones' colours, from the lowest up; a missing one falls back on the theme's. */
    public GaugeComponent zoneColors(int... colors) {
        zoneColors = colors == null ? new int[0] : colors.clone();
        colouredFor = null;
        smoothKey = Long.MIN_VALUE;
        return this;
    }

    /** How far round the arc goes, in degrees: from 90 to 360. It sits centred on the top. 270 by default. */
    public GaugeComponent sweep(int degrees) {
        sweep = Math.max(90, Math.min(360, degrees));
        dirty = true;
        return this;
    }

    /** The width of the arc. By default a quarter of the radius, and at least 3. */
    public GaugeComponent thickness(int thickness) {
        this.thickness = Math.max(0, thickness);
        dirty = true;
        return this;
    }

    /** The line under the value. */
    public GaugeComponent label(String label) {
        this.label = label == null ? "" : label;
        textDirty = true;
        return this;
    }

    /** Follows the value, as in {@code "%"}. */
    public GaugeComponent unit(String unit) {
        this.unit = unit == null ? "" : unit;
        textDirty = true;
        return this;
    }

    /** A tick outside the arc every {@code step} value units; 0, the default, draws none. */
    @Incubating
    public GaugeComponent ticks(double step) {
        tickStep = Double.isFinite(step) && step > 0D ? step : 0D;
        tickLabels.clear();
        dirty = true;
        return this;
    }

    /** Splits each step into {@code n} parts with a shorter tick between; 1 by default, which draws none. */
    @Incubating
    public GaugeComponent minorEvery(int n) {
        minorEvery = Math.max(1, n);
        tickLabels.clear();
        dirty = true;
        return this;
    }

    /** Every {@code n}th step carries its number inside the arc; 2 by default, 0 for no numbers. */
    @Incubating
    public GaugeComponent labelEvery(int n) {
        labelEvery = Math.max(0, n);
        dirty = true;
        return this;
    }

    /** Writes the numbers on the scale; {@link DataLook#number} by default. */
    @Incubating
    public GaugeComponent labelFormat(DoubleFunction<String> format) {
        labelFormat = format == null ? DataLook::number : format;
        tickLabels.clear();
        dirty = true;
        return this;
    }

    /**
     * Draws only a hairline track, the fill, the ticks and shadowed white text, to read over the world. The arc is
     * then always blocky, whatever {@link #smooth}.
     */
    @Incubating
    public GaugeComponent bare(boolean bare) {
        this.bare = bare;
        smoothKey = Long.MIN_VALUE;
        return this;
    }

    /** Writes the value in place of the built-in number. */
    public GaugeComponent valueFormat(DoubleFunction<String> valueFormat) {
        this.valueFormat = valueFormat;
        textDirty = true;
        return this;
    }

    /**
     * Smooth arc, off by default: the arc, its ticks and its line marks are drawn at screen-pixel size with see-through
     * edges, and the end of the filled part blends into the track. A bare gauge keeps its bare inks and shadow. It costs rectangles, about one per screen pixel of edge; past {@value #SMOOTH_BUDGET}
     * times the GUI scale it takes fewer edge levels, then GUI units, then the blocky arc. Worked out again only
     * while the value glides.
     */
    public GaugeComponent smooth(boolean smooth) {
        this.smooth = smooth;
        smoothKey = Long.MIN_VALUE;
        return this;
    }

    int smoothRects() {
        return smoothShown ? layer.rects() : 0;
    }

    public GaugeComponent active(boolean active) {
        super.active(active);
        return this;
    }

    @Override
    public GaugeComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /**
     * Changes the range while the gauge shows, in any order: the arc and the zone band follow at once, the value
     * keeps its units, so the needle moves to where the value sits in the new range.
     */
    public GaugeComponent range(double min, double max) {
        double lo = Math.min(min, max);
        double hi = Math.max(min, max);
        if (lo != this.min || hi != this.max) {
            this.min = lo;
            this.max = hi;
            shown = clamp(shown);
            dirty = true;
            colouredFor = null;
            smoothKey = Long.MIN_VALUE;
        }
        return this;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    /**
     * Puts a mark at a value, in the kind's theme colour; NaN takes it away. {@code slot} is 0 to 7, so a frame that
     * moves a mark allocates nothing. A {@link Mark#LINE} crosses the arc; a {@link Mark#BUG} is a caret on its rim.
     */
    @Incubating
    public GaugeComponent mark(int slot, double value, Mark kind) {
        return mark(slot, value, kind, 0);
    }

    /** {@link #mark(int, double, Mark)} in a colour of your own; 0 takes the theme's. */
    @Incubating
    public GaugeComponent mark(int slot, double value, Mark kind, int argb) {
        if (slot < 0 || slot >= MARK_SLOTS) {
            throw new IllegalArgumentException("mark slot " + slot + " is outside 0.." + (MARK_SLOTS - 1));
        }
        markValue[slot] = value;
        markKind[slot] = kind == null ? Mark.LINE : kind;
        markColor[slot] = argb;
        return this;
    }

    /** The value of a mark slot, NaN when empty; a slot outside 0..7 throws, as on set. */
    @Incubating
    public double mark(int slot) {
        if (slot < 0 || slot >= MARK_SLOTS) {
            throw new IllegalArgumentException("mark slot " + slot + " is outside 0.." + (MARK_SLOTS - 1));
        }
        return markValue[slot];
    }

    /** Sets the value; the arc glides there. */
    public void setValue(double value) {
        if (value != target && !(value != value && target != target)) {
            target = value;
            textDirty = true;
        }
    }

    /** Sets the value with no glide. */
    public void snap(double value) {
        setValue(value);
        shown = Double.isFinite(value) ? clamp(value) : min;
    }

    public double value() {
        return target;
    }

    double shownValue() {
        return shown;
    }

    /** The index of the zone a value is in, from 0. */
    public int zoneOf(double value) {
        int zone = 0;
        while (zone < cuts.length && value >= cuts[zone]) {
            zone++;
        }
        return zone;
    }

    /** The colour the arc has at this value in a theme. */
    public int colorFor(Theme theme, double value) {
        return zoneInk(theme.palette(), zoneOf(value));
    }

    Box discBox() {
        refresh();
        return new Box("disc", discX, discY, side, side);
    }

    boolean bandShows() {
        refresh();
        return band;
    }

    boolean valueShows() {
        refresh();
        return showValue;
    }

    boolean labelShows() {
        refresh();
        return showLabel;
    }

    double needle() {
        return fractionOf(shown);
    }

    double angleOf(double value) {
        return sweep * (fractionOf(value) - 0.5D);
    }

    private double clamp(double value) {
        return Math.max(min, Math.min(max, value));
    }

    private double fractionOf(double value) {
        return max > min ? (clamp(value) - min) / (max - min) : 0D;
    }

    private void refresh() {
        int gen = TextMeasure.fontGeneration();
        if (dirty || laidW != w || laidH != h || laidGen != gen) {
            dirty = false;
            laidW = w;
            laidH = h;
            laidGen = gen;
            layout();
            buildCells();
            colouredFor = null;
            textDirty = true;
            smoothKey = Long.MIN_VALUE;
        }
        if (textDirty) {
            textDirty = false;
            buildText();
        }
    }

    private void layout() {
        double down = sweep >= 180 ? Math.sin(Math.toRadians((sweep - 180) / 2D)) : 0D;
        boolean under = !label.isEmpty() && sweep <= 200;
        int roomH = under ? h - LINE_PITCH : h;
        int byHeight = (int) Math.floor(roomH / (1D + down));
        int byWidth = w / 2;
        radius = Math.max(0, Math.min(byHeight, byWidth));
        side = 2 * radius;
        int used = (int) Math.ceil(radius * (1D + down));
        discX = x + (w - side) / 2;
        discY = y + Math.max(0, (roomH - used) / 2);
        band = radius >= MIN_R_FOR_BAND;
        tickRoom = tickStep > 0D ? TICK_LONG + 1 : 0;
        rim = Math.max(0, radius - tickRoom);
        int bandRoom = band ? BAND_W + BAND_GAP : 0;
        int ring = thickness > 0 ? thickness : Math.max(3, (rim - bandRoom) / 4);
        inner = Math.max(0, rim - bandRoom - ring);
        labelsShow = labelsFit();
    }

    private void buildCells() {
        int need = side * side;
        if (cells.length != need) {
            cells = new int[need];
        }
        double mid = side / 2D;
        int arcFrom = band ? BAND_W + BAND_GAP : 0;
        double span = sweep / 360D;
        double start = 1D - span / 2D;
        for (int row = 0; row < side; row++) {
            double dy = row + 0.5D - mid;
            int k = PixelArt.fromMiddle(row, side);
            int out = PixelArt.span(rim, k);
            int bandIn = PixelArt.span(rim, k, BAND_W);
            int arcOut = PixelArt.span(rim, k, arcFrom);
            int hole = PixelArt.span(inner, k);
            for (int col = 0; col < side; col++) {
                int i = PixelArt.fromMiddle(col, side);
                int cell = -1;
                if (i < out && i >= hole) {
                    double dx = col + 0.5D - mid;
                    double turn = DataLook.turnOf(dx, dy) - start;
                    if (turn < -1e-9D) {
                        turn += 1D;
                    }
                    if (turn > 1D - 1e-9D) {
                        turn = 0D;
                    }
                    if (turn <= span + 1e-9D) {
                        double along = Math.min(1D, Math.max(0D, turn / span));
                        int bucket = Math.min(BUCKETS - 1, (int) (along * BUCKETS));
                        if (i < arcOut) {
                            cell = bucket;
                        } else if (band && i >= bandIn && !onCut(dx, dy, start, span)) {
                            cell = BUCKETS + bucket;
                        }
                    }
                }
                cells[row * side + col] = cell;
            }
        }
    }

    private boolean onCut(double dx, double dy, double start, double span) {
        for (int i = 0; i < cuts.length; i++) {
            if (cuts[i] <= min || cuts[i] >= max) {
                continue;
            }
            if (PixelArt.onRay(start + span * fractionOf(cuts[i]), dx, dy)) {
                return true;
            }
        }
        return false;
    }

    private double unit() {
        return tickStep / minorEvery;
    }

    private boolean labelsFit() {
        if (tickStep <= 0D || labelEvery <= 0 || inner < MIN_R_FOR_LABELS || max <= min) {
            return false;
        }
        double u = unit();
        long top = Ticks.last(max, u);
        long first = Ticks.first(min, u);
        if ((double) top - first > MAX_TICKS) {
            return false;
        }
        Draw measure = TextMeasure.draw();
        int widest = 0;
        for (long t = first; t <= top; t++) {
            if (isLabelled(t)) {
                widest = Math.max(widest, measure.width(tickLabels.label(t, t * u, labelFormat)));
            }
        }
        double gap = (inner - 4D) * Math.toRadians(sweep) * labelEvery * tickStep / (max - min);
        return widest > 0 && gap >= widest + 2;
    }

    private boolean isLabelled(long unit) {
        return Ticks.every(unit, minorEvery) && Ticks.every(Math.floorDiv(unit, (long) minorEvery), labelEvery);
    }

    private void buildText() {
        Draw measure = TextMeasure.draw();
        valueText = Double.isFinite(target) ? (valueFormat != null ? valueFormat.apply(target) : DataLook.number(target)) + unit : "-";
        boolean under = sweep <= 200;
        int middleRoom = inner * 2 - 2 * CENTER_PAD;
        tip = null;
        showValue = false;
        showLabel = false;
        if (under) {
            int room = Math.min(w, chord(inner, LINE_PITCH));
            showValue = inner >= LINE_PITCH && room >= 8;
            fitValue = measure.ellipsize(valueText, room);
            fitLabel = measure.ellipsize(label, w);
            showLabel = !label.isEmpty() && h >= LINE_PITCH + side / 2;
            textY = discY + radius - LINE_PITCH + 1;
        } else {
            boolean two = !label.isEmpty() && inner >= 13;
            int room = two ? chord(inner, LINE_PITCH) : middleRoom;
            showValue = inner >= 7 && room >= 8;
            showLabel = two && showValue;
            fitValue = measure.ellipsize(valueText, room);
            fitLabel = measure.ellipsize(label, chord(inner, LINE_PITCH));
            textY = two ? discY + radius - LINE_PITCH + 1 : discY + radius - 4;
        }
    }

    private static int chord(int circle, int atDistance) {
        double half = Math.sqrt(Math.max(0D, (double) circle * circle - (double) atDistance * atDistance));
        return Math.max(0, (int) Math.floor(2D * half) - 2 * CENTER_PAD);
    }

    private int zoneInk(Palette p, int zone) {
        if (zone < zoneColors.length) {
            return DataLook.opaque(zoneColors[zone]);
        }
        int count = cuts.length + 1;
        int color;
        if (count == 1) {
            color = p.primary();
        } else if (count == 2) {
            color = zone == 0 ? p.good() : p.bad();
        } else if (zone == 0) {
            color = p.good();
        } else if (zone >= count - 1) {
            color = p.bad();
        } else {
            color = p.warn();
        }
        return Ink.readable(p, color, DataLook.back(p), Ink.MARK);
    }

    private void step() {
        if (!Double.isFinite(target)) {
            shown = min;
            lastStep = Redraw.quietClock();
            firstFrame = false;
            return;
        }
        double goal = clamp(target);
        long now = Redraw.quietClock();
        if (firstFrame || reducedMotion()) {
            shown = goal;
        } else if (shown != goal) {
            long elapsed = lastStep == Long.MIN_VALUE ? 0L : Math.max(0L, now - lastStep);
            shown += (goal - shown) * (1D - Math.exp(-elapsed / GLIDE_MS));
            if (Math.abs(goal - shown) < (max - min) / 720D) {
                shown = goal;
            }
        }
        if (shown != goal) {
            Redraw.ask();
        }
        lastStep = now;
        firstFrame = false;
    }

    private void paintInks(Palette p) {
        double at = Double.isFinite(target) ? fractionOf(shown) : -1D;
        if (colouredFor == p && colouredActive == active() && colouredAt == at) {
            return;
        }
        boolean newColours = colouredFor != p || colouredActive != active() || zoneInks.length != cuts.length + 1;
        colouredFor = p;
        colouredActive = active();
        colouredAt = at;
        if (newColours) {
            if (zoneInks.length != cuts.length + 1) {
                zoneInks = new int[cuts.length + 1];
            }
            for (int i = 0; i < zoneInks.length; i++) {
                int ink = zoneInk(p, i);
                zoneInks[i] = active() ? ink : DataLook.faded(p, ink);
            }
            trackInk = DataLook.wash(p);
        }
        int zone = Double.isFinite(target) ? zoneOf(shown) : 0;
        int fill = zoneInks[Math.min(zone, zoneInks.length - 1)];
        int filled = (int) Math.round(Math.max(0D, at) * BUCKETS);
        for (int i = 0; i < BUCKETS; i++) {
            colours[i] = i < filled ? fill : trackInk;
        }
        if (newColours) {
            for (int i = 0; i < BUCKETS; i++) {
                double value = min + (i + 0.5D) / BUCKETS * (max - min);
                colours[BUCKETS + i] = zoneInks[Math.min(zoneOf(value), zoneInks.length - 1)];
            }
        }
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        refresh();
        step();
        if (side <= 0) {
            return;
        }
        Palette p = t.palette();
        paintInks(p);
        detailsInLayer = false;
        if (bare) {
            bareInk = Ink.bare(d, p, active());
            bareShadow = Ink.bareShadow(d, p);
            bareOnFace = d.onFace();
        }
        if ((bare ? smooth : smooth || t.frame().smooth()) && buildSmooth(Smooth.scale(d), p)) {
            layer.emit(d, discX, discY);
            detailsInLayer = layerSub > 1;
        } else {
            smoothShown = false;
            if (bare) {
                drawRings(d, p);
            } else {
                DataLook.cells(d, discX, discY, side, cells, colours);
            }
        }
        if (tickStep > 0D) {
            drawTicks(d, p);
        }
        for (int i = 0; i < MARK_SLOTS; i++) {
            double v = markValue[i];
            if (v >= min && v <= max && markKind[i] != null) {
                drawMark(d, p, i);
            }
        }
        int middle = discX + radius;
        boolean on = active();
        if (showValue) {
            int ink = bare ? Ink.bare(d, p, on) : on ? Ink.on(p, DataLook.back(p)) : p.disabledText();
            text(d, p, fitValue, middle - d.width(fitValue) / 2, textY, ink);
        }
        if (showLabel) {
            int soft = bare ? Ink.bare(d, p, on) : on ? Ink.soft(p, DataLook.back(p)) : p.disabledText();
            text(d, p, fitLabel, middle - d.width(fitLabel) / 2, textY + LINE_PITCH, soft);
        }
    }

    private void text(Draw d, Palette p, String s, int x, int y, int ink) {
        int shadow = bare ? Ink.bareShadow(d, p) : 0;
        if (shadow != 0) {
            d.text(s, x + 1, y + 1, shadow);
        }
        d.text(s, x, y, ink);
    }

    private void drawRings(Draw d, Palette p) {
        int cx = discX + radius;
        int cy = discY + radius;
        double from = -sweep / 2D;
        int arcFrom = band ? BAND_W + BAND_GAP : 0;
        int arcOut = rim - arcFrom;
        int thick = arcOut - inner;
        if (thick > 0) {
            int hair = bare ? Ink.bare(d, p, active()) : p.disabledText();
            int shadow = Ink.bareShadow(d, p);
            if (shadow != 0) {
                d.ring(cx + 1, cy + 1, arcOut, 1, from, sweep, shadow);
            }
            d.ring(cx, cy, arcOut, 1, from, sweep, hair);
            if (colouredAt > 0D) {
                int zone = zoneOf(shown);
                d.ring(cx, cy, arcOut, thick, from, sweep * colouredAt, zoneInks[Math.min(zone, zoneInks.length - 1)]);
            }
        }
        if (band) {
            double gap = Math.toDegrees(1D / Math.max(1D, rim - BAND_W / 2D));
            for (int z = 0; z < zoneInks.length; z++) {
                double lo = z == 0 ? 0D : fractionOf(cuts[z - 1]);
                double hi = z == cuts.length ? 1D : fractionOf(cuts[z]);
                double start = lo * sweep + (z > 0 && cuts[z - 1] > min && cuts[z - 1] < max ? gap / 2D : 0D);
                double end = hi * sweep - (z < cuts.length && cuts[z] > min && cuts[z] < max ? gap / 2D : 0D);
                if (end > start) {
                    d.ring(cx, cy, rim, BAND_W, from + start, end - start, zoneInks[z]);
                }
            }
        }
    }

    private void radial(Draw d, Palette p, double fraction, double from, double to, int ink) {
        if (detailsInLayer) {
            return;
        }
        double angle = Math.toRadians(sweep * (fraction - 0.5D));
        double sx = Math.sin(angle);
        double sy = -Math.cos(angle);
        double cx = discX + radius - 0.5D;
        double cy = discY + radius - 0.5D;
        DataLook.tick(d, cx, cy, sx, sy, from, to, ink, bare ? Ink.bareShadow(d, p) : 0);
    }

    private void drawTicks(Draw d, Palette p) {
        double u = unit();
        long top = Ticks.last(max, u);
        long first = Ticks.first(min, u);
        if (max <= min || (double) top - first > MAX_TICKS) {
            return;
        }
        boolean on = active();
        int ink = bare ? Ink.bare(d, p, on) : on ? Ink.soft(p, DataLook.back(p)) : p.disabledText();
        int middle = discX + radius;
        int n = 0;
        if (showValue) {
            box(n++, middle - d.width(fitValue) / 2, textY, d.width(fitValue));
        }
        if (showLabel) {
            box(n++, middle - d.width(fitLabel) / 2, textY + LINE_PITCH, d.width(fitLabel));
        }
        long lastLabelled = first - 1;
        long firstLabelled = top + 1;
        for (long t = first; t <= top; t++) {
            if (isLabelled(t)) {
                firstLabelled = Math.min(firstLabelled, t);
                lastLabelled = t;
            }
        }
        boolean pair = sweep <= 200 && firstLabelled < lastLabelled;
        int textBoxes = n;
        int mode = 0;
        if (pair && labelsShow) {
            boolean inside = true;
            boolean under = true;
            for (int end = 0; end < 2; end++) {
                long t = end == 0 ? firstLabelled : lastLabelled;
                String s = tickLabels.label(t, t * u, labelFormat);
                int in = n;
                int foot = n + 1;
                labelBox(d, s, t, false, in);
                labelBox(d, s, t, true, foot);
                inside &= free(in, textBoxes);
                int f = 4 * foot;
                under &= boxes[f] >= x && boxes[f + 2] <= x + w && boxes[f + 3] <= y + h && free(foot, textBoxes);
            }
            mode = inside ? 0 : under ? 1 : 2;
        }
        for (long t = first; t <= top; t++) {
            boolean labelled = isLabelled(t);
            radial(d, p, fractionOf(t * u), radius - tickLen(t), radius - 1D, ink);
            if (labelled && labelsShow) {
                boolean end = pair && (t == firstLabelled || t == lastLabelled);
                if (end && mode == 2) {
                    continue;
                }
                String s = tickLabels.label(t, t * u, labelFormat);
                labelBox(d, s, t, end && mode == 1, n);
                if (free(n, n)) {
                    text(d, p, s, boxes[4 * n], boxes[4 * n + 1], ink);
                    n++;
                }
            }
        }
    }

    private void labelBox(Draw d, String s, long t, boolean underFoot, int slot) {
        double fraction = fractionOf(t * unit());
        double angle = Math.toRadians(sweep * (fraction - 0.5D));
        double sx = Math.sin(angle);
        double sy = -Math.cos(angle);
        int w = d.width(s);
        double cx = discX + radius - 0.5D;
        double cy = discY + radius - 0.5D;
        if (underFoot) {
            double foot = (inner + rim) / 2D;
            box(slot, (int) Math.round(cx + sx * foot - w / 2D), (int) Math.round(cy + sy * foot) + 3, w);
            return;
        }
        double reach = inner - 3D - (Math.abs(sx) * w / 2D + Math.abs(sy) * 4D);
        box(slot, (int) Math.round(cx + sx * reach - w / 2D), (int) Math.round(cy + sy * reach - 4D), w);
    }

    private void box(int slot, int bx, int by, int bw) {
        int o = 4 * slot;
        boxes[o] = bx;
        boxes[o + 1] = by;
        boxes[o + 2] = bx + bw;
        boxes[o + 3] = by + LABEL_H;
    }

    private boolean free(int slot, int n) {
        int a = 4 * slot;
        for (int i = 0; i < n; i++) {
            int o = 4 * i;
            if (boxes[a] < boxes[o + 2] && boxes[o] < boxes[a + 2] && boxes[a + 1] < boxes[o + 3]
                    && boxes[o + 1] < boxes[a + 3]) {
                return false;
            }
        }
        return true;
    }

    private void drawMark(Draw d, Palette p, int i) {
        boolean line = markKind[i] == Mark.LINE;
        int own = markColor[i];
        int ink = !active() ? p.disabledText() : own != 0 ? own : line ? p.warn() : p.accent();
        double fraction = fractionOf(markValue[i]);
        if (line) {
            radial(d, p, fraction, Math.max(0, inner - 1), rim - (band ? BAND_W + BAND_GAP : 0), ink);
            return;
        }
        double angle = Math.toRadians(sweep * (fraction - 0.5D));
        double sx = Math.sin(angle);
        double sy = -Math.cos(angle);
        double cx = discX + radius - 0.5D;
        double cy = discY + radius - 0.5D;
        int shadow = bare ? Ink.bareShadow(d, p) : 0;
        for (int pass = shadow != 0 ? 0 : 1; pass < 2; pass++) {
            int shift = pass == 0 ? 1 : 0;
            int colour = pass == 0 ? shadow : ink;
            for (int k = 0; k < 3; k++) {
                double at = radius - 1D - k;
                for (int j = -(2 - k); j <= 2 - k; j++) {
                    int px = (int) Math.round(cx + sx * at + Math.cos(angle) * j) + shift;
                    int py = (int) Math.round(cy + sy * at + Math.sin(angle) * j) + shift;
                    d.fill(px, py, px + 1, py + 1, colour);
                }
            }
        }
    }

    private int tickLen(long t) {
        return isLabelled(t) ? TICK_LONG : minorEvery > 1 && Ticks.every(t, minorEvery) ? TICK_STEP : TICK;
    }

    private void stampDetails(int sub, int arcOuter) {
        Palette p = colouredFor;
        boolean on = active();
        int tw = Math.max(1, Math.round(sub * 0.5F));
        double hw = tw / 2D;
        double c = side * sub / 2D;
        if (tickStep > 0D && max > min) {
            double u = unit();
            long top = Ticks.last(max, u);
            long first = Ticks.first(min, u);
            if ((double) top - first <= MAX_TICKS) {
                for (long t = first; t <= top; t++) {
                    capsuleAt(fractionOf(t * u), (radius - tickLen(t)) * sub + hw, radius * sub - hw, c, hw);
                }
                layer.stamp(bare ? bareInk : on ? Ink.soft(p, DataLook.back(p)) : p.disabledText());
            }
        }
        for (int i = 0; i < MARK_SLOTS; i++) {
            double v = markValue[i];
            if (v >= min && v <= max && markKind[i] == Mark.LINE) {
                int own = markColor[i];
                capsuleAt(fractionOf(v), (inner - 1) * sub + hw, arcOuter * sub - hw, c, hw);
                layer.stamp(!on ? p.disabledText() : own != 0 ? own : p.warn());
            }
        }
    }

    private void capsuleAt(double fraction, double from, double to, double c, double hw) {
        double angle = Math.toRadians(sweep * (fraction - 0.5D));
        double sx = Math.sin(angle);
        double sy = -Math.cos(angle);
        layer.capsule(c + sx * from, c + sy * from, c + sx * to, c + sy * to, layer.levels() == 1 ? hw : Math.max(0.5D, hw - 0.5D));
    }

    private long detailsKey() {
        long k = (Double.doubleToLongBits(tickStep) * 31L + minorEvery) * 31L + labelEvery;
        k = (k * 31L + Double.doubleToLongBits(min)) * 31L + Double.doubleToLongBits(max);
        k = k * 31L + Double.doubleToLongBits(sweep);
        for (int i = 0; i < MARK_SLOTS; i++) {
            k = (k * 31L + Double.doubleToLongBits(markValue[i])) * 31L + markColor[i];
            k = k * 31L + (markKind[i] == Mark.LINE ? 1 : 0);
        }
        return k;
    }

    private boolean buildSmooth(int gs, Palette p) {
        long key = ((((long) side * 31L + gs) * 31L + Double.doubleToLongBits(colouredAt)) * 31L
                + System.identityHashCode(p)) * 31L + (active() ? 1 : 0) + 7L * radius + 13L * inner + 17L * rim;
        key = key * 31L + detailsKey();
        if (bare) {
            key = ((key * 31L + bareInk) * 31L + bareShadow) * 31L + (bareOnFace ? 2 : 1);
        }
        if (key == smoothKey) {
            return smoothShown;
        }
        smoothKey = key;
        int[] ladder = Smooth.ladder(gs);
        smoothShown = false;
        for (int step = 0; step < ladder.length; step += 2) {
            int sub = ladder[step];
            if ((long) side * sub * side * sub > Smooth.MAX_CELLS) {
                continue;
            }
            paintSmooth(sub, ladder[step + 1]);
            int budget = SMOOTH_BUDGET * Smooth.scaleOf(gs) * (bare && bareShadow != 0 ? 2 : 1);
            if (layer.rects() <= budget) {
                layerSub = sub;
                smoothShown = true;
                return true;
            }
        }
        return false;
    }

    private static float clamp01(double v) {
        return v <= 0D ? 0F : v >= 1D ? 1F : (float) v;
    }

    private void paintSmooth(int sub, int levels) {
        int fs = side * sub;
        layer.begin(fs, fs, sub, levels);
        double px = 1D / sub;
        double mid = side / 2D;
        int arcOuter = band ? rim - BAND_W - BAND_GAP : rim;
        double span = sweep / 360D;
        double start = 1D - span / 2D;
        double at = colouredAt;
        int zone = Double.isFinite(target) ? zoneOf(shown) : 0;
        int fill = zoneInks[Math.min(zone, zoneInks.length - 1)];
        int marks = 0;
        if (cutSines.length < cuts.length) {
            cutSines = new double[cuts.length];
            cutCosines = new double[cuts.length];
        }
        double[] sines = cutSines;
        double[] cosines = cutCosines;
        for (int i = 0; i < cuts.length; i++) {
            if (cuts[i] <= min || cuts[i] >= max) {
                continue;
            }
            double angle = 2D * Math.PI * (start + span * fractionOf(cuts[i]));
            sines[marks] = Math.sin(angle);
            cosines[marks++] = Math.cos(angle);
        }
        for (int fy = 0; fy < fs; fy++) {
            double dy = (fy + 0.5D) * px - mid;
            for (int fx = 0; fx < fs; fx++) {
                double dx = (fx + 0.5D) * px - mid;
                double r = Math.sqrt(dx * dx + dy * dy);
                if (r < inner - px || r > rim + px) {
                    continue;
                }
                double turn = DataLook.turnOf(dx, dy) - start;
                if (turn < 0D) {
                    turn += 1D;
                }
                double round = 2D * Math.PI * r;
                float angular;
                if (turn <= span) {
                    angular = clamp01(Math.min(turn, span - turn) * round / px + 0.5D);
                } else {
                    angular = clamp01(0.5D - Math.min(turn - span, 1D - turn) * round / px);
                }
                if (angular <= 0F) {
                    continue;
                }
                double along = Math.max(0D, Math.min(1D, turn <= span ? turn / span : (turn - span < 1D - turn ? 1D : 0D)));
                float arc = clamp01((r - inner) / px + 0.5D) * clamp01((arcOuter - r) / px + 0.5D) * angular;
                int ink = 0;
                if (arc > 0F) {
                    float filled = at < 0D ? 0F : layer.quantize(clamp01((at - along) * span * round / px + 0.5D));
                    if (bare) {
                        float hair = clamp01((r - (arcOuter - 1)) / px + 0.5D);
                        ink = layer.tint(Smooth.lerp(bareInk, fill, filled), arc * Math.max(filled, hair));
                    } else {
                        ink = layer.tint(Smooth.lerp(trackInk, fill, filled), arc);
                    }
                } else if (band) {
                    float ring = clamp01((r - (rim - BAND_W)) / px + 0.5D) * clamp01((rim - r) / px + 0.5D) * angular;
                    if (ring > 0F) {
                        for (int i = 0; i < marks; i++) {
                            double ahead = sines[i] * dx - cosines[i] * dy;
                            double across = cosines[i] * dx + sines[i] * dy;
                            if (ahead > 0D) {
                                ring *= clamp01((Math.abs(across) - SEPARATOR) / px + 0.5D);
                            }
                        }
                        double value = min + along * (max - min);
                        ink = layer.tint(zoneInks[Math.min(zoneOf(value), zoneInks.length - 1)], ring);
                    }
                }
                if (ink != 0) {
                    layer.set(fx, fy, ink);
                }
            }
        }
        if (sub > 1) {
            stampDetails(sub, arcOuter);
        }
        if (bare && bareShadow != 0) {
            layer.shadowUnder(sub, bareShadow);
        }
        layer.merge();
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        List<String> own = super.tooltipAt(mx, my);
        if (own != null && !own.isEmpty()) {
            return own;
        }
        if (!visible() || !active() || !isOver(mx, my)) {
            return own;
        }
        refresh();
        boolean told = showValue && fitValue.equals(valueText) && (label.isEmpty() || (showLabel && fitLabel.equals(label)));
        if (told) {
            return own;
        }
        if (tip == null) {
            tip = List.of(label.isEmpty() ? valueText : label + ": " + valueText);
        }
        return tip;
    }
}
