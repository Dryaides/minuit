package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.internal.ThemeTab;
import dev.dryaides.minuit.internal.TipDelay;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.internal.port.Platform;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ContainerTab {

    public static final ClientKey<ClientConfigFile.TabPlace> KEY = new ClientKey<>("containerTab",
            ClientConfigFile.TabPlace.DEFAULT, true,
            v -> v instanceof java.util.Map<?, ?> ? new ClientConfigFile.TabPlace(
                    !(ClientKey.field(v, "shown") instanceof Boolean shown) || shown,
                    ClientKey.field(v, "offsetX") instanceof Number x ? x.intValue() : 0,
                    ClientKey.field(v, "offsetY") instanceof Number y ? y.intValue() : 0) : null,
            t -> {
                java.util.Map<String, Object> o = new java.util.LinkedHashMap<>();
                o.put("shown", t.shown());
                o.put("offsetX", t.offsetX());
                o.put("offsetY", t.offsetY());
                return o;
            }).askedAs(Feature.THEME_TAB, new ClientConfigFile.TabPlace(true, 0, 0));

    public static final String THEME_ID = "minuit";
    /** A click counts only on a tab drawn this recently: a screen that skipped its frame (the recipe book over a narrow inventory) shows no tab. */
    static final long DRAWN_MS = 250;

    private static final TipDelay TIP = new TipDelay();
    /** Weak: a closed screen holds its menu, the player and the level, and must not outlive the screen stack because of the tab. */
    private static WeakReference<Object> drawnOn = new WeakReference<>(null);
    private static long drawnAt;
    private static WeakReference<Object> away = new WeakReference<>(null);

    private static final List<Class<?>> HIDDEN_CLASSES = new CopyOnWriteArrayList<>();
    private static final List<String> HIDDEN_PACKAGES = new CopyOnWriteArrayList<>();

    private ContainerTab() {
    }

    public static void hideOn(Class<?> screenClass) {
        HIDDEN_CLASSES.add(screenClass);
    }

    public static void hideIn(String packagePrefix) {
        HIDDEN_PACKAGES.add(packagePrefix.endsWith(".") ? packagePrefix : packagePrefix + ".");
    }

    static boolean hiddenOn(Object screen) {
        for (Class<?> c : HIDDEN_CLASSES) {
            if (c.isInstance(screen)) {
                return true;
            }
        }
        String name = screen.getClass().getName();
        for (String prefix : HIDDEN_PACKAGES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    public static Box at(ClientConfigFile.TabPlace place, int left, int top) {
        if (!place.shown()) {
            return null;
        }
        Box tab = ThemeTab.onEdge(left + place.offsetX(), top + place.offsetY());
        return tab.y() < 0 ? null : tab;
    }

    public static void draw(Object screen, Draw d, int originX, int originY, int left, int top, int mx, int my) {
        if (!MinuitClient.on(Feature.THEME_TAB)) {
            return;
        }
        Box tab = hiddenOn(screen) ? null : at(MinuitClient.containerTab(), left, top);
        if (tab == null) {
            return;
        }
        drawnOn = new WeakReference<>(screen);
        drawnAt = BaseComponent.clock().getAsLong();
        ThemeTab.drawOnEdge(d, GameArea.INVENTORIES.look(),
                new Box(tab.name(), tab.x() - originX, tab.y() - originY, tab.w(), tab.h()), tab.contains(mx, my));
    }

    public static void drawTip(Object screen, Draw d, int left, int top, int mx, int my) {
        if (!MinuitClient.on(Feature.THEME_TAB)) {
            return;
        }
        TIP.draw(d, over(screen, left, top, mx, my) ? List.of(Platform.words().get("minuit.picker.title")) : null, mx, my);
    }

    public static boolean click(Object screen, int left, int top, double mx, double my) {
        if (!MinuitClient.on(Feature.THEME_TAB) || !over(screen, left, top, mx, my)) {
            return false;
        }
        BaseComponent.click();
        away = new WeakReference<>(screen);
        Platform.screens().openThemePage(screen, THEME_ID);
        return true;
    }

    /**
     * True once for the {@code removed} of a screen the tab left for the theme page: the screen comes
     * back from it, so it keeps its menu open, as a minuit container screen does.
     */
    public static boolean leaving(Object screen) {
        if (screen == null || away.get() != screen) {
            return false;
        }
        away = new WeakReference<>(null);
        return true;
    }

    static boolean over(Object screen, int left, int top, double mx, double my) {
        if (screen != drawnOn.get() || BaseComponent.clock().getAsLong() - drawnAt > DRAWN_MS) {
            return false;
        }
        Box tab = at(MinuitClient.containerTab(), left, top);
        return tab != null && tab.contains(mx, my);
    }
}
