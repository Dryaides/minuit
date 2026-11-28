package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.Arrays;
import java.util.function.DoubleFunction;

/**
 * A round radar or a compass rose: a face with dashed range rings, a ring of ticks and cardinal letters that turns
 * with {@link #heading(double)}, an optional needle, and up to {@link #BLIP_SLOTS} blips placed by bearing and range.
 * Used as a mob radar, a boat's sonar or a treasure compass.
 *
 * <pre>{@code
 * RadarComponent radar = add(new RadarComponent(at(new Box("radar", 10, 10, 64, 64))).rings(2));
 * radar.heading(player.getYRot());                       // each tick: the top of the face is straight ahead
 * radar.blip(0, bearingTo(mob), distance / 32D, Mark.LINE, 0); // range 0 is the middle, 1 the rim
 * radar.needle(bearingToHome);                           // a treasure compass
 * }</pre>
 *
 * <p>Bearings are degrees clockwise from north, as a compass reads them; {@code heading} is the bearing of the top
 * of the face, so a blip at bearing 90 sits right of the middle at heading 0 and left of it at heading 180. A blip
 * past range 1 is pinned to the rim. Blips live in fixed slots and a NaN bearing or range takes one away, so a
 * frame that moves them allocates nothing. The face is a disc in the theme's well, or only rings, ticks and
 * shadowed text with {@link #bare(boolean)}, to read over the world. Smallest useful size is 32 by 32; the face is
 * the largest circle that fits the box. It only shows: no focus, no keys.
 */
@Incubating
public class RadarComponent extends BaseComponent {
    /** Slots for {@link #blip}: 0 to 31. */
    @Incubating
    public static final int BLIP_SLOTS = 32;

    private static final int RIM_MARGIN = 2;
    private static final int DASH_ON = 2;
    private static final int DASH_OFF = 2;
    private static final int LETTERS_FROM_RADIUS = 20;
    private static final String[] CARDINAL = {"N", "E", "S", "W"};

    private double heading;
    private double needle = Double.NaN;
    private int rings = 2;
    private double tickStep = 30D;
    private int labelEvery = 3;
    private boolean cardinals = true;
    private boolean bare;
    private DoubleFunction<String> labelFormat = RadarComponent::compassLabel;
    private final Ticks ticks = new Ticks();
    private final double[] bearing = new double[BLIP_SLOTS];
    private final double[] range = new double[BLIP_SLOTS];
    private final Mark[] kind = new Mark[BLIP_SLOTS];
    private final IconArt[] icon = new IconArt[BLIP_SLOTS];
    private final int[] argb = new int[BLIP_SLOTS];

    @Incubating
    public RadarComponent(Box box) {
        super(box);
        Arrays.fill(this.bearing, Double.NaN);
    }

    /** The bearing of the top of the face, in degrees; a heading of 0 puts north up. */
    @Incubating
    public RadarComponent heading(double degrees) {
        this.heading = Double.isFinite(degrees) ? degrees : 0D;
        return this;
    }

    @Incubating
    public double heading() {
        return this.heading;
    }

    /** A needle from the middle to the rim at a bearing, in the accent colour; NaN takes it away. */
    @Incubating
    public RadarComponent needle(double bearingDegrees) {
        this.needle = Double.isFinite(bearingDegrees) ? bearingDegrees : Double.NaN;
        return this;
    }

    /** Dashed rings between the middle and the rim, evenly spaced; 2 by default, 0 for none. */
    @Incubating
    public RadarComponent rings(int n) {
        this.rings = Math.max(0, Math.min(8, n));
        return this;
    }

    /** Degrees between two ticks on the rim; 30 by default, 0 for no ticks. */
    @Incubating
    public RadarComponent ticks(double stepDegrees) {
        this.tickStep = Double.isFinite(stepDegrees) && stepDegrees > 0D ? stepDegrees : 0D;
        this.ticks.clear();
        return this;
    }

    /** Every {@code n}th tick carries its letter or number; 3 by default (every 90 degrees at the default step), 0 for none. */
    @Incubating
    public RadarComponent labelEvery(int n) {
        this.labelEvery = Math.max(0, n);
        return this;
    }

    /** Writes the label of a tick from its bearing; N, E, S, W at the quarters and degrees elsewhere by default. */
    @Incubating
    public RadarComponent labelFormat(DoubleFunction<String> format) {
        this.labelFormat = format == null ? RadarComponent::compassLabel : format;
        this.ticks.clear();
        return this;
    }

    /** Labels on the face; on by default. A face with a radius under 20 px drops them whatever this says. */
    @Incubating
    public RadarComponent cardinals(boolean on) {
        this.cardinals = on;
        return this;
    }

    /** Drops the disc and the frame; rings, ticks and text are white with the palette's shadow. */
    @Incubating
    public RadarComponent bare(boolean bare) {
        this.bare = bare;
        return this;
    }

    /**
     * Puts a blip at a bearing in degrees and a range from 0 (the middle) to 1 (the rim); a bigger range is pinned to
     * the rim. {@code kind} {@link Mark#LINE} is a hollow square in the theme's warn colour and {@link Mark#BUG} a
     * filled cross in the accent; {@code argb} 0 takes the theme's colour. A NaN bearing or range takes the blip away.
     */
    @Incubating
    public RadarComponent blip(int slot, double bearingDegrees, double range, Mark kind, int argb) {
        return put(slot, bearingDegrees, range, kind == null ? Mark.LINE : kind, null, argb);
    }

    /** The same drawn as an icon centred on its place, tinted by {@code argb} (0 takes the theme's accent). */
    @Incubating
    public RadarComponent blip(int slot, double bearingDegrees, double range, IconArt icon, int argb) {
        return put(slot, bearingDegrees, range, Mark.BUG, icon, argb);
    }

    /** Takes a blip away. */
    @Incubating
    public RadarComponent clearBlip(int slot) {
        return put(slot, Double.NaN, 0D, Mark.LINE, null, 0);
    }

    private RadarComponent put(int slot, double b, double r, Mark k, IconArt art, int color) {
        if (slot < 0 || slot >= BLIP_SLOTS) {
            throw new IllegalArgumentException("blip slot " + slot + " is outside 0.." + (BLIP_SLOTS - 1));
        }
        boolean gone = Double.isNaN(b) || Double.isNaN(r);
        this.bearing[slot] = gone ? Double.NaN : b;
        this.range[slot] = gone ? 0D : Math.max(0D, r);
        this.kind[slot] = k;
        this.icon[slot] = art;
        this.argb[slot] = color;
        return this;
    }

    static String compassLabel(double bearing) {
        double b = Ticks.wrapped(bearing, 360D);
        int quarter = (int) Math.round(b / 90D);
        if (Math.abs(b - quarter * 90D) < 1e-6D) {
            return CARDINAL[quarter & 3];
        }
        return DataLook.number(b);
    }

    private static double sin(double bearingDeg, double heading) {
        return Math.sin(Math.toRadians(bearingDeg - heading));
    }

    private static double cos(double bearingDeg, double heading) {
        return Math.cos(Math.toRadians(bearingDeg - heading));
    }

    private void line(Draw d, Palette p, int x0, int y0, int x1, int y1, int ink) {
        int shadow = this.bare ? Ink.bareShadow(d, p) : 0;
        if (shadow != 0) {
            d.line(x0 + 1, y0 + 1, x1 + 1, y1 + 1, 1, shadow);
        }
        d.line(x0, y0, x1, y1, 1, ink);
    }

    private void text(Draw d, Palette p, String s, int x, int y, int ink) {
        int shadow = this.bare ? Ink.bareShadow(d, p) : 0;
        if (shadow != 0) {
            d.text(s, x + 1, y + 1, shadow);
        }
        d.text(s, x, y, ink);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        int side = Math.min(this.w, this.h);
        int rim = side / 2 - 1;
        if (rim < 8) {
            return;
        }
        Palette p = theme.palette();
        boolean on = active();
        int cx = this.x + this.w / 2;
        int cy = this.y + this.h / 2;
        int soft = this.bare ? Ink.bare(d, p, on) : on ? Ink.soft(p, p.well()) : p.disabledText();
        int reach = rim - RIM_MARGIN;

        if (!this.bare) {
            d.ring(cx, cy, rim, rim, 0D, 360D, p.well());
            d.ring(cx, cy, rim, 1, 0D, 360D, on ? p.wellEdge() : p.disabled());
        } else {
            int shadow = Ink.bareShadow(d, p);
            if (shadow != 0) {
                d.ring(cx + 1, cy + 1, rim, 1, 0D, 360D, shadow);
            }
            d.ring(cx, cy, rim, 1, 0D, 360D, soft);
        }
        for (int k = 1; k <= this.rings; k++) {
            int r = Math.round(reach * (float) k / (this.rings + 1));
            if (r >= 2) {
                d.ringDashed(cx, cy, r, 1, 0D, 360D, DASH_ON, DASH_OFF, soft);
            }
        }
        drawTicks(d, p, cx, cy, rim, soft);
        if (!Double.isNaN(this.needle)) {
            int ink = on ? p.accent() : p.disabledText();
            line(d, p, cx, cy, cx + (int) Math.round(reach * sin(this.needle, this.heading)),
                    cy - (int) Math.round(reach * cos(this.needle, this.heading)), ink);
        }
        for (int i = 0; i < BLIP_SLOTS; i++) {
            if (!Double.isNaN(this.bearing[i])) {
                drawBlip(d, p, i, cx, cy, reach, on);
            }
        }
        d.fill(cx - 1, cy, cx + 2, cy + 1, soft);
        d.fill(cx, cy - 1, cx + 1, cy + 2, soft);
    }

    private void drawTicks(Draw d, Palette p, int cx, int cy, int rim, int soft) {
        if (this.tickStep <= 0D) {
            return;
        }
        boolean letters = this.cardinals && this.labelEvery > 0 && rim >= LETTERS_FROM_RADIUS;
        long last = Ticks.last(359.999D, this.tickStep);
        if (last > 360) {
            return;
        }
        for (long t = 0; t <= last; t++) {
            double b = t * this.tickStep;
            boolean big = Ticks.every(t, this.labelEvery);
            int len = big ? 3 : 2;
            double s = sin(b, this.heading);
            double c = cos(b, this.heading);
            DataLook.tick(d, cx, cy, s, -c, rim - 1 - len, rim - 1, soft, this.bare ? Ink.bareShadow(d, p) : 0);
            if (big && letters) {
                String label = this.ticks.label(t, b, this.labelFormat);
                double at = rim - 8D;
                int lx = cx + (int) Math.round(at * s) - d.width(label) / 2;
                int ly = cy - (int) Math.round(at * c) - 3;
                text(d, p, label, lx, ly, soft);
            }
        }
    }

    private void drawBlip(Draw d, Palette p, int i, int cx, int cy, int reach, boolean on) {
        double r = Math.min(1D, this.range[i]) * reach;
        int px = cx + (int) Math.round(r * sin(this.bearing[i], this.heading));
        int py = cy - (int) Math.round(r * cos(this.bearing[i], this.heading));
        boolean line = this.kind[i] == Mark.LINE && this.icon[i] == null;
        int own = this.argb[i];
        int ink = !on ? p.disabledText() : own != 0 ? own : line ? p.warn() : p.accent();
        if (this.icon[i] != null) {
            IconArt art = this.icon[i];
            d.icon(art, px - art.width() / 2, py - art.height() / 2, ink);
        } else if (line) {
            d.fill(px - 1, py - 1, px + 2, py, ink);
            d.fill(px - 1, py + 1, px + 2, py + 2, ink);
            d.fill(px - 1, py, px, py + 1, ink);
            d.fill(px + 1, py, px + 2, py + 1, ink);
        } else {
            d.fill(px - 1, py, px + 2, py + 1, ink);
            d.fill(px, py - 1, px + 1, py + 2, ink);
        }
    }
}
