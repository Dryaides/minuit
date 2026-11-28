package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.Themes;

public final class InlineKeys implements IconArt {
    public final InputLine line;

    InlineKeys(InputLine line) {
        this.line = line;
    }

    @Override
    public int width() {
        return this.line.width();
    }

    @Override
    public int height() {
        return this.line.height();
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        this.line.draw(d, Themes.VANILLA, x, y, color);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof InlineKeys k && k.line.equals(this.line);
    }

    @Override
    public int hashCode() {
        return this.line.hashCode();
    }
}
