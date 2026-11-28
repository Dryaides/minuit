package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;

/**
 * A mouse input as a small pixel glyph for help lines: the mouse with the pressed button lit, the wheel lit and an
 * arrow beside it for a scroll, a lit left button and an arrow for a drag. It is 13 px tall, the height of a
 * {@link KbdComponent} cap with its side, and 9 wide so the divider sits on the middle column. It is drawn on the GUI grid with
 * fills, no texture, in the theme's colours.
 *
 * <p>{@link KbdComponent} and {@link InputLine} take a glyph wherever they take a key name, written as its
 * {@link #token()}, such as {@code "mouse:left"}, so {@code "Ctrl+mouse:left"} shows a cap, a "+" and the mouse.
 */
@Incubating
public enum MouseGlyph {
    LEFT, RIGHT, MIDDLE, SCROLL, SCROLL_UP, SCROLL_DOWN, DRAG, WHEEL_DRAG;

    private static final String PREFIX = "mouse:";
    private static final int BODY_W = 9;
    private static final int BODY_H = 13;
    private static final int SPLIT = 7;
    private static final int ARROW_GAP = 2;
    private static final int ARROW_W = 5;

    /** The key name that stands for this glyph: {@code "mouse:left"}, {@code "mouse:scroll-up"}. */
    public String token() {
        return PREFIX + name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
    }

    /** The glyph a key name stands for, or null when it is an ordinary key. */
    public static MouseGlyph of(String key) {
        if (key == null || !key.startsWith(PREFIX)) {
            return null;
        }
        String name = key.substring(PREFIX.length()).trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
        for (MouseGlyph g : values()) {
            if (g.token().substring(PREFIX.length()).equals(name)) {
                return g;
            }
        }
        return null;
    }

    public int width() {
        return hasArrow() ? BODY_W + ARROW_GAP + ARROW_W : BODY_W;
    }

    public int height() {
        return BODY_H;
    }

    private boolean hasArrow() {
        return this == SCROLL || this == SCROLL_UP || this == SCROLL_DOWN || this == DRAG;
    }

    /** Draws the glyph with its top left at ({@code x}, {@code y}); {@code active} false greys it out. */
    public void draw(Draw d, Palette p, int x, int y, boolean active) {
        int edge = active ? p.textSoft() : p.disabledText();
        int face = active ? FormLook.quietFace(p) : FormLook.disabledFace(p);
        int lit = active ? p.accent() : p.disabledText();
        d.fill(x + 1, y, x + BODY_W - 1, y + BODY_H, edge);
        d.fill(x, y + 1, x + BODY_W, y + BODY_H - 1, edge);
        d.fill(x + 1, y + 1, x + BODY_W - 1, y + BODY_H - 1, face);
        d.fill(x + 4, y + 1, x + 5, y + SPLIT, edge);
        d.fill(x + 1, y + SPLIT, x + BODY_W - 1, y + SPLIT + 1, edge);
        switch (this) {
            case LEFT, DRAG -> d.fill(x + 1, y + 1, x + 4, y + SPLIT, lit);
            case RIGHT -> d.fill(x + 5, y + 1, x + 8, y + SPLIT, lit);
            default -> {
                d.fill(x + 4, y + 1, x + 5, y + 6, lit);
                d.fill(x + 3, y + 2, x + 6, y + 5, lit);
            }
        }
        if (!hasArrow()) {
            return;
        }
        int ink = active ? p.text() : p.disabledText();
        int ax = x + BODY_W + ARROW_GAP;
        switch (this) {
            case SCROLL -> {
                up(d, ax, y + 2, ink);
                down(d, ax, y + 8, ink);
            }
            case SCROLL_UP -> up(d, ax, y + 5, ink);
            case SCROLL_DOWN -> down(d, ax, y + 5, ink);
            default -> {
                d.fill(ax, y + 6, ax + 2, y + 7, ink);
                d.fill(ax + 2, y + 4, ax + 3, y + 9, ink);
                d.fill(ax + 3, y + 5, ax + 4, y + 8, ink);
                d.fill(ax + 4, y + 6, ax + 5, y + 7, ink);
            }
        }
    }

    private static void up(Draw d, int ax, int top, int ink) {
        d.fill(ax + 2, top, ax + 3, top + 1, ink);
        d.fill(ax + 1, top + 1, ax + 4, top + 2, ink);
        d.fill(ax, top + 2, ax + 5, top + 3, ink);
    }

    private static void down(Draw d, int ax, int top, int ink) {
        d.fill(ax, top, ax + 5, top + 1, ink);
        d.fill(ax + 1, top + 1, ax + 4, top + 2, ink);
        d.fill(ax + 2, top + 2, ax + 3, top + 3, ink);
    }
}
