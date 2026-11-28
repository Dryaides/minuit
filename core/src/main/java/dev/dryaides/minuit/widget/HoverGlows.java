package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.internal.Redraw;
import java.util.HashMap;
import java.util.Map;

final class HoverGlows<T> {

    private final Map<T, Float> lit = new HashMap<>();
    private long last;
    private long dt = -1;

    void frame(long now) {
        this.dt = this.last == 0 ? -1 : now - this.last;
        this.last = now;
    }

    float of(T item, boolean hovered) {
        float now = BaseComponent.glow(this.lit.getOrDefault(item, 0F), hovered, this.dt);
        if (now != (hovered ? 1F : 0F)) {
            Redraw.ask();
        }
        if (now == 0F) {
            this.lit.remove(item);
        } else {
            this.lit.put(item, now);
        }
        return now;
    }

    float peek(T item) {
        return this.lit.getOrDefault(item, 0F);
    }
}
