package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.BaseComponent;

// The game draws every frame and never takes it; a host that draws on demand does.
public final class Redraw {

    private static boolean asked;

    private Redraw() {
    }

    public static void ask() {
        asked = true;
    }

    public static boolean take() {
        boolean was = asked;
        asked = false;
        return was;
    }

    public static long quietClock() {
        boolean was = asked;
        long now = BaseComponent.clock().getAsLong();
        asked = was;
        return now;
    }
}
