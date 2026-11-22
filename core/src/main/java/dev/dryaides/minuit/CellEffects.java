package dev.dryaides.minuit;

import java.util.HashMap;
import java.util.Map;

/**
 * The effects a grid or a list declared for each of its cells: the same runners as a widget's, one set per item while
 * it is in a state or easing out of one, drawn around the cell's renderer. The cell's box never moves.
 */
final class CellEffects<T> {
    private final EffectSet declared = new EffectSet();
    private final Map<T, EffectSet> live = new HashMap<>();
    /** The most lifted cell at the last frame, and its lift; 0 when none is lifted. */
    int maxLift;
    int liftedTop;
    int liftedBottom;
    /** True when a cell drew an outline, a glow or a grow at the last frame. */
    boolean outward;

    void set(On on, Effect[] effects) {
        this.declared.set(on, effects == null ? new Effect[0] : effects);
        this.live.clear();
    }

    boolean empty() {
        return this.declared.empty();
    }

    int bleedTop() {
        return this.declared.bleedTop();
    }

    int bleedBottom() {
        return this.declared.bleedBottom();
    }

    Insets bleed() {
        return this.declared.bleed();
    }

    /** Starts a frame. */
    void frame() {
        this.maxLift = 0;
        this.outward = false;
    }

    /** Forgets the items' runners: the items changed. */
    void clear() {
        this.live.clear();
    }

    /** Steps {@code item}'s runners with the states {@code held} sets; null when it shows nothing. */
    EffectSet step(T item, Box cell, int held, FrameStyle frame, boolean jump, boolean bouncy, long now) {
        EffectSet s = this.live.get(item);
        if (s == null) {
            if (held == 0) {
                return null;
            }
            s = this.declared.fresh();
            this.live.put(item, s);
        }
        boolean moving = s.step(frame, held, jump, bouncy, now);
        if (held == 0 && !moving && !s.shows()) {
            this.live.remove(item);
            return null;
        }
        this.outward |= s.outward() > 0;
        if (s.lift > this.maxLift) {
            this.maxLift = s.lift;
            this.liftedTop = cell.y();
            this.liftedBottom = cell.y() + cell.h();
        }
        return s;
    }

    /** {@code item}'s runners as the last {@link #step} left them, or null. */
    EffectSet of(T item) {
        return this.live.get(item);
    }

    /** Before the cell's renderer: the shadow at the resting cell, then the face moved up by the lift. */
    static void begin(Draw d, Theme theme, EffectSet s, Box cell) {
        if (s != null && s.lift > 0) {
            d.nextLayer(); // the shadow may fall on a neighbour's words
            theme.frame().dropShadow(d, theme.palette(), cell.x(), cell.y(), cell.w(), cell.h(), s.lift);
            d.push(0F, -s.lift, 1F);
        }
    }

    /** After the cell's renderer: the tint over the face, then back to the resting place. */
    static void end(Draw d, Theme theme, EffectSet s, Box cell) {
        if (s == null) {
            return;
        }
        if (s.tint > 0F) {
            Palette p = theme.palette();
            theme.frame().plate(d, p, cell.x() + 1, cell.y() + 1, cell.w() - 2, cell.h() - 2, RowLook.tint(p, s.tint), 0);
        }
        EffectSet.drawRings(d, theme, s, cell.x(), cell.y(), cell.w(), cell.h());
        if (s.lift > 0) {
            d.pop();
        }
    }
}
