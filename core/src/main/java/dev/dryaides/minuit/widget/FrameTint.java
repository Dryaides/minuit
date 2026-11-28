package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;

final class FrameTint {

    static final float WEIGHT = 0.6F;

    private FrameTint() {
    }

    private static final java.util.Map<Palette, java.util.Map<Integer, Palette>> CACHE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static Palette of(Palette p, int argb) {
        if (argb == 0) {
            return p;
        }
        return CACHE.computeIfAbsent(p, k -> new java.util.concurrent.ConcurrentHashMap<>())
                .computeIfAbsent(argb, t -> build(p, t));
    }

    private static Palette build(Palette p, int argb) {
        int tint = argb | 0xFF000000;
        boolean solid = p.frame() >>> 24 == 0xFF && p.frameDark() >>> 24 == 0xFF;
        return Palette.builder(p)
                .set(Palette.Role.FRAME, solid ? mix(p.frame(), tint) : p.frame())
                .set(Palette.Role.FRAME_DARK, solid ? mix(p.frameDark(), tint) : p.frameDark())
                .set(Palette.Role.FRAME_LIGHT, mix(p.frameLight(), tint))
                .set(Palette.Role.TRIM, mix(p.trim(), tint))
                .set(Palette.Role.SURFACE_EDGE, mix(p.surfaceEdge(), tint))
                .build();
    }

    static int edge(Palette p, int argb) {
        return argb == 0 ? p.surfaceEdge() : mix(p.surfaceEdge(), argb | 0xFF000000);
    }

    private static int mix(int base, int tint) {
        int a = base >>> 24;
        return Shapes.mix(base | 0xFF000000, tint, WEIGHT) & 0xFFFFFF | (a == 0 ? 0xFF : a) << 24;
    }
}
