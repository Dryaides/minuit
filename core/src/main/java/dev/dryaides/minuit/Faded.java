package dev.dryaides.minuit;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A part drawn as one layer at an opacity: the family draws it into a recorder, every pixel's layers are blended
 * into one colour ({@link GlassFrame#flatten}), and the rects go out with their alpha scaled. Fading each fill on its
 * own would let the face show through the bevel rows and outline drawn over it; one layer fades the whole relief
 * evenly, so half the opacity is half the family's own contrast against what lies under it.
 *
 * <p>Solving the opacity per family so its strongest pixel stands at {@code R^t} of its full contrast ratio {@code R}
 * was tried on every family: it moved no pixel by more than 31/255 from the plain opacity, so the plain
 * opacity stays.
 */
final class Faded {
    private static final int PLANS = 128;
    private static final Map<List<Object>, int[]> CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<List<Object>, int[]> eldest) {
            return size() > PLANS;
        }
    };

    private Faded() {
    }

    /**
     * {@code part}, drawn at 0, 0, laid at x, y at {@code alpha} of its opacity; returns the opacity it was drawn at.
     * {@code key} names every argument of the part but the position. A part that draws text, an image or a clip
     * cannot be flattened (or one over the flatten cap) is drawn through {@link Draw#pushAlpha}, each layer faded on
     * its own, so its bevels let the backdrop through a little more than a flattened part's.
     */
    static float draw(Draw d, int x, int y, float alpha, List<Object> key, Consumer<Draw> part) {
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
        for (int i = 1; i < plan.length; i += 5) {
            int c = plan[i + 4];
            int a = Math.round((c >>> 24) * shown);
            if (a > 0) {
                d.fill(x + plan[i], y + plan[i + 1], x + plan[i + 2], y + plan[i + 3], Shapes.alpha(c, a));
            }
        }
        return shown;
    }
}
