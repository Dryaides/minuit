package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Theme;

public record ThemedIcon(Icon icon, Currency currency) implements IconArt {

    public IconArt in(Theme theme) {
        IconArt art;
        if (this.currency != null && this.currency.icon() != null) {
            art = this.currency.icon();
        } else if (theme != null && theme.icons().containsKey(this.icon)) {
            art = theme.icon(this.icon);
        } else {
            art = this.icon.glyph16();
        }
        return new PlacedIcon(art, TipLayout.INLINE_ICON);
    }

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
        in(null).draw(d, x, y, color, alpha);
    }
}
