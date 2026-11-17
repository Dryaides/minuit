package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.LayoutFindings;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Every text minuit cuts with "..." shows its full text as a tip on hover, with no opt-in. */
class CutTipsTest {
    private static final String LABEL = "Steps from the game's GUI Scale";

    /** A font of 6 px per character, so a 60 px box holds 10 characters. */
    private static final class Font extends Draw {
        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
        }

        @Override
        public int width(String text) {
            return 6 * text.length();
        }

        @Override
        public String cut(String text, int maxWidth) {
            return text.substring(0, Math.min(text.length(), maxWidth / 6));
        }

        @Override
        public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
        }

        @Override
        protected void pushPose(float x, float y, float scale) {
        }

        @Override
        protected void popPose() {
        }

        @Override
        public void scissor(int x0, int y0, int x1, int y1) {
        }

        @Override
        public void endScissor() {
        }

        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }
    }

    private static BaseComponent label(Box box) {
        return new BaseComponent(box) {
            @Override
            protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
                d.textFit(LABEL, box().x(), box().y(), box().w(), 0xFFFFFF);
            }
        };
    }

    private static PanelComponent panelWith(BaseComponent widget) {
        PanelComponent panel = new PanelComponent(Themes.MINIMALIST, (k, a) -> k, 0, 0) {
            {
                add(widget);
            }

            @Override
            public int width() {
                return 400;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        Draw d = new Font();
        panel.draw(d, 0, 0, 0F);
        return panel;
    }

    @Test
    void aLabelCutInANarrowBoxTipsItsFullTextOverTheDrawnBox() {
        PanelComponent panel = panelWith(label(new Box("l", 10, 20, 60, 9)));
        assertEquals(Tip.of(LABEL), panel.tipAt(10, 20), "top left of the drawn box");
        assertEquals(Tip.of(LABEL), panel.tipAt(69, 28), "bottom right pixel of the drawn box");
        assertNull(panel.tipAt(70, 24), "right of the 60 px box");
        assertNull(panel.tipAt(30, 29), "under the 9 px line");
    }

    @Test
    void theSameLabelInAWideBoxHasNoTip() {
        PanelComponent panel = panelWith(label(new Box("l", 10, 20, 300, 9)));
        assertNull(panel.tipAt(20, 24));
    }

    @Test
    void cutTipFalseRecordsNothing() {
        PanelComponent panel = panelWith(label(new Box("l", 10, 20, 60, 9)).cutTip(false));
        assertNull(panel.tipAt(20, 24));
    }

    @Test
    void aWrappedMessageCutOnItsLastLineTipsTheWholeMessageNotTheFragment() {
        String message = "The world was saved to a backup folder before the update ran, and the old copy stays there for thirty days";
        PanelComponent panel = panelWith(new AlertComponent(new Box("a", 10, 20, 120, 30), AlertComponent.Variant.INFO, "", message));
        int hits = 0;
        for (int y = 20; y < 50; y++) {
            for (int x = 10; x < 130; x++) {
                Tip tip = panel.tipAt(x, y);
                if (tip != null) {
                    assertEquals(Tip.of(message), tip);
                    hits++;
                }
            }
        }
        assertEquals(true, hits > 0, "the cut last line records a hover rect");
    }

    @Test
    void aCutTextIsOneFindingWithItsBoxAndLogsOncePerSession() {
        java.util.List<String> lines = new java.util.ArrayList<>();
        LayoutFindings.logTo(lines::add);
        LayoutFindings.forgetLogged();
        LayoutFindings.enable(true);
        try {
            PanelComponent panel = panelWith(label(new Box("l", 10, 20, 60, 9)));
            assertEquals(1, LayoutFindings.size());
            assertEquals(LABEL, LayoutFindings.full(0));
            assertEquals(LayoutFindings.CUT, LayoutFindings.kind(0));
            assertEquals(10F, LayoutFindings.box(0, 0));
            assertEquals(20F, LayoutFindings.box(0, 1));
            assertEquals(60F, LayoutFindings.box(0, 2));
            panel.draw(new Font(), 0, 0, 0F);
            assertEquals(1, LayoutFindings.size(), "the list is per frame");
            assertEquals(1, lines.size(), "the same text, box width, language and step logs once");
        } finally {
            LayoutFindings.enable(false);
        }
    }

    @Test
    void withTheSwitchOffNothingIsCollected() {
        LayoutFindings.enable(false);
        LayoutFindings.begin();
        panelWith(label(new Box("l", 10, 20, 60, 9)));
        assertEquals(0, LayoutFindings.size());
    }
}
