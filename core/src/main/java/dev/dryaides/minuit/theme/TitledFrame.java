package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.widget.TitleFont;
import dev.dryaides.minuit.internal.DelegatingFrameStyle;

final class TitledFrame extends DelegatingFrameStyle {
    private final TitleFont font;

    TitledFrame(FrameStyle base, TitleFont font) {
        super(base);
        this.font = font;
    }

    FrameStyle base() {
        return this.base;
    }

    @Override
    public TitleFont titleFont() {
        return this.font;
    }
}
