package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.GlassFrame;
import dev.dryaides.minuit.internal.GlassPalette;
import dev.dryaides.minuit.widget.Ink;
import dev.dryaides.minuit.internal.DelegatingFrameStyle;

import java.util.Arrays;

final class FaceStyle extends DelegatingFrameStyle {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final double FAINT = 3D;
    static int dim(int percent) {
        return Shapes.alpha(BLACK, Math.round(255 * Math.max(0, Math.min(100, percent)) / 100F));
    }

    static int bright(int dimPercent) {
        return GlassPalette.over(dim(dimPercent), WHITE);
    }

    private final float opacity;

    FaceStyle(FrameStyle base, float opacity) {
        super(base);
        this.opacity = opacity;
    }

    private void smooth(Draw d, Runnable part) {
        if (this.opacity <= 0F) {
            return;
        }
        d.pushAlpha(this.opacity);
        try {
            part.run();
        } finally {
            d.popAlpha();
        }
    }

    @Override
    public void panel(Draw d, Palette p, int x, int y, int w, int h) {
        if (this.base.smooth()) {
            smooth(d, () -> this.base.panel(d, p, x, y, w, h));
            return;
        }
        Faded.draw(d, x, y, this.opacity, Arrays.asList("face-panel", this.base, p, w, h),
                r -> this.base.panel(r, p, 0, 0, w, h));
    }

    @Override
    public void header(Draw d, Palette p, int x, int y, int w, int h) {
        if (this.base.smooth()) {
            smooth(d, () -> this.base.header(d, p, x, y, w, h));
            return;
        }
        Faded.draw(d, x, y, this.opacity, Arrays.asList("face-header", this.base, p, w, h),
                r -> this.base.header(r, p, 0, 0, w, h));
    }

    @Override
    public void section(Draw d, Palette p, int x, int y, int w, int h) {
        if (this.base.smooth()) {
            smooth(d, () -> this.base.section(d, p, x, y, w, h));
            return;
        }
        Faded.draw(d, x, y, this.opacity, Arrays.asList("face-section", this.base, p, w, h),
                r -> this.base.section(r, p, 0, 0, w, h));
    }

    @Override
    public void panelEdge(Draw d, Palette p, int x, int y, int w, int h, int thickness, int color) {
        if (this.base.smooth()) {
            smooth(d, () -> this.base.panelEdge(d, p, x, y, w, h, thickness, color));
            return;
        }
        Faded.draw(d, x, y, this.opacity, Arrays.asList("face-edge", this.base, p, w, h, thickness, color),
                r -> this.base.panelEdge(r, p, 0, 0, w, h, thickness, color));
    }

    static Palette palette(Palette p, FrameStyle frame, float opacity, int dimPercent) {
        return paletteOver(p, frame, opacity, bright(dimPercent));
    }

    static Palette paletteOver(Palette p, FrameStyle frame, float opacity, int bright) {
        int solid = face(frame, p);
        int face = Shapes.alpha(solid, Math.round((solid >>> 24) * opacity));
        int onWhite = GlassPalette.over(face, bright);
        int onBlack = GlassPalette.over(face, BLACK);
        return p.with(Palette.Role.TEXT, ink(p.text(), Ink.TEXT, onWhite, onBlack))
                .with(Palette.Role.TEXT_SOFT, ink(p.textSoft(), Ink.TEXT, onWhite, onBlack))
                .with(Palette.Role.TEXT_FAINT, ink(p.textFaint(), FAINT, onWhite, onBlack))
                .with(Palette.Role.DISABLED_TEXT, ink(p.disabledText(), FAINT, onWhite, onBlack));
    }

    static int face(FrameStyle frame, Palette p) {
        int[] plan = GlassFrame.flatten(r -> frame.panel(r, p, 0, 0, 64, 64));
        for (int i = 1; i < plan.length; i += 5) {
            if (plan[i] <= 32 && 32 < plan[i + 2] && plan[i + 1] <= 32 && 32 < plan[i + 3]) {
                return plan[i + 4];
            }
        }
        return p.surface();
    }

    private static double worst(int text, int onWhite, int onBlack) {
        return Math.min(Shapes.contrast(text, onWhite), Shapes.contrast(text, onBlack));
    }

    private static int ink(int text, double target, int onWhite, int onBlack) {
        if (worst(text, onWhite, onBlack) >= target + 0.1) {
            return text;
        }
        int mid = Shapes.mix(onWhite, onBlack, 0.5F);
        int own = Shapes.luminance(text) >= Shapes.luminance(mid) ? WHITE : BLACK;
        int[] sides = {own, own == WHITE ? BLACK : WHITE};
        for (int side : sides) {
            int c = text;
            for (int step = 0; step < 40; step++) {
                if (worst(c, onWhite, onBlack) >= target + 0.1) {
                    return c;
                }
                c = Shapes.mix(c, side, 0.15F);
            }
            if (worst(side, onWhite, onBlack) >= target) {
                return side;
            }
        }
        int best = worst(WHITE, onWhite, onBlack) >= worst(BLACK, onWhite, onBlack) ? WHITE : BLACK;
        return worst(best, onWhite, onBlack) > worst(text, onWhite, onBlack) ? best : text;
    }
}
