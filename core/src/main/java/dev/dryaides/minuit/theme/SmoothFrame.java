package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.RoundShapes;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.FormLook;

/**
 * Glass drawn at screen resolution, after Just Replay's interface: every part a {@link RoundShapes} fill shaded
 * top to bottom under a hairline rim, panels on a soft shadow. Colours by role: a panel's face runs from
 * {@code frameLight} to {@code surface}, its rim from {@code surfaceEdge} to {@code frame}; the parts inside it
 * take {@code section}, {@code well}, {@code raised} and {@code track}. Incubating; listed on theme pages only
 * when {@link Themes#SMOOTH_LISTED} is on.
 */
@Incubating
public final class SmoothFrame implements FrameStyle {

    private static final int PANEL = 6;
    private static final int CONTROL = 4;
    private static final int SMALL = 3;

    @Override
    public boolean smooth() {
        return true;
    }

    @Override
    public int corner() {
        return PANEL;
    }

    /** Content starts past the corner's curve, so a scrolled row never meets the rim. */
    @Override
    public Insets panelInsets() {
        return new Insets(4, 4, 4, 5);
    }

    @Override
    public int buttonCorner() {
        return CONTROL;
    }

    /** The panel's outline filled, as the contract asks: the soft glow belongs to {@link #panel} and {@link #popup}. */
    @Override
    public void shadow(Draw d, Palette p, int x, int y, int w, int h, int color) {
        RoundShapes.fill(d, x, y, w, h, PANEL, color);
    }

    @Override
    public void panel(Draw d, Palette p, int x, int y, int w, int h) {
        RoundShapes.shadow(d, x, y + 1, w, h, PANEL, 5, p.shadow());
        glass(d, p, x, y, w, h, PANEL);
    }

    private static void glass(Draw d, Palette p, int x, int y, int w, int h, float r) {
        RoundShapes.fill(d, x, y, w, h, r, p.frameLight(), p.surface());
        RoundShapes.ring(d, x, y, w, h, r, p.surfaceEdge(), p.frame());
    }

    @Override
    public void header(Draw d, Palette p, int x, int y, int w, int h) {
        RoundShapes.fill(d, x, y, w, h, CONTROL, p.section());
        RoundShapes.ring(d, x, y, w, h, CONTROL, p.wellEdge());
    }

    @Override
    public void section(Draw d, Palette p, int x, int y, int w, int h) {
        RoundShapes.fill(d, x, y, w, h, CONTROL, p.section());
        RoundShapes.ring(d, x, y, w, h, CONTROL, p.wellEdge());
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        well(d, p, x, y, w, h, focused, false);
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused, boolean lit) {
        RoundShapes.fill(d, x, y, w, h, SMALL, p.well());
        RoundShapes.ring(d, x, y, w, h, SMALL, focused ? p.accent() : lit ? p.surfaceEdge() : p.wellEdge());
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, Shapes.Relief relief) {
        int bottom = relief == Shapes.Relief.PRESSED ? color : lower(color);
        int top = relief == Shapes.Relief.PRESSED ? lower(color) : color;
        RoundShapes.fill(d, x, y, w, h, CONTROL, top, bottom);
        if (relief != Shapes.Relief.FLAT) {
            RoundShapes.ring(d, x, y, w, h, CONTROL, p.wellEdge(), Shapes.alpha(p.wellEdge(), (p.wellEdge() >>> 24) / 2));
        }
    }

    private static int lower(int color) {
        int a = color >>> 24;
        return a < 0xFF ? Shapes.alpha(color, a * 2 / 3) : Shapes.mix(color, 0xFF000000, 0.15F);
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color,
                       Shapes.Relief relief) {
        if (role == ButtonComponent.Role.SECONDARY && relief != Shapes.Relief.PRESSED) {
            RoundShapes.ring(d, x, y, w, h, CONTROL, p.surfaceEdge());
            return;
        }
        raised(d, p, x, y, w, h, color, relief);
        if (role == ButtonComponent.Role.HERO) {
            RoundShapes.ring(d, x, y, w, h, CONTROL, p.accent());
        }
    }

    @Override
    public void chosenSegment(Draw d, Palette p, int x, int y, int w, int h, int face) {
        RoundShapes.fill(d, x, y, w, h, CONTROL, face);
    }

    @Override
    public void iconFrame(Draw d, Palette p, int x, int y, int size) {
        RoundShapes.fill(d, x, y, size, size, SMALL, p.well());
        RoundShapes.ring(d, x, y, size, size, SMALL, p.wellEdge());
    }

    @Override
    public void knob(Draw d, Palette p, int x, int y, boolean lit) {
        RoundShapes.shadow(d, x, y + 1, 7, 8, 3.5F, 1.5F, p.shadow());
        RoundShapes.fill(d, x, y, 7, 8, 3.5F, lit ? p.text() : p.textSoft());
    }

    @Override
    public void track(Draw d, Palette p, int x, int y, int w, int h, int color) {
        RoundShapes.fill(d, x, y, w, h, h / 2F, color);
    }

    @Override
    public void trackEdge(Draw d, Palette p, int x, int y, int w, int h, int color) {
        RoundShapes.ring(d, x, y, w, h, h / 2F, color);
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active) {
        if (active) {
            RoundShapes.shadow(d, x, y + 1, 8, 8, 4, 1.5F, p.shadow());
        }
        RoundShapes.circle(d, x, y, 8, face);
    }

    @Override
    public void groove(Draw d, Palette p, int x, int y, int w, int h, int filled, int steps, boolean active) {
        track(d, p, x, y, w, h, p.track());
        if (filled > 0) {
            RoundShapes.fill(d, x, y, filled, h, h / 2F, active ? p.accent() : p.disabledText());
        }
    }

    @Override
    public void grooveSpan(Draw d, Palette p, int x, int y, int w, int h, int from, int to, int steps, boolean active) {
        track(d, p, x, y, w, h, p.track());
        if (to > from) {
            RoundShapes.fill(d, x + from, y, to - from, h, h / 2F, active ? p.accent() : p.disabledText());
        }
    }

    @Override
    public void slot(Draw d, Palette p, int x, int y, boolean hovered, boolean marked) {
        RoundShapes.fill(d, x, y, 18, 18, SMALL, p.slot() == 0 ? p.well() : p.slot());
        if (hovered) {
            RoundShapes.fill(d, x + 1, y + 1, 16, 16, SMALL - 1, Shapes.SLOT_HOVER_BACK);
        }
        RoundShapes.ring(d, x, y, 18, 18, SMALL, marked ? p.accent() : p.wellEdge());
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        if (on) {
            RoundShapes.fill(d, x, y, side, side, SMALL, active ? lit ? p.primaryHover() : p.primary() : p.disabled());
            FormLook.tick(d, x, y, side, active ? p.primaryText() : p.disabledText());
        } else {
            RoundShapes.fill(d, x, y, side, side, SMALL, active ? p.well() : p.disabled());
            RoundShapes.ring(d, x, y, side, side, SMALL, lit ? p.surfaceEdge() : p.wellEdge());
        }
    }

    @Override
    public void radio(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        int face = !active ? p.disabled() : on ? lit ? p.primaryHover() : p.primary() : p.well();
        RoundShapes.circle(d, x, y, side, face);
        if (on) {
            int in = Math.max(2, Math.round(side * 0.3F));
            RoundShapes.circle(d, x + in, y + in, side - 2 * in, active ? p.primaryText() : p.disabledText());
        } else {
            RoundShapes.ring(d, x, y, side, side, side / 2F, lit ? p.surfaceEdge() : p.wellEdge());
        }
    }

    @Override
    public void scroller(Draw d, Palette p, int x, int y, int h, int thumbY, int thumbH, boolean lit) {
        RoundShapes.fill(d, x + 1, y, 3, h, 1.5F, p.track());
        RoundShapes.fill(d, x + 1, thumbY, 3, thumbH, 1.5F, lit ? p.textSoft() : p.textFaint());
    }

    @Override
    public void plate(Draw d, Palette p, int x, int y, int w, int h, int fill, int edge) {
        int r = plateCorner(w, h);
        if (fill != 0) {
            RoundShapes.fill(d, x, y, w, h, r, fill);
        }
        if (edge != 0) {
            RoundShapes.ring(d, x, y, w, h, r, edge);
        }
    }

    @Override
    public int plateCorner(int w, int h) {
        return Math.min(CONTROL, Math.min(w, h) / 2);
    }

    @Override
    public void ringAround(Draw d, Palette p, int x, int y, int w, int h, int outset, int color) {
        if (outset != 1) {
            FrameStyle.super.ringAround(d, p, x, y, w, h, outset, color);
            return;
        }
        RoundShapes.ring(d, x - 1, y - 1, w + 2, h + 2, plateCorner(w, h) + 1, color);
    }

    @Override
    public void panelEdge(Draw d, Palette p, int x, int y, int w, int h, int thickness, int color) {
        if (thickness != 1) {
            FrameStyle.super.panelEdge(d, p, x, y, w, h, thickness, color);
            return;
        }
        RoundShapes.ring(d, x, y, w, h, PANEL, color);
    }

    @Override
    public void plateEdge(Draw d, Palette p, int x, int y, int w, int h, int thickness, int color) {
        if (thickness != 1) {
            FrameStyle.super.plateEdge(d, p, x, y, w, h, thickness, color);
            return;
        }
        RoundShapes.ring(d, x, y, w, h, plateCorner(w, h), color);
    }

    @Override
    public void dot(Draw d, Palette p, int x, int y, int side, int fill, int edge) {
        if (fill != 0) {
            RoundShapes.circle(d, x, y, side, fill);
        }
        if (edge != 0) {
            RoundShapes.ring(d, x, y, side, side, side / 2F, edge);
        }
    }

    @Override
    public void row(Draw d, Palette p, int x, int y, int w, int h, int face) {
        if (face != 0) {
            RoundShapes.fill(d, x, y, w, h, Math.min(CONTROL, Math.min(w, h) / 2), face);
        }
    }

    /** A floating card: a deeper shadow, then a backing that keeps the widgets under it from showing through its words. */
    @Override
    public void popup(Draw d, Palette p, int x, int y, int w, int h) {
        RoundShapes.shadow(d, x, y + 2, w, h, PANEL, 6, p.shadow());
        RoundShapes.fill(d, x, y, w, h, PANEL, Shapes.alpha(p.surface(), 0xD8));
        glass(d, p, x, y, w, h, PANEL);
    }

    @Override
    public void toast(Draw d, Palette p, int x, int y, int w, int h) {
        popup(d, p, x, y, w, h);
    }

    @Override
    public void disabledButton(Draw d, Palette p, int x, int y, int w, int h) {
        RoundShapes.fill(d, x, y, w, h, CONTROL, p.disabled());
        RoundShapes.ring(d, x, y, w, h, CONTROL, p.wellEdge());
    }
}
