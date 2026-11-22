package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Maths;

/**
 * The Orbit family's shapes, a spacecraft display: dark see-through faces inside hairline keylines, bright
 * brackets on the panel's corners, square everywhere and no bevel. A part reads by its outline, a dark line
 * outside a lit one, so it holds over a black sky and over a sunlit planet alike. A translucent fill is never
 * drawn over another fill of the same part, so each face blends once over what lies behind it. Drawn from
 * {@link FrameStyles#ORBIT}; the colours come from the family's chromas (THEMES.md).
 */
@Incubating
public final class OrbitFrame implements FrameStyle {

    OrbitFrame() {
    }

    /** A 1 px outline of the box in four rects that do not overlap. */
    static void keyline(Draw d, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        d.fill(x, y, x + w, y + 1, color);
        if (h > 1) {
            d.fill(x, y + h - 1, x + w, y + h, color);
        }
        if (h > 2) {
            d.fill(x, y + 1, x + 1, y + h - 1, color);
            if (w > 1) {
                d.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
            }
        }
    }

    /**
     * An L on each corner of the box, {@code len} px along each side and {@code t} px thick; the corner square
     * belongs to the horizontal leg, so no pixel is drawn twice.
     */
    static void brackets(Draw d, int x, int y, int w, int h, int len, int t, int color) {
        int lx = Math.min(len, w / 2);
        int ly = Math.min(len, h / 2);
        if (lx < t || ly < t) {
            return;
        }
        d.fill(x, y, x + lx, y + t, color);
        d.fill(x + w - lx, y, x + w, y + t, color);
        d.fill(x, y + h - t, x + lx, y + h, color);
        d.fill(x + w - lx, y + h - t, x + w, y + h, color);
        d.fill(x, y + t, x + t, y + ly, color);
        d.fill(x + w - t, y + t, x + w, y + ly, color);
        d.fill(x, y + h - ly, x + t, y + h - t, color);
        d.fill(x + w - t, y + h - ly, x + w, y + h - t, color);
    }

    /** The outline a button face wears: the role steps of the palette, else the face lifted toward white. */
    private static int edgeOf(Palette p, int face, Shapes.Relief relief) {
        if (relief == Shapes.Relief.PRESSED) {
            return p.accent();
        }
        if (face == p.raised()) {
            return p.frame();
        }
        if (face == p.raisedHover()) {
            return p.frameLight();
        }
        if (face == p.disabled()) {
            return p.surfaceEdge();
        }
        return Shapes.mix(face | 0xFF000000, 0xFFFFFFFF, 0.45F);
    }

    /** A held face: the same colour a third darker, its alpha kept. */
    private static int held(int face) {
        return face & 0xFF000000 | Shapes.mix(face | 0xFF000000, 0xFF000000, 0.35F) & 0xFFFFFF;
    }

    @Override
    public int corner() {
        return 0;
    }

    @Override
    public int buttonCorner() {
        return 0;
    }

    @Override
    public int panelShadow() {
        return 0;
    }

    /** A soft-key does not travel: its face darkens and its outline takes the accent. */
    @Override
    public int pressTravel() {
        return 0;
    }

    @Override
    public int pressShiftX() {
        return 0;
    }

    /** Panel and section draw 1 px outside the box they are given, so the corner brackets leave the content its room. */
    @Override
    public void panel(Draw d, Palette p, int x, int y, int w, int h) {
        panel(d, p, x, y, w, h, 1);
    }

    /**
     * A card over other widgets (tooltip, menu, dialog): its dark outer keyline shows against what lies beneath, so
     * the brackets move onto it, 1 px outside the light outline, as they read on a panel over the dark sky. The card
     * also grows 1 px past its box on every side, so every caller's content gets that much more air from the brackets.
     */
    @Override
    public void popup(Draw d, Palette p, int x, int y, int w, int h) {
        x--;
        y--;
        w += 2;
        h += 2;
        dropShadow(d, p, x, y, w, h, 2);
        int surface = p.surface();
        if (surface >>> 24 != 0xFF && w > 2 && h > 2) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, surface | 0xFF000000);
        }
        panel(d, p, x, y, w, h, 0);
    }

    /** {@code inset}: the brackets' distance in from the outer keyline, 1 on the light outline, 0 on the dark one. */
    private void panel(Draw d, Palette p, int x, int y, int w, int h, int inset) {
        x--;
        y--;
        w += 2;
        h += 2;
        keyline(d, x, y, w, h, p.frameDark());
        keyline(d, x + 1, y + 1, w - 2, h - 2, p.frame());
        if (w > 4 && h > 4) {
            d.fill(x + 2, y + 2, x + w - 2, y + h - 2, p.surface());
        }
        if (w >= 16 && h >= 16) {
            int len = Maths.clamp(Math.min(w, h) / 4, 4, 8);
            brackets(d, x + inset, y + inset, w - 2 * inset, h - 2 * inset, len, Math.min(w, h) >= 24 ? 2 : 1, p.trim());
        }
    }

    /** A rule under the title, its left end and its right tip in the bracket colour. */
    @Override
    public void header(Draw d, Palette p, int x, int y, int w, int h) {
        int row = y + h - 1;
        int x0 = x + 2;
        int x1 = x + w - 2;
        if (x1 - x0 < 8) {
            d.fill(x0, row, x1, row + 1, p.surfaceEdge());
            return;
        }
        int lead = Math.min(12, (x1 - x0) / 6);
        d.fill(x0, row, x0 + lead, row + 1, p.trim());
        d.fill(x0 + lead + 1, row, x1 - 4, row + 1, p.surfaceEdge());
        d.fill(x1 - 3, row, x1, row + 1, p.trim());
    }

    @Override
    public void section(Draw d, Palette p, int x, int y, int w, int h) {
        x--;
        y--;
        w += 2;
        h += 2;
        keyline(d, x, y, w, h, p.surfaceEdge());
        if (w > 2 && h > 2) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, p.section());
        }
        if (w >= 12 && h >= 12) {
            brackets(d, x, y, w, h, 3, 1, p.frame());
        }
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        well(d, p, x, y, w, h, focused, false);
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused, boolean lit) {
        keyline(d, x, y, w, h, focused ? p.accent() : lit ? p.frameLight() : p.wellEdge());
        if (w > 2 && h > 2) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, p.well());
        }
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, Shapes.Relief relief) {
        if (relief == Shapes.Relief.FLAT) {
            d.fill(x, y, x + w, y + h, color);
            return;
        }
        keyline(d, x, y, w, h, edgeOf(p, color, relief));
        if (w > 2 && h > 2) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, relief == Shapes.Relief.PRESSED ? held(color) : color);
        }
    }

    /**
     * The hero is the face inside one accent line, the line turning to the bracket colour while held; a secondary
     * button is its outline alone until held.
     */
    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color,
                       Shapes.Relief relief) {
        boolean pressed = relief == Shapes.Relief.PRESSED;
        if (role == ButtonComponent.Role.HERO) {
            keyline(d, x, y, w, h, pressed ? p.trim() : p.accent());
            if (w > 2 && h > 2) {
                d.fill(x + 1, y + 1, x + w - 1, y + h - 1, pressed ? held(color) : color);
            }
            return;
        }
        if (role == ButtonComponent.Role.SECONDARY) {
            keyline(d, x, y, w, h, pressed ? p.accent() : color == p.raised() ? p.frame() : p.frameLight());
            if (pressed && w > 2 && h > 2) {
                d.fill(x + 1, y + 1, x + w - 1, y + h - 1, p.raised());
            }
            return;
        }
        raised(d, p, x, y, w, h, color, relief);
    }

    @Override
    public int selectedFace(Palette p, float hover) {
        return Shapes.mix(p.primary() | 0xFF000000, p.primaryHover() | 0xFF000000, hover);
    }

    @Override
    public void iconFrame(Draw d, Palette p, int x, int y, int size) {
        keyline(d, x, y, size, size, p.frame());
        if (size > 2) {
            d.fill(x + 1, y + 1, x + size - 1, y + size - 1, Shapes.mix(p.frameDark() | 0xFF000000, 0xFF000000, 0.45F));
        }
    }

    /**
     * A tape: a keyline, the fill with a lit leading column, the empty part with a tick every tenth on its bottom
     * row, as an instrument scale.
     */
    @Override
    public void bar(Draw d, Palette p, int x, int y, int w, int h, float value, int color) {
        keyline(d, x, y, w, h, p.wellEdge());
        if (w <= 2 || h <= 2) {
            return;
        }
        int inner = w - 2;
        int filled = Math.round(Maths.clamp(value, 0F, 1F) * inner);
        int end = x + 1 + filled;
        if (filled > 1) {
            d.fill(x + 1, y + 1, end - 1, y + h - 1, color);
        }
        if (filled > 0) {
            d.fill(end - 1, y + 1, end, y + h - 1, filled < inner ? Shapes.mix(color | 0xFF000000, 0xFFFFFFFF, 0.5F) : color);
        }
        if (filled < inner) {
            d.fill(end, y + 1, x + w - 1, y + h - 1, p.track());
            if (w >= 40 && h >= 5) {
                for (int i = 1; i < 10; i++) {
                    int tx = x + 1 + Math.round(i * inner / 10F);
                    if (tx > end) {
                        d.fill(tx, y + h - 2 - (i == 5 ? 1 : 0), tx + 1, y + h - 1, p.surfaceEdge());
                    }
                }
            }
        }
    }

    /** A 7 by 8 index: the primary face in the accent line, a grip line down its middle column. */
    @Override
    public void knob(Draw d, Palette p, int x, int y, boolean lit) {
        keyline(d, x, y, 7, 8, lit ? p.trim() : p.accent());
        d.fill(x + 1, y + 1, x + 6, y + 7, lit ? p.primaryHover() : p.primary());
        d.fill(x + 3, y + 2, x + 4, y + 6, p.primaryText());
    }

    @Override
    public void track(Draw d, Palette p, int x, int y, int w, int h, int color) {
        d.fill(x, y, x + w, y + h, color);
    }

    @Override
    public void trackEdge(Draw d, Palette p, int x, int y, int w, int h, int color) {
        keyline(d, x, y, w, h, color);
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active) {
        toggleKnob(d, p, x, y, face, active, false);
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active, boolean lit) {
        if (!active) {
            d.fill(x, y, x + 8, y + 8, face);
            return;
        }
        keyline(d, x, y, 8, 8, lit ? p.trim() : p.frameLight());
        d.fill(x + 1, y + 1, x + 7, y + 7, face);
    }

    /** The groove in the well's line colour, its filled part in the accent, cut by a dark column at each step. */
    @Override
    public void groove(Draw d, Palette p, int x, int y, int w, int h, int filled, int steps, boolean active) {
        int cut = Maths.clamp(filled, 0, w);
        if (cut > 0) {
            d.fill(x, y, x + cut, y + h, active ? p.accent() : p.disabledText());
        }
        if (cut < w) {
            d.fill(x + cut, y, x + w, y + h, p.wellEdge());
        }
        if (steps > 2 && steps <= 21 && (w - 1) / (steps - 1) >= 4) {
            for (int k = 1; k < steps - 1; k++) {
                int tx = x + Math.round(k * (w - 1) / (float) (steps - 1));
                d.fill(tx, y, tx + 1, y + h, p.frameDark() | 0xFF000000);
            }
        }
    }

    /** A cell marked by its four corners only, drawn 1 px outside its 18 px box, so an empty slot is almost nothing over the sky. */
    @Override
    public void slot(Draw d, Palette p, int x, int y, boolean hovered, boolean marked) {
        d.fill(x + 1, y + 1, x + 17, y + 17, p.slotFace());
        if (hovered) {
            d.fill(x + 1, y + 1, x + 17, y + 17, Shapes.SLOT_HOVER_BACK);
        }
        if (marked) {
            keyline(d, x - 1, y - 1, 20, 20, p.accent());
        } else {
            brackets(d, x - 1, y - 1, 20, 20, 4, 1, hovered ? p.accent() : p.frame());
        }
    }

    @Override
    public void hotbar(Draw d, Palette p, int x, int y) {
        panel(d, p, x, y, 182, 22);
        for (int i = 0; i < 9; i++) {
            slot(d, p, x + 2 + i * 20, y + 2, false, false);
        }
    }

    @Override
    public void hotbarSelection(Draw d, Palette p, int x, int y) {
        keyline(d, x - 2, y - 2, 22, 22, p.trim());
        keyline(d, x - 1, y - 1, 20, 20, p.frameDark() | 0xFF000000);
    }

    @Override
    public void disabledButton(Draw d, Palette p, int x, int y, int w, int h) {
        keyline(d, x, y, w, h, p.wellEdge());
        d.fill(x + 1, y + 1, x + w - 1, y + h - 1, p.disabled());
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        keyline(d, x, y, side, side, lit ? p.frameLight() : p.wellEdge());
        d.fill(x + 1, y + 1, x + side - 1, y + side - 1, active ? p.well() : p.disabled());
        if (on) {
            int in = Math.round(side * 0.3F);
            d.fill(x + in, y + in, x + side - in, y + side - in, active ? p.accent() : p.disabledText());
        }
    }

    /** A hairline track down the middle column and a 3 px thumb over it. */
    @Override
    public void scroller(Draw d, Palette p, int x, int y, int h, int thumbY, int thumbH, boolean lit) {
        int thumb = lit ? p.textSoft() : p.textFaint();
        if (thumbY > y) {
            d.fill(x + 2, y, x + 3, thumbY, p.surfaceEdge());
        }
        if (thumbY + thumbH < y + h) {
            d.fill(x + 2, thumbY + thumbH, x + 3, y + h, p.surfaceEdge());
        }
        d.fill(x + 1, thumbY, x + 4, thumbY + thumbH, thumb);
    }
}
