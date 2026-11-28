package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.HashMap;
import java.util.Map;

final class CellEffects<T> {
    private final EffectSet declared = new EffectSet();
    private final Map<T, EffectSet> live = new HashMap<>();
    int maxLift;
    int liftedTop;
    int liftedBottom;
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

    void frame() {
        this.maxLift = 0;
        this.outward = false;
    }

    void clear() {
        this.live.clear();
    }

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

    EffectSet of(T item) {
        return this.live.get(item);
    }

    static void begin(Draw d, Theme theme, EffectSet s, Box cell) {
        if (s != null && s.lift > 0) {
            d.nextLayer();
            theme.frame().dropShadow(d, theme.palette(), cell.x(), cell.y(), cell.w(), cell.h(), s.lift);
            d.push(0F, -s.lift, 1F);
        }
    }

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
