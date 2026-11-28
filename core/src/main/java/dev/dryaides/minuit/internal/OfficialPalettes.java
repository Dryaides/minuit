package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class OfficialPalettes {
    private static final Set<Palette> OFFICIAL = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private OfficialPalettes() {
    }

    public static Palette mark(Palette p) {
        if (p != null) {
            OFFICIAL.add(p);
        }
        return p;
    }

    public static boolean is(Palette p) {
        return p != null && OFFICIAL.contains(p);
    }

    public static Palette derive(Palette from, Palette derived) {
        return is(from) ? mark(derived) : derived;
    }
}
