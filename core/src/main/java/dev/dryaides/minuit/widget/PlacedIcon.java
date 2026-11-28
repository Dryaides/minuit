package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.internal.TipLayout;

public record PlacedIcon(IconArt art, int room) implements IconArt {

    @Override
    public int width() {
        return TipLayout.INLINE_ICON;
    }

    @Override
    public int height() {
        return TipLayout.INLINE_ICON;
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        float s = ItemArt.scale(d, this.art, this.room);
        int w = Math.round(this.art.width() * s);
        int h = Math.round(this.art.height() * s);
        int left = x + (TipLayout.INLINE_ICON - w) / 2;
        int top = y + (TipLayout.INLINE_ICON - h) / 2;
        if (s == 1F) {
            this.art.draw(d, left, top, color, alpha);
        } else {
            d.push(left, top, s);
            this.art.draw(d, 0, 0, color, alpha);
            d.pop();
        }
    }
}
