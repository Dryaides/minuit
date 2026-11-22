package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.IconArt;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.ToastArt;
import dev.dryaides.minuit.ToastSpec;

/**
 * Who draws toasts, the player's choice for the whole game, as {@link ItemTips} is for tooltips. {@link #GAME}:
 * minuit leaves the game's toasts to the game, and draws its own toasts in their mod's theme. {@link #VANILLA}:
 * every toast minuit draws sits on the game's toast card in the game's colours, whatever the theme. {@link #THEMED}:
 * the game's advancement toasts wear the theme of minuit's own page, and minuit's toasts their mod's theme.
 *
 * <p>Only the drawing changes: the toast stays the game's object in the game's stack, so its slide, slot, time,
 * sounds and Notification Time are the game's. Other mods' toast classes are never touched.
 */
public enum GameToasts {
    GAME,
    VANILLA,
    THEMED;

    /** The three frames of an advancement. */
    public enum Kind {
        TASK,
        GOAL,
        CHALLENGE
    }

    private static volatile boolean served;

    /** The mode saved as {@code name}, case aside; null for an unknown name. */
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

    /** Called at client start by a port that draws the game's advancement toasts; the theme page then shows the row. */
    public static void serve() {
        served = true;
    }

    public static boolean served() {
        return served;
    }

    /**
     * The game's advancement toast as a spec: the frame's name ("Challenge Complete!") as the title, the
     * advancement's name as the body, its icon (null for none). The game times the toast itself.
     */
    public static ToastSpec advancement(String frameName, String name, IconArt icon) {
        return ToastSpec.of(frameName, name).icon(icon).millis(ToastSpec.DEFAULT_MS);
    }

    /**
     * Draws an advancement toast at {@code x, y} in {@code theme}, or in the theme of minuit's own page for null,
     * {@code shownMs} after it came in. A challenge carries the accent stripe; its sound stays the game's.
     */
    public static void drawAdvancement(Draw d, Theme theme, ToastSpec spec, Kind kind, int x, int y, long shownMs) {
        ToastArt.draw(d, theme != null ? theme : Themes.byId(ContainerTab.THEME_ID), spec, x, y, shownMs,
                kind == Kind.CHALLENGE);
    }

    /**
     * As {@link #drawAdvancement(Draw, Theme, ToastSpec, Kind, int, int, long)}, leaving as the player chose
     * ({@link ToastLeave}) at the game's advancement time, {@link ToastSpec#DEFAULT_MS} times the Notification Time
     * {@code multiplier}. The stack's clock keeps running while it slides the toast out, so the card stays gone.
     */
    public static void drawAdvancement(Draw d, Theme theme, ToastSpec spec, Kind kind, int x, int y, long shownMs,
                                       double multiplier) {
        ToastArt.draw(d, theme != null ? theme : Themes.byId(ContainerTab.THEME_ID), spec, x, y, shownMs,
                kind == Kind.CHALLENGE, Math.max(0L, (long) (ToastSpec.DEFAULT_MS * multiplier) - shownMs));
    }
}
