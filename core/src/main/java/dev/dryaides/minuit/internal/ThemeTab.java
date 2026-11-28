package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.draw.AtlasIcon;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.FullScreen;
import dev.dryaides.minuit.widget.ItemArt;

/**
 * The small tab that opens the theme page, sticking out of a kit screen's top left edge like the
 * creative inventory's tabs. The host draws it before the panel, so the panel's frame covers its
 * foot. When the panel leaves no room above it, the tab sticks out of the left edge instead; with no room on
 * either side, it sits closed inside the panel's header.
 */
@Internal
public final class ThemeTab {

    /** Across and out of the edge, foot included. */
    public static final int ACROSS = 37;
    public static final int OUT = 16;
    public static final int FOOT = 3;
    static final int INSET = 6;
    static final String WORD = "minuit";
    private static final IconArt LOGO = new AtlasIcon("minuit:textures/gui/theme_tab.png", 0, 0, 11, 11, 11, 11);

    private ThemeTab() {
    }

    /**
     * True for a panel with no room above it nor left of it, an edge-to-edge screen: the tab then sits closed inside
     * the panel's header, and the host draws it after the panel.
     */
    public static boolean inHeader(Box panel) {
        return panel.x() < OUT - FOOT && panel.y() < OUT - FOOT;
    }

    /** Where the tab sits for a panel at {@code panel}. */
    public static Box at(Box panel) {
        if (inHeader(panel)) {
            return new Box("theme tab", panel.x() + INSET, panel.y() + (FullScreen.HEADER - (OUT - FOOT)) / 2, ACROSS,
                    OUT - FOOT);
        }
        if (panel.y() >= OUT - FOOT) {
            return new Box("theme tab", panel.x() + INSET, panel.y() - OUT + FOOT, ACROSS, OUT);
        }
        return new Box("theme tab", panel.x() - OUT + FOOT, panel.y() + INSET, OUT, ACROSS);
    }

    /** The part of the tab that takes a click: what the panel does not cover. */
    public static boolean isOver(Box panel, double mx, double my) {
        return at(panel).contains(mx, my) && (inHeader(panel) || !panel.contains(mx, my));
    }

    /**
     * Where the tab sits on the top edge of a container screen minuit does not draw, the screen's
     * corner at {@code left}, {@code top}: whole and resting on the edge, since that screen's frame
     * covers no foot.
     */
    public static Box onEdge(int left, int top) {
        return new Box("theme tab", left + INSET, top - OUT + FOOT, ACROSS, OUT - FOOT);
    }

    /** Draws a tab at {@code tab} from {@link #onEdge}, closed on every side. */
    public static void drawOnEdge(Draw d, Theme theme, Box tab, boolean over) {
        theme.frame().panel(d, theme.palette(), tab.x(), tab.y(), tab.w(), tab.h());
        face(d, theme, tab.x() + 1, tab.y() + 1, tab.w() - 2, tab.h() - 2, true, over, 1);
    }

    public static void draw(Draw d, Theme theme, Box panel, int mx, int my) {
        Box tab = at(panel);
        if (inHeader(panel)) {
            drawOnEdge(d, theme, tab, isOver(panel, mx, my));
            return;
        }
        Palette p = theme.palette();
        theme.frame().panel(d, p, tab.x(), tab.y(), tab.w(), tab.h());
        boolean above = tab.y() < panel.y();
        int shownW = above ? tab.w() : tab.w() - FOOT;
        int shownH = above ? tab.h() - FOOT : tab.h();
        face(d, theme, tab.x() + 1, tab.y() + 1, above ? shownW - 2 : shownW - 1, above ? shownH - 1 : shownH - 2,
                above, isOver(panel, mx, my), 0);
    }

    private static void face(Draw d, Theme theme, int faceX, int faceY, int faceW, int faceH, boolean above, boolean over, int lift) {
        Palette p = theme.palette();
        IconArt themed = theme.icon(Icon.PALETTE);
        if (themed != Icon.PALETTE.glyph() && themed != Icon.PALETTE.glyph16()) {
            float s = ItemArt.scale(d, themed, Math.min(faceW, faceH));
            int w = Math.round(themed.width() * s);
            int h = Math.round(themed.height() * s);
            int ink = over ? p.accent() : p.text();
            if (s == 1F) {
                d.icon(themed, faceX + (faceW - w) / 2, faceY + (faceH - h) / 2, ink);
            } else {
                d.push(faceX + (faceW - w) / 2, faceY + (faceH - h) / 2, s);
                themed.draw(d, 0, 0, ink, 1F);
                d.pop();
            }
        } else if (above) {
            d.text(WORD, faceX + (faceW - d.width(WORD) + 1) / 2, faceY + (faceH - 7) / 2 - lift, over ? p.accent() : p.text());
        } else if (d.pushTurnedPose(faceX + (faceW - 7) / 2, faceY + (faceH + d.width(WORD) - 1) / 2,
                (float) (-Math.PI / 2), 1F, 1F)) {
            d.text(WORD, 0, 0, over ? p.accent() : p.text());
            d.popTurned();
        } else {
            // A renderer that cannot turn its pose gets the clock. A texture takes no tint: the clock dims at rest and lights up under the pointer instead.
            LOGO.draw(d, faceX + (faceW - LOGO.width()) / 2, faceY + (faceH - LOGO.height()) / 2, 0, over ? 1F : 0.8F);
        }
    }
}
