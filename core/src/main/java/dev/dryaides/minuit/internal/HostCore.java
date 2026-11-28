package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.ThemeTab;
import dev.dryaides.minuit.internal.TipDelay;
import dev.dryaides.minuit.internal.compat.ViewerSurface;
import dev.dryaides.minuit.internal.port.KeyStroke;
import dev.dryaides.minuit.internal.port.Platform;

import java.util.List;
import java.util.function.BooleanSupplier;

public class HostCore {

    private final Object screen;
    private final TipDelay tip = new TipDelay();
    private long lastFrame;
    private final GamepadInput pad = new GamepadInput();
    private boolean away;
    private BooleanSupplier themeTab = () -> true;
    private ViewerSurface viewers = () -> true;

    public HostCore(Object screen) {
        this.screen = screen;
    }

    public void themeTab(BooleanSupplier shows) {
        this.themeTab = shows;
    }

    public void viewers(ViewerSurface surface) {
        this.viewers = surface;
    }

    public ViewerSurface viewers() {
        return this.viewers;
    }

    public void init() {
        Platform.plugIn();
        this.away = false;
    }

    public float frame() {
        long now = BaseComponent.clock().getAsLong();
        float delta = this.lastFrame == 0 ? 1F : Math.min(5F, (now - this.lastFrame) / 50F);
        this.lastFrame = now;
        return delta;
    }

    public void drawTab(Draw d, Theme theme, Box panel, int mx, int my) {
        if (this.themeTab.getAsBoolean()) {
            ThemeTab.draw(d, theme, panel, mx, my);
        }
    }

    public void drawTabTip(Draw d, Box panel, int mx, int my) {
        drawTabTip(d, null, panel, mx, my);
    }

    public void drawTabTip(Draw d, Theme theme, Box panel, int mx, int my) {
        boolean over = this.themeTab.getAsBoolean() && ThemeTab.isOver(panel, mx, my);
        this.tip.draw(d, theme, over ? List.of(Platform.words().get("minuit.picker.title")) : null, mx, my);
    }

    public boolean keyPressed(PanelComponent panel, KeyStroke stroke) {
        return KeyRouter.press(panel, stroke, Platform.keyCodes());
    }

    public boolean gamepad(PanelComponent panel, long nowMs, boolean[] buttons, float[] axes) {
        boolean close = false;
        for (GamepadInput.Event e : this.pad.update(nowMs, buttons, axes)) {
            if (e.key() == InputKey.ESCAPE) {
                close = true;
            } else if (panel != null) {
                panel.keyPressed(e.key(), e.shift());
            }
        }
        return close;
    }

    public boolean keyReleased(PanelComponent panel, KeyStroke stroke) {
        return KeyRouter.release(panel, stroke);
    }

    public boolean clickTab(Theme theme, Box panel, double mx, double my) {
        if (!this.themeTab.getAsBoolean() || !ThemeTab.isOver(panel, mx, my)) {
            return false;
        }
        BaseComponent.click();
        this.away = true;
        Platform.screens().openThemePage(this.screen, theme.id());
        return true;
    }

    public boolean away() {
        return this.away;
    }
}
