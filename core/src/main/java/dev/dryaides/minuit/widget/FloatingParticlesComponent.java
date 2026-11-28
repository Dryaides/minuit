package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Glyph;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Redraw;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Small sprites that rise from the bottom of an area and fade out, such as hearts over a panel when a pet is
 * pleased, or a sparkle that twinkles over a slot now and then. Lay it over a component with the same box
 * ({@link #over(BaseComponent)}), or on the HUD inside a {@link HudWidget}; it never takes the mouse. Nothing shows
 * until {@link #burst()}, or until {@link #every(long)} turns on the ambient emission.
 *
 * <p>Under reduced motion, or {@link MotionStyle#NONE}, a burst and the ambient emission show nothing: the event
 * the particles mark has to be told some other way too. For an ambient glint that marks a state (a rare item, a
 * ready reward), a mod shows a steady mark instead: {@link #steadyWhenStill(boolean)} draws one still sprite, or
 * the mod draws its own badge.
 *
 * <pre>{@code
 * FloatingParticlesComponent hearts = new FloatingParticlesComponent(panel.box(),
 *         AtlasIcon.whole("minecraft:textures/particle/heart.png", 8)).count(5).lifeMs(1400);
 * add(hearts);
 * // later
 * hearts.burst();
 *
 * add(FloatingParticlesComponent.over(slot).every(900).steadyWhenStill(true));
 * }</pre>
 */
public class FloatingParticlesComponent extends BaseComponent {

    /** Where a sprite appears. */
    @Incubating
    public enum Spawn {
        /** Along the bottom edge of the area. */
        BOTTOM,
        /** Anywhere inside the area. */
        ANYWHERE,
        /** Centred on one point, set with {@link #at(int, int)}. */
        POINT
    }

    /** How a sprite moves over its life. */
    @Incubating
    public enum Flight {
        /** Climbs with a sway and fades out. */
        RISE,
        /** Stays where it appeared: grows through its frames, holds, shrinks back; one frame fades in and out. */
        TWINKLE,
        /**
         * Minecraft's critical-hit look: a small cross flies outward from where it appeared, shrinks through its
         * frames and fades. Each sprite takes its own shade of white and grey unless {@link #color(int)} is set; a
         * soft dark pixel shadow keeps it readable on a light theme.
         */
        CRIT
    }

    private record Particle(int dx, int dy, int sway, long start, int vx, int vy, int grey) {
    }

    private static final Glyph SPARK_1 = new Glyph(
            ".....",
            ".....",
            "..X..",
            ".....",
            ".....");
    private static final Glyph SPARK_2 = new Glyph(
            ".....",
            "..X..",
            ".XXX.",
            "..X..",
            ".....");
    private static final Glyph SPARK_3 = new Glyph(
            "...X...",
            "...X...",
            "..XXX..",
            "XXXXXXX",
            "..XXX..",
            "...X...",
            "...X...");
    private static final Glyph SPARK_4 = new Glyph(
            "...X...",
            ".h.X.h.",
            "..XXX..",
            "XXXXXXX",
            "..XXX..",
            ".h.X.h.",
            "...X...");

    private static final Glyph CRIT_1 = new Glyph(
            "..X..",
            "..X..",
            "XXXXX",
            "..X..",
            "..X..");
    private static final Glyph CRIT_2 = SPARK_2;
    private static final Glyph CRIT_3 = SPARK_1;

    private IconArt[] frames;
    private int spriteW;
    private int spriteH;
    private final List<Particle> live = new ArrayList<>();
    private Random random = new Random();
    private int count = 6;
    private long lifeMs = 1200;
    private int rise = -1;
    private int color;
    private Spawn spawn = Spawn.BOTTOM;
    private Flight flight = Flight.RISE;
    private int pointX;
    private int pointY;
    private long everyMs;
    private long jitterMs;
    private long anchor = -1;
    private long slot;
    private long nextDue;
    private int emitted;
    private boolean steady;

    public FloatingParticlesComponent(Box area, IconArt sprite) {
        super(area);
        frames(sprite);
    }

    /**
     * Critical-hit specks over {@code target}'s box, white to light grey by default ({@link #color(int)} sets one
     * tint, such as the theme's accent): the glint over a slot. The box is copied now; nothing shows until {@link #every(long)} or
     * {@link #burst()}.
     */
    @Incubating
    public static FloatingParticlesComponent over(BaseComponent target) {
        return new FloatingParticlesComponent(target.box(), crit()[0]).frames(crit())
                .spawn(Spawn.ANYWHERE).flight(Flight.CRIT).lifeMs(600);
    }

    /** The critical-hit speck as three pixel frames, a cross, a plus, a dot (all 5x5). */
    @Incubating
    public static IconArt[] crit() {
        return new IconArt[] {CRIT_1, CRIT_2, CRIT_3};
    }

    /** The kit's sparkle as four pixel frames, a dot to a full star (5x5, 5x5, 7x7, 7x7), tinted like any glyph. */
    @Incubating
    public static IconArt[] sparkle() {
        return new IconArt[] {SPARK_1, SPARK_2, SPARK_3, SPARK_4};
    }

    /**
     * Frames played over a sprite's life, each centred on the same spot on whole pixels: through once while it
     * rises, up and back down while it twinkles.
     */
    @Incubating
    public FloatingParticlesComponent frames(IconArt... frames) {
        if (frames.length == 0) {
            return this;
        }
        this.frames = frames.clone();
        this.spriteW = 0;
        this.spriteH = 0;
        for (IconArt f : this.frames) {
            this.spriteW = Math.max(this.spriteW, f.width());
            this.spriteH = Math.max(this.spriteH, f.height());
        }
        return this;
    }

    /** How many sprites one {@link #burst()} lets go. */
    public FloatingParticlesComponent count(int n) {
        this.count = Math.max(1, n);
        return this;
    }

    /** How long one sprite lives, from the bottom of the area to its last frame. */
    public FloatingParticlesComponent lifeMs(long ms) {
        this.lifeMs = Math.max(100, ms);
        return this;
    }

    /** How far a sprite climbs over its life, in GUI pixels; the area's height by default. */
    public FloatingParticlesComponent rise(int px) {
        this.rise = px;
        return this;
    }

    /**
     * The tint of a kit glyph; 0 for the default: the palette's accent, or white to grey for {@link Flight#CRIT}.
     * A texture sprite keeps its own colours.
     */
    public FloatingParticlesComponent color(int argb) {
        this.color = argb;
        return this;
    }

    /** A fixed seed, so the same bursts land in the same places (the bench, a replay). */
    public FloatingParticlesComponent seed(long seed) {
        this.random = new Random(seed);
        return this;
    }

    /** Where a sprite appears; {@link Spawn#BOTTOM} by default. */
    @Incubating
    public FloatingParticlesComponent spawn(Spawn spawn) {
        this.spawn = spawn;
        return this;
    }

    /** Sprites appear centred on this point, in screen coordinates. */
    @Incubating
    public FloatingParticlesComponent at(int x, int y) {
        this.pointX = x;
        this.pointY = y;
        this.spawn = Spawn.POINT;
        return this;
    }

    /** How a sprite moves; {@link Flight#RISE} by default. */
    @Incubating
    public FloatingParticlesComponent flight(Flight flight) {
        this.flight = flight;
        return this;
    }

    /** One sprite about every {@code ms} while the component is drawn, up to a quarter early; 0 turns it off. */
    @Incubating
    public FloatingParticlesComponent every(long ms) {
        return every(ms, ms / 4);
    }

    /**
     * One sprite every {@code ms} while the component is drawn, each up to {@code jitterMs} early (at most half
     * of {@code ms}), so the rhythm is loose but the rate holds; 0 turns it off, the default. A hidden component
     * emits nothing and does not catch up when it shows again.
     */
    @Incubating
    public FloatingParticlesComponent every(long ms, long jitterMs) {
        this.everyMs = Math.max(0, ms);
        this.jitterMs = Math.max(0, Math.min(jitterMs, this.everyMs / 2));
        this.anchor = -1;
        return this;
    }

    /** Under reduced motion or {@link MotionStyle#NONE}, an ambient component draws one still sprite instead. */
    @Incubating
    public FloatingParticlesComponent steadyWhenStill(boolean on) {
        this.steady = on;
        return this;
    }

    public void burst() {
        burst(this.count);
    }

    /** Lets {@code n} sprites go, a little apart in time so they do not rise as one row. */
    public void burst(int n) {
        if (motion() == MotionStyle.NONE) {
            return;
        }
        long now = clock().getAsLong();
        for (int i = 0; i < n; i++) {
            emit(now + i * this.lifeMs / (3L * Math.max(1, n)));
        }
        Redraw.ask();
    }

    /** Sprites still rising, waiting ones included. */
    public int alive() {
        return this.live.size();
    }

    int emitted() {
        return this.emitted;
    }

    private void emit(long start) {
        int dx;
        int dy = 0;
        if (this.spawn == Spawn.POINT) {
            dx = this.pointX - this.spriteW / 2 - this.x;
            dy = this.pointY - this.spriteH / 2 - this.y;
        } else {
            dx = this.random.nextInt(Math.max(1, this.w - this.spriteW));
            if (this.spawn == Spawn.ANYWHERE) {
                dy = this.random.nextInt(Math.max(1, this.h - this.spriteH));
            }
        }
        double angle = this.random.nextDouble() * Math.PI * 2;
        double reach = 3 + this.random.nextInt(4);
        int grey = 0xB0 + this.random.nextInt(0x50);
        this.live.add(new Particle(dx, dy, 2 + this.random.nextInt(3), start,
                (int) Math.round(Math.cos(angle) * reach), (int) Math.round(Math.sin(angle) * reach), grey));
    }

    void pump(long now) {
        if (this.everyMs <= 0) {
            return;
        }
        if (motion() == MotionStyle.NONE) {
            this.anchor = -1;
            return;
        }
        if (this.anchor < 0) {
            this.anchor = now;
            this.slot = 1;
            this.nextDue = due();
        }
        while (this.nextDue <= now) {
            if (now - this.nextDue < this.lifeMs) {
                emit(this.nextDue);
                this.emitted++;
            }
            this.slot = Math.max(this.slot + 1, (now - this.anchor - this.lifeMs) / this.everyMs);
            this.nextDue = due();
        }
    }

    private long due() {
        long early = this.jitterMs > 0 ? this.random.nextInt((int) Math.min(Integer.MAX_VALUE - 1, this.jitterMs) + 1) : 0;
        return this.anchor + this.slot * this.everyMs - early;
    }

    @Override
    public boolean isOver(double mx, double my) {
        return false;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (motion() == MotionStyle.NONE) {
            this.live.clear();
            this.anchor = -1;
            if (this.steady && this.everyMs > 0) {
                drawStill(d, theme);
            }
            return;
        }
        long now = Redraw.quietClock();
        pump(now);
        if (this.live.isEmpty()) {
            if (this.everyMs > 0) {
                Redraw.ask();
            }
            return;
        }
        int tint = this.color != 0 ? this.color : theme.palette().accent();
        int climb = this.rise >= 0 ? this.rise : this.h;
        int bottom = this.y + this.h - this.spriteH;
        for (int i = this.live.size() - 1; i >= 0; i--) {
            if (now - this.live.get(i).start() >= this.lifeMs) {
                this.live.remove(i);
            }
        }
        for (int i = 0; i < this.live.size(); i++) {
            Particle p = this.live.get(i);
            long age = now - p.start();
            if (age < 0) {
                continue;
            }
            float t = age / (float) this.lifeMs;
            if (this.flight == Flight.CRIT) {
                drawCrit(d, p, t);
            } else if (this.flight == Flight.TWINKLE) {
                drawTwinkle(d, p, t, tint);
            } else {
                float eased = 1F - (1F - t) * (1F - t);
                int px = this.x + p.dx() + Math.round((float) Math.sin(t * Math.PI * 2) * p.sway());
                int py = (this.spawn == Spawn.BOTTOM ? bottom : this.y + p.dy()) - Math.round(eased * climb);
                float alpha = Math.min(1F, Math.min(t * 8F, (1F - t) * 2.5F));
                int n = this.frames.length;
                drawFrame(d, this.frames[Math.min(n - 1, (int) (t * n))], px, py, tint, alpha);
            }
        }
        Redraw.ask();
    }

    private void drawCrit(Draw d, Particle p, float t) {
        float out = 1F - (1F - t) * (1F - t);
        int px = this.x + p.dx() + Math.round(p.vx() * out);
        int py = this.y + p.dy() + Math.round(p.vy() * out);
        int tint = this.color != 0 ? this.color : 0xFF000000 | p.grey() * 0x010101;
        float alpha = Math.min(1F, (1F - t) * 2.5F);
        IconArt f = this.frames[Math.min(this.frames.length - 1, (int) (t * this.frames.length))];
        drawFrame(d, f, px + 1, py + 1, 0x000000, alpha * 0.4F);
        drawFrame(d, f, px, py, tint, alpha);
    }

    private void drawTwinkle(Draw d, Particle p, float t, int tint) {
        int px = this.x + p.dx();
        int py = this.spawn == Spawn.BOTTOM ? this.y + this.h - this.spriteH : this.y + p.dy();
        float swell = Math.min(1F, Math.min(t * 3F, (1F - t) * 3F));
        int n = this.frames.length;
        if (n == 1) {
            drawFrame(d, this.frames[0], px, py, tint, swell);
        } else {
            drawFrame(d, this.frames[Math.min(n - 1, (int) (swell * n))], px, py, tint, 1F);
        }
    }

    private void drawStill(Draw d, Theme theme) {
        int tint = this.color != 0 ? this.color : theme.palette().accent();
        int px = this.spawn == Spawn.POINT ? this.pointX - this.spriteW / 2 : this.x + (this.w - this.spriteW) / 2;
        int py = this.spawn == Spawn.POINT ? this.pointY - this.spriteH / 2 : this.y + (this.h - this.spriteH) / 2;
        drawFrame(d, this.frames[this.frames.length - 1], px, py, tint, 1F);
    }

    private void drawFrame(Draw d, IconArt f, int px, int py, int tint, float alpha) {
        f.draw(d, px + (this.spriteW - f.width()) / 2, py + (this.spriteH - f.height()) / 2, tint, alpha);
    }
}
