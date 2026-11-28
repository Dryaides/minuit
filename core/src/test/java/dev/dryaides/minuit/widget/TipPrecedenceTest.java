package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Palette;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** idle-mc's shop card, folded into minuit's tips. */
class TipPrecedenceTest {

    /** Every glyph 6 px wide, as in RichTextTest. */
    private static final Draw FIXED = new Draw() {
        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
        }

        @Override
        public int width(String text) {
            return 6 * text.codePointCount(0, text.length());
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
    };

    /**
     * idle-mc's burn card (ShopPanel.drawCard): header 20 + bold "Furnace" (7 glyphs x 7 px) + badge "x3" (12 + 6)
     * + 6 gap = 93 wide; icon header 18 + rule block 6 + one line 10 - 2 = 32 high.
     */
    @Test
    void theBurnCardKeepsIdleMcMetrics() {
        Tip burn = Tip.card().icon(ItemView.of("minecraft:furnace")).title("Furnace").badge("x3").rule()
                .row(Span.of("Value", Palette.Role.TEXT_SOFT), Span.of("x1.5", Palette.Role.ACCENT)).build();
        TipLayout layout = TipLayout.of(FIXED, burn, null);
        assertEquals(93, layout.w);
        assertEquals(32, layout.h);
    }

    /**
     * The tier line of refs/tooltips/rich_tooltip_set_bonus.png: its wrapped text hangs under the text, right of
     * the chip, and no step of any row leaves the card.
     */
    @Test
    void aTierLineHangsAfterItsChip() {
        Tip tier = Tip.card().line(Span.chip("4", Palette.Role.GOOD),
                Span.of(" +20% Max Health, Kills heal 2.1% of your health", Palette.Role.TEXT_SOFT)).build();
        TipLayout t = TipLayout.of(FIXED, tier, null);
        int chipRight = -1;
        int textStart = Integer.MAX_VALUE;
        int secondRow = Integer.MAX_VALUE;
        for (int i = 0; i < t.kind.length; i++) {
            if (t.kind[i] == TipLayout.FILL) {
                chipRight = t.as[i];
            } else if (t.ys[i] == 0 && !((String) t.objs[i]).isBlank() && !"4".equals(t.objs[i])) {
                textStart = Math.min(textStart, t.xs[i]);
            } else if (t.ys[i] == TipLayout.PITCH) {
                secondRow = Math.min(secondRow, t.xs[i]);
            }
            int right = switch (t.kind[i]) {
                case TipLayout.FILL -> t.as[i];
                case TipLayout.TEXT -> t.xs[i] + FIXED.styledWidth((String) t.objs[i], t.bs[i]);
                default -> t.xs[i];
            };
            assertTrue(t.xs[i] >= 0 && right <= t.w, "step " + i + " inside the card");
        }
        assertTrue(t.h > TipLayout.PITCH, "the line wraps at 190");
        assertTrue(chipRight > 0 && secondRow >= chipRight, "second row right of the chip");
        assertEquals(textStart, secondRow, "second row under the first row's text");
    }

    private static final Tip CARD =Tip.card().title("Furnace").badge("x3").rule()
            .row(Span.of("Value", Palette.Role.TEXT_SOFT), Span.of("12", Palette.Role.ACCENT)).build();

    /** idle-mc's shop: a row shows the panel's card, and a button drawn on that row shows its own tip instead. */
    @Test
    void aWidgetTipWinsOverThePanelCard() {
        PanelComponent shop = new PanelComponent(null, null, 0, 0) {
            {
                add(new ButtonComponent(new Box("burn", 60, 0, 20, 20), "Burn", () -> {
                })).tooltip("Burn all");
            }

            @Override
            public Tip tipAt(double mx, double my) {
                Tip own = super.tipAt(mx, my);
                return own != null ? own : my < 20 ? CARD : null;
            }

            @Override
            public int width() {
                return 100;
            }

            @Override
            public int height() {
                return 40;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        assertEquals(Tip.of("Burn all"), shop.tipAt(65, 5), "over the button");
        assertEquals(CARD, shop.tipAt(10, 5), "over the row, off the button");
    }
}
