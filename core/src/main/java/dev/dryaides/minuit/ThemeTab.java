package dev.dryaides.minuit;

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
    /** The part under the panel's frame. */
    static final int FOOT = 3;
    /** From the panel's corner to the tab. */
    static final int INSET = 6;
    /** The word on a tab above the panel: a proper name, the same in every language, so the tab keeps one width. */
    static final String WORD = "minuit";
    /** minuit's clock, on a tab beside the panel where the word does not fit. */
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
        // The closed tab's face is one row shorter than an open one's, which rounds the word a row low.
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
        // Face inside the frame's 1 px outline; the panel's own frame closes the foot side.
        face(d, theme, tab.x() + 1, tab.y() + 1, above ? shownW - 2 : shownW - 1, above ? shownH - 1 : shownH - 2,
                above, isOver(panel, mx, my), 0);
    }

    private static void face(Draw d, Theme theme, int faceX, int faceY, int faceW, int faceH, boolean above, boolean over, int lift) {
        Palette p = theme.palette();
        IconArt themed = theme.icon(Icon.PALETTE);
        if (themed != Icon.PALETTE.glyph()) {
            // A theme's art taller than the face, a 16x16 palette, shrinks by the place rule instead of spilling out.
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
        } else {
            // A texture takes no tint: the clock dims at rest and lights up under the pointer instead.
            LOGO.draw(d, faceX + (faceW - LOGO.width()) / 2, faceY + (faceH - LOGO.height()) / 2, 0, over ? 1F : 0.8F);
        }
    }
}
