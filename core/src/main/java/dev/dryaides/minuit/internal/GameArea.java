package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.client.MinuitClient;

public enum GameArea {
    MENUS("Menus"),
    INVENTORIES("Inventories"),
    HUD("Hud"),
    CHAT("Chat"),
    PLAYER_LIST("PlayerList"),
    TOOLTIPS("Tooltips"),
    TOASTS("Toasts");

    public record Pick(ThemeChoice choice, boolean off) {
        public static final Pick MAIN = new Pick(null, false);
        public static final Pick OFF = new Pick(null, true);

        public static Pick of(ThemeChoice choice) {
            return choice == null ? MAIN : new Pick(choice, false);
        }

        static Pick read(Object plain) {
            if ("main".equals(plain)) {
                return MAIN;
            }
            if ("off".equals(plain)) {
                return OFF;
            }
            ThemeChoice c = ClientConfigFile.choiceOf(plain);
            return c == null ? null : new Pick(c, false);
        }

        static Object write(Pick pick) {
            return pick.choice != null ? ClientConfigFile.plainOf(pick.choice) : pick.off ? "off" : "main";
        }
    }

    public final ClientKey<Pick> key;

    GameArea(String name) {
        this.key = new ClientKey<>("area" + name, Pick.MAIN, true, Pick::read, Pick::write);
    }

    public boolean drawsSprites() {
        return this == MENUS || this == INVENTORIES || this == HUD;
    }

    public boolean wholeGame() {
        return this != TOOLTIPS && this != TOASTS;
    }

    private static final GameArea[] ALL = values();
    private static volatile Theme[] themes;
    private static volatile int generation = -1;

    public Theme theme() {
        int now = ThemeGeneration.get();
        Theme[] all = themes;
        if (all == null || generation != now) {
            all = new Theme[ALL.length];
            boolean on = MinuitClient.wholeGame();
            for (GameArea a : ALL) {
                all[a.ordinal()] = a.resolve(on);
            }
            themes = all;
            generation = now;
        }
        return all[ordinal()];
    }

    public Theme look() {
        Theme t = theme();
        return t != null ? t : main();
    }

    public Palette palette() {
        Theme t = theme();
        return t == null ? null : t.palette();
    }

    private Theme resolve(boolean wholeGameOn) {
        if (wholeGame() && !wholeGameOn) {
            return null;
        }
        Pick pick = MinuitClient.areaPick(this);
        if (pick == null || pick.choice == null) {
            return pick != null && pick.off && wholeGame() ? null : main();
        }
        return Themes.resolve(Themes.registered(ContainerTab.THEME_ID), pick.choice);
    }

    public static Theme main() {
        return Themes.byId(ContainerTab.THEME_ID);
    }
}
