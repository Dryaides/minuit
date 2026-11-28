package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.internal.TipLayout;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Stat lines in the game's own box take the game's format colours (ChatFormatting GRAY AAAAAA, WHITE, GREEN 55FF55,
 * RED FF5555), the inks of the reference tooltip_rpg_stats_vanilla_frame_icons_owner_2026-11-15.png.
 */
class TipStatTest {
    static final class Font extends Draw {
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

    static int textInk(TipLayout l, String text) {
        for (int i = 0; i < l.kind.length; i++) {
            if (l.kind[i] == TipLayout.TEXT && text.equals(l.objs[i])) {
                return l.colors[i] & 0xFFFFFF;
            }
        }
        fail("no text " + text);
        return 0;
    }

    @Test
    void gameBoxInksFollowTheSign() {
        Tip tip = Tip.card()
                .stat(TipStat.of("Defense", "+15"))
                .stat(TipStat.of("Speed", "-20"))
                .stat(TipStat.of("Damage", "3-5"))
                .stat(TipStat.of("Class", "Mage"))
                .build();
        TipLayout l = TipLayout.of(new Font(), tip, null);
        assertEquals(0xAAAAAA, textInk(l, "Defense"));
        assertEquals(0x55FF55, textInk(l, "+15"));
        assertEquals(0xFF5555, textInk(l, "-20"));
        assertEquals(0xFFFFFF, textInk(l, "3-5"));
        assertEquals(0xFFFFFF, textInk(l, "Mage"));
    }

    @Test
    void passMarkIsTheCheckInTheBonusInk() {
        Tip tip = Tip.card().stat(TipStat.of("Class", "Warrior").mark(true)).build();
        TipLayout l = TipLayout.of(new Font(), tip, null);
        for (int i = 0; i < l.kind.length; i++) {
            if (l.kind[i] == TipLayout.HALF_ICON) {
                assertSame(Icon.CHECK.glyph16(), ((PlacedIcon) l.objs[i]).art());
                assertEquals(0x55FF55, l.colors[i] & 0xFFFFFF);
                return;
            }
        }
        fail("no mark");
    }
}
