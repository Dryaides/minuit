package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.internal.GlassFrame;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class Faded {
    private static final int PLANS = 128;
    private static final Map<List<Object>, int[]> CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<List<Object>, int[]> eldest) {
            return size() > PLANS;
        }
    };

    private Faded() {
    }

    public static float draw(Draw d, int x, int y, float alpha, List<Object> key, Consumer<Draw> part) {
        if (alpha <= 0F) {
            return 0F;
        }
        int[] plan;
        synchronized (CACHE) {
            plan = CACHE.get(key);
        }
        if (plan == null) {
            plan = GlassFrame.flatten(part);
            synchronized (CACHE) {
                CACHE.put(key, plan);
            }
        }
        if (plan.length == 0) {
            float shown = Math.min(alpha, 1F);
            d.push(x, y, 1F);
            d.pushAlpha(shown);
            part.accept(d);
            d.popAlpha();
            d.pop();
            return shown;
        }
        float shown = Math.min(alpha, 1F);
        // Faded by the draw's opacity, not by the colour: the colour inspector records each fill's colour unfaded.
        d.pushAlpha(shown);
        for (int i = 1; i < plan.length; i += 5) {
            int c = plan[i + 4];
            if (Math.round((c >>> 24) * d.alpha()) > 0) {
                d.fill(x + plan[i], y + plan[i + 1], x + plan[i + 2], y + plan[i + 3], c);
            }
        }
        d.popAlpha();
        return shown;
    }
}
