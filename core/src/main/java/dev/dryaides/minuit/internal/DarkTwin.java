package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class DarkTwin {
    private static final Map<Palette, Palette> TWINS = new ConcurrentHashMap<>();

    private DarkTwin() {
    }

    public static void pair(Palette light, Palette dark) {
        if (light != null && dark != null && !light.equals(dark)) {
            TWINS.put(light, dark);
        }
    }

    public static Palette of(Palette p) {
        return TWINS.getOrDefault(p, p);
    }
}
