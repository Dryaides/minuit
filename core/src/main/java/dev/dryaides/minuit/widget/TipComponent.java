package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;

/** A component inside a {@link Tip}, from {@link Tip.Builder#component}. */
record TipComponent(BaseComponent component) implements TipPart {

    private static final int AWAY = Integer.MIN_VALUE / 2;

    @Override
    public int width(Draw d) {
        return this.component.w;
    }

    @Override
    public int height(Draw d) {
        return this.component.h;
    }

    @Override
    public void draw(Draw d, int x, int y, int w, TipInk ink) {
        Theme theme = ink.theme() != null ? ink.theme() : Themes.VANILLA;
        d.push(x - this.component.x, y - this.component.y, 1F);
        this.component.draw(d, theme, AWAY, AWAY, 1F);
        d.pop();
    }
}
