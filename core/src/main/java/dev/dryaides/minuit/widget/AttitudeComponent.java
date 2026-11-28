package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * An attitude indicator (artificial horizon) for a flight or ship HUD: sky over ground, split by the horizon,
 * which moves with pitch and turns with roll, a pitch ladder every 10 degrees (dashed below the horizon, labelled),
 * and a fixed craft mark in the middle.
 *
 * <pre>{@code
 * AttitudeComponent horizon = add(new AttitudeComponent(at(new Box("attitude", 10, 10, 64, 64))));
 * horizon.attitude(pitchDegrees, rollDegrees); // each frame, nose up and right wing down are positive
 *
 * // over the world, true angles: no fill, ladder clipped to a window; the camera's pitch is the game's (nose down
 * // positive), so it is negated, while its roll already has Attitude's sign
 * ladder.bare(true).clip(90, 120).conformal(camera.fov(), layerHeight).attitude(-camera.pitch(), camera.roll());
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
    private static final int LABEL_MARGIN = 9;
    private static final String[] LABELS = new String[10];

    static {
        for (int i = 0; i < LABELS.length; i++) {
            LABELS[i] = Integer.toString(i * 10);
        }
    }

    private float pitch;
    private float roll;
    private float range = 30F;
    private int sky = SKY;
    private int ground = GROUND;
    private boolean bare;
    private boolean rungLabels = true;
    private boolean craftMark = true;
    private int clipW;
    private int clipH;
    private float fov;
    private int layerH;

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

    /**
     * No sky, ground or frame: the horizon, the ladder and the labels in the HUD's white with a shadow over the world,
     * in the panel's text colours on a panel.
     */
    @Incubating
    public AttitudeComponent bare(boolean bare) {
        this.bare = bare;
        return this;
    }

    /** The ladder window, centred in the box and clipped to it; the box stays the handle in the HUD editor. 0 keeps the whole box. */
    @Incubating
    public AttitudeComponent clip(int width, int height) {
        this.clipW = Math.max(0, width);
        this.clipH = Math.max(0, height);
        return this;
    }

    /** Degrees at both rung ends, left out within 9 px of the clip edge; on by default. */
    @Incubating
    public AttitudeComponent rungLabels(boolean on) {
        this.rungLabels = on;
        return this;
    }

    /** The fixed craft mark in the middle; on by default. */
    @Incubating
    public AttitudeComponent craftMark(boolean on) {
        this.craftMark = on;
        return this;
    }

    /**
     * Places rungs by the tangent of their angle from the view axis, so a rung lies on its true world angle when the
     * box is centred on a layer {@code layerHeight} pixels tall seen with a vertical field of view of {@code fovDegrees}.
     * Replaces {@link #pitchRange}; an invalid field of view or height goes back to linear spacing.
     */
    @Incubating
    public AttitudeComponent conformal(float fovDegrees, int layerHeight) {
        boolean ok = Float.isFinite(fovDegrees) && fovDegrees > 1F && fovDegrees < 175F && layerHeight > 0;
        this.fov = ok ? fovDegrees : 0F;
        this.layerH = ok ? layerHeight : 0;
        return this;
    }

    static float offset(float relDegrees, float perDeg, float fov, int layerH) {
        if (fov <= 0F) {
            return -relDegrees * perDeg;
        }
        double rel = Math.max(-89D, Math.min(89D, relDegrees));
        return (float) (-Math.tan(Math.toRadians(rel)) / Math.tan(Math.toRadians(fov / 2D)) * layerH / 2D);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.w < 4 || this.h < 4) {
            return;
        }
        Palette p = theme.palette();
        int cw = this.clipW > 0 ? Math.min(this.clipW, this.w - 2) : this.w - 2;
        int ch = this.clipH > 0 ? Math.min(this.clipH, this.h - 2) : this.h - 2;
        int x0 = this.x + (this.w - cw) / 2;
        int y0 = this.y + (this.h - ch) / 2;
        int x1 = x0 + cw;
        int y1 = y0 + ch;
        float cx = (x0 + x1) / 2F;
        float cy = (y0 + y1) / 2F;
        float perDeg = (y1 - y0) / 2F / this.range;
        float pitch = (float) (this.pitch - 360D * Math.floor((this.pitch + 180D) / 360D));
        float roll = this.roll;
        if (Math.abs(pitch) > 90F) {
            pitch = Math.copySign(180F, pitch) - pitch;
            roll += 180F;
        }
        double r = Math.toRadians(roll);
        float sin = (float) Math.sin(r);
        float cos = (float) Math.cos(r);
        float off = offset(-pitch, perDeg, this.fov, this.layerH);
        float hx = cx + off * sin;
        float hy = cy + off * cos;

        d.scissor(x0, y0, x1, y1);
        if (!this.bare) {
            int sky = this.active() ? this.sky : grey(this.sky);
            int ground = this.active() ? this.ground : grey(this.ground);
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
        }

        int ink = this.bare ? Ink.bare(d, p, true) : LADDER;
        int soft = this.bare ? Ink.bare(d, p, true) : LADDER_SOFT;
        int shadow = this.bare ? Ink.bareShadow(d, p) : 0;
        float span = Math.max(x1 - x0, y1 - y0);
        stroke(d, Math.round(hx - cos * span), Math.round(hy + sin * span), Math.round(hx + cos * span),
                Math.round(hy - sin * span), false, ink, shadow);
        float reach = this.fov > 0F ? Math.min(80F, this.fov * 0.75F) : this.range * 1.5F;
        int first = (int) Math.ceil((pitch - reach) / 10F) * 10;
        int rungs = 0;
        for (int deg = first; deg <= pitch + reach && rungs < MAX_RUNGS; deg += 10) {
            if (deg == 0 || Math.abs(deg) > 90) {
                continue;
            }
            rungs++;
            float o = offset(deg - pitch, perDeg, this.fov, this.layerH);
            float lx = cx + o * sin;
            float ly = cy + o * cos;
            float half = (deg % 20 == 0 ? 0.22F : 0.12F) * (x1 - x0);
            int ax = Math.round(lx - cos * half);
            int ay = Math.round(ly + sin * half);
            int bx = Math.round(lx + cos * half);
            int by = Math.round(ly - sin * half);
            stroke(d, ax, ay, bx, by, deg < 0, soft, shadow);
            if (this.rungLabels) {
                String text = LABELS[Math.abs(deg) / 10];
                endLabel(d, text, ax - d.width(text) - 2, ay - 4, x0, y0, x1, y1, ink, shadow);
                endLabel(d, text, bx + 3, by - 4, x0, y0, x1, y1, ink, shadow);
            }
        }
        d.endScissor();

        if (this.craftMark) {
            int mark = this.active() ? p.get(Palette.Role.ACCENT) : p.disabledText();
            int mcx = Math.round(this.x + this.w / 2F);
            int mcy = Math.round(this.y + this.h / 2F);
            int wing = Math.max(3, (x1 - x0) / 5);
            int gap = Math.max(2, wing / 2);
            if (shadow != 0) {
                craftMark(d, mcx + 1, mcy + 1, wing, gap, shadow);
            }
            craftMark(d, mcx, mcy, wing, gap, mark);
        }

        if (!this.bare) {
            int edge = p.get(Palette.Role.WELL_EDGE);
            d.fill(this.x, this.y, this.x + this.w, this.y + 1, edge);
            d.fill(this.x, this.y + this.h - 1, this.x + this.w, this.y + this.h, edge);
            d.fill(this.x, this.y + 1, this.x + 1, this.y + this.h - 1, edge);
            d.fill(this.x + this.w - 1, this.y + 1, this.x + this.w, this.y + this.h - 1, edge);
        }
    }

    private static void endLabel(Draw d, String text, int x, int y, int x0, int y0, int x1, int y1, int color, int shadow) {
        int mx = x + d.width(text) / 2;
        int my = y + 4;
        if (mx - x0 < LABEL_MARGIN || x1 - mx < LABEL_MARGIN || my - y0 < LABEL_MARGIN || y1 - my < LABEL_MARGIN) {
            return;
        }
        if (shadow != 0) {
            d.text(text, x + 1, y + 1, shadow);
        }
        d.text(text, x, y, color);
    }

    private static void stroke(Draw d, int ax, int ay, int bx, int by, boolean dashed, int color, int shadow) {
        if (shadow != 0) {
            segment(d, ax + 1, ay + 1, bx + 1, by + 1, dashed, shadow);
        }
        segment(d, ax, ay, bx, by, dashed, color);
    }

    private static void segment(Draw d, int ax, int ay, int bx, int by, boolean dashed, int color) {
        if (dashed) {
            d.dashedLine(ax, ay, bx, by, 1, 3, 2, 0F, color);
        } else {
            d.line(ax, ay, bx, by, 1, color);
        }
    }

    private static void craftMark(Draw d, int mcx, int mcy, int wing, int gap, int color) {
        d.fill(mcx - gap - wing, mcy, mcx - gap, mcy + 1, color);
        d.fill(mcx + gap + 1, mcy, mcx + gap + 1 + wing, mcy + 1, color);
        d.fill(mcx - gap, mcy, mcx - gap + 1, mcy + 3, color);
        d.fill(mcx + gap, mcy, mcx + gap + 1, mcy + 3, color);
        d.fill(mcx, mcy, mcx + 1, mcy + 1, color);
    }

    private static int grey(int argb) {
        int lum = (((argb >> 16) & 0xFF) * 299 + ((argb >> 8) & 0xFF) * 587 + (argb & 0xFF) * 114) / 1000;
        return (argb & 0xFF000000) | lum << 16 | lum << 8 | lum;
    }
}
