package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Picture;
import dev.dryaides.minuit.widget.BaseComponent;

/**
 * A picture drawn under or over a component: a background, a frame drawn past its edges, a corner badge. It does
 * not change the component's box, its hit area or the layout; a piece drawn outside can be cut by a parent's
 * scissor. Set with {@link BaseComponent#decor}, {@link BaseComponent#background} or {@link BaseComponent#overlay}.
 *
 * <p>Immutable: each setter returns a new decoration.
 */
@Incubating
public final class Decor {
    private final Picture picture;
    private final boolean over;
    private final Insets outset;
    private final boolean anchored;
    private final float anchorX;
    private final float anchorY;
    private final int w;
    private final int h;
    private final int dx;
    private final int dy;

    private Decor(Picture picture, boolean over, Insets outset, boolean anchored, float anchorX, float anchorY,
                  int w, int h, int dx, int dy) {
        this.picture = picture;
        this.over = over;
        this.outset = outset;
        this.anchored = anchored;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.w = w;
        this.h = h;
        this.dx = dx;
        this.dy = dy;
    }

    /** Drawn before the component, filling its box. */
    public static Decor under(Picture p) {
        return new Decor(p, false, Insets.NONE, false, 0F, 0F, 0, 0, 0, 0);
    }

    /** Drawn after the component, filling its box. */
    public static Decor over(Picture p) {
        return new Decor(p, true, Insets.NONE, false, 0F, 0F, 0, 0, 0, 0);
    }

    /** Grows the box by {@code px} on every side; negative shrinks it. */
    public Decor outset(int px) {
        return outset(new Insets(px, px, px, px));
    }

    public Decor outset(Insets edges) {
        return new Decor(this.picture, this.over, edges == null ? Insets.NONE : edges, this.anchored, this.anchorX,
                this.anchorY, this.w, this.h, this.dx, this.dy);
    }

    /**
     * A {@code w} by {@code h} piece placed by an anchor on the box: (0, 0) its top left corner inside the top left
     * of the box, (1, 0) the top right, (0.5, 0.5) the centre, any value between.
     */
    public Decor at(float anchorX, float anchorY, int w, int h) {
        return new Decor(this.picture, this.over, this.outset, true, anchorX, anchorY, w, h, this.dx, this.dy);
    }

    /** Moves the piece by ({@code dx}, {@code dy}) GUI pixels. */
    public Decor offset(int dx, int dy) {
        return new Decor(this.picture, this.over, this.outset, this.anchored, this.anchorX, this.anchorY, this.w,
                this.h, dx, dy);
    }

    public Picture picture() {
        return this.picture;
    }

    public boolean isOver() {
        return this.over;
    }

    /** Where it lands for a component at ({@code x}, {@code y}) of {@code w} by {@code h}. */
    public Box placed(int x, int y, int w, int h) {
        int bx = x - this.outset.left();
        int by = y - this.outset.top();
        int bw = w + this.outset.left() + this.outset.right();
        int bh = h + this.outset.top() + this.outset.bottom();
        if (this.anchored) {
            bx += Math.round((bw - this.w) * this.anchorX);
            by += Math.round((bh - this.h) * this.anchorY);
            bw = this.w;
            bh = this.h;
        }
        return new Box("decor", bx + this.dx, by + this.dy, bw, bh);
    }

    public void draw(Draw d, int x, int y, int w, int h) {
        if (this.picture == null) {
            return;
        }
        Box b = placed(x, y, w, h);
        this.picture.fill(d, b.x(), b.y(), b.w(), b.h(), 0xFFFFFFFF);
    }
}
