package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.ToastArt;
import dev.dryaides.minuit.widget.ToastSpec;

public enum GameToasts {
    GAME,
    VANILLA,
    THEMED;

    public static final ClientKey<GameToasts> KEY = ClientKey.named("gameToasts", GAME, true, GameToasts::parse)
            .askedAs(dev.dryaides.minuit.Feature.GAME_TOASTS, THEMED);

    public enum Kind {
        TASK,
        GOAL,
        CHALLENGE
    }

    private static volatile boolean served;

    public static GameToasts parse(String name) {
        if (name != null) {
            for (GameToasts m : values()) {
                if (m.name().equalsIgnoreCase(name)) {
                    return m;
                }
            }
        }
        return null;
    }

    public static void serve() {
        served = true;
    }

    public static boolean served() {
        return served;
    }

    public static ToastSpec advancement(String frameName, String name, IconArt icon) {
        return ToastSpec.of(frameName, name).icon(icon).millis(ToastSpec.DEFAULT_MS);
    }

    public static void drawAdvancement(Draw d, Theme theme, ToastSpec spec, Kind kind, int x, int y, long shownMs) {
        ToastArt.draw(d, theme != null ? theme : GameArea.TOASTS.look(), spec, x, y, shownMs,
                kind == Kind.CHALLENGE);
    }

    public static void drawAdvancement(Draw d, Theme theme, ToastSpec spec, Kind kind, int x, int y, long shownMs,
                                       double multiplier) {
        ToastArt.draw(d, theme != null ? theme : GameArea.TOASTS.look(), spec, x, y, shownMs,
                kind == Kind.CHALLENGE, Math.max(0L, (long) (ToastSpec.DEFAULT_MS * multiplier) - shownMs));
    }
}
