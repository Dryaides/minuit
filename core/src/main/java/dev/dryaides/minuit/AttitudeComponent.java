package dev.dryaides.minuit;

/**
 * An attitude indicator (artificial horizon) for a flight or ship HUD: sky over ground, split by the horizon,
 * which moves with pitch and turns with roll, a pitch ladder every 10 degrees, and a fixed craft mark in the middle.
 *
 * <pre>{@code
 * AttitudeComponent horizon = add(new AttitudeComponent(at(new Box("attitude", 10, 10, 64, 64))));
 * horizon.attitude(pitchDegrees, rollDegrees); // each frame, nose up and right wing down are positive
 * }</pre>
 *
 * <p>The view is the box; {@link #pitchRange} is the pitch from the middle to the top edge. It only shows. Past 90
 * degrees of pitch the craft is upside down: the horizon shows the pitch folded back with the roll turned half round.
 */
@Incubating
public class AttitudeComponent extends BaseComponent {

    private static final int SKY = 0xFF3A6EA5;
    private static final int GROUND = 0xFF7A5230;
    private static final int LADDER = 0xFFFFFFFF;
    private static final int LADDER_SOFT = 0xC0FFFFFF;
    private static final int MAX_RUNGS = 40;

    private float pitch;
    private float roll;
    private float range = 30F;
    private int sky = SKY;
    private int ground = GROUND;

    @Incubating
    public AttitudeComponent(Box box) {
        super(box);
    }

    /** Pitch and roll in degrees: nose up and right wing down are positive. */
    @Incubating
    public AttitudeComponent attitude(float pitchDegrees, float rollDegrees) {
        this.pitch = Float.isFinite(pitchDegrees) ? pitchDegrees : 0F;
        this.roll = Float.isFinite(rollDegrees) ? rollDegrees : 0F;
        return this;
    }

    @Incubating
    public float pitch() {
        return this.pitch;
    }

    @Incubating
    public float roll() {
        return this.roll;
    }

    /** Degrees of pitch from the middle of the box to its top edge, 1 to 180; 30 by default. */
    @Incubating
    public AttitudeComponent pitchRange(float degrees) {
        this.range = Float.isFinite(degrees) ? Math.max(1F, Math.min(180F, degrees)) : 30F;
        return this;
    }

    /** Sky and ground ARGB colours; blue over brown by default. */
    @Incubating
    public AttitudeComponent colors(int sky, int ground) {
        this.sky = sky;
        this.ground = ground;
        return this;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.w < 4 || this.h < 4) {
            return;
        }
        Palette p = theme.palette();
        int x0 = this.x + 1;
        int y0 = this.y + 1;
        int x1 = this.x + this.w - 1;
        int y1 = this.y + this.h - 1;
        float cx = (x0 + x1) / 2F;
        float cy = (y0 + y1) / 2F;
        float perDeg = (y1 - y0) / 2F / this.range;
        float pitch = (float) (this.pitch - 360D * Math.floor((this.pitch + 180D) / 360D));
        float roll = this.roll;
        if (Math.abs(pitch) > 90F) {
            pitch = Math.copySign(180F, pitch) - pitch;
            roll += 180F;
        }
        int sky = this.active ? this.sky : grey(this.sky);
        int ground = this.active ? this.ground : grey(this.ground);
        double r = Math.toRadians(roll);
        float sin = (float) Math.sin(r);
        float cos = (float) Math.cos(r);
        float off = pitch * perDeg;
        float hx = cx + off * sin;
        float hy = cy + off * cos;

        d.scissor(x0, y0, x1, y1);
        // A pixel is ground when it lies on the down side of the horizon: (px - hx, py - hy) . (sin, cos) > 0.
        for (int px = x0; px < x1; px++) {
            float c = px + 0.5F;
            if (Math.abs(cos) < 1e-4F) {
                d.fill(px, y0, px + 1, y1, (c - hx) * sin > 0 ? ground : sky);
                continue;
            }
            int split = Math.round(hy - (c - hx) * sin / cos);
            split = Math.max(y0, Math.min(y1, split));
            int above = cos > 0 ? sky : ground;
            int below = cos > 0 ? ground : sky;
            d.fill(px, y0, px + 1, split, above);
            d.fill(px, split, px + 1, y1, below);
        }

        float span = Math.max(x1 - x0, y1 - y0);
        d.line(Math.round(hx - cos * span), Math.round(hy + sin * span), Math.round(hx + cos * span),
                Math.round(hy - sin * span), 1, LADDER);
        int first = (int) Math.ceil((pitch - this.range * 1.5F) / 10F) * 10;
        int rungs = 0;
        for (int deg = first; deg <= pitch + this.range * 1.5F && rungs < MAX_RUNGS; deg += 10) {
            if (deg == 0) {
                continue;
            }
            rungs++;
            float o = (pitch - deg) * perDeg;
            float lx = cx + o * sin;
            float ly = cy + o * cos;
            float half = (deg % 20 == 0 ? 0.22F : 0.12F) * (x1 - x0);
            d.line(Math.round(lx - cos * half), Math.round(ly + sin * half), Math.round(lx + cos * half),
                    Math.round(ly - sin * half), 1, LADDER_SOFT);
        }
        d.endScissor();

        int mark = this.active ? p.get(Palette.Role.ACCENT) : p.disabledText();
        int mcx = Math.round(cx);
        int mcy = Math.round(cy);
        int wing = Math.max(3, (x1 - x0) / 5);
        int gap = Math.max(2, wing / 2);
        d.fill(mcx - gap - wing, mcy, mcx - gap, mcy + 1, mark);
        d.fill(mcx + gap + 1, mcy, mcx + gap + 1 + wing, mcy + 1, mark);
        d.fill(mcx - gap, mcy, mcx - gap + 1, mcy + 3, mark);
        d.fill(mcx + gap, mcy, mcx + gap + 1, mcy + 3, mark);
        d.fill(mcx, mcy, mcx + 1, mcy + 1, mark);

        int edge = p.get(Palette.Role.WELL_EDGE);
        d.fill(this.x, this.y, this.x + this.w, this.y + 1, edge);
        d.fill(this.x, this.y + this.h - 1, this.x + this.w, this.y + this.h, edge);
        d.fill(this.x, this.y + 1, this.x + 1, this.y + this.h - 1, edge);
        d.fill(this.x + this.w - 1, this.y + 1, this.x + this.w, this.y + this.h - 1, edge);
    }

    private static int grey(int argb) {
        int lum = (((argb >> 16) & 0xFF) * 299 + ((argb >> 8) & 0xFF) * 587 + (argb & 0xFF) * 114) / 1000;
        return (argb & 0xFF000000) | lum << 16 | lum << 8 | lum;
    }
}
