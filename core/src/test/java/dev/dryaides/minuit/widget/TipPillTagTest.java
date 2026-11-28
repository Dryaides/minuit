package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Palette;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Level pills and tag rows, as tooltip_badges_*_owner_2026-11-15.png show them. Font of 6 px a character. */
class TipPillTagTest {

    private static List<int[]> chips(TipLayout l) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < l.kind.length; i++) {
            if (l.kind[i] == TipLayout.FILL) {
                out.add(new int[] {l.xs[i], l.ys[i]});
            }
        }
        return out;
    }

    @Test
    void levelPillStartsRightAfterTheText() {
        Tip tip = Tip.card().line(Span.of("Sharpness ", Palette.Role.TEXT), Span.level("IV", 4, 5)).build();
        List<int[]> fills = chips(TipLayout.of(new TipStatTest.Font(), tip, null));
        assertEquals(1, fills.size());
        assertEquals(6 * "Sharpness ".length(), fills.get(0)[0]);
    }

    /** WCAG contrast: white on dark red is about 10:1, near-black on gold about 13:1, so those are the inks. */
    @Test
    void pillInkReadsOnItsFill() {
        Tip tip = Tip.card().tags(Span.chip("RED", 0x8B0000), Span.chip("GOLD", 0xFFD700)).build();
        TipLayout l = TipLayout.of(new TipStatTest.Font(), tip, null);
        assertEquals(0xFFFFFF, TipStatTest.textInk(l, "RED"));
        assertEquals(0x101010, TipStatTest.textInk(l, "GOLD"));
    }

    @Test
    void secondTagStartsTheNextRowWhenTheWidthEnds() {
        // Each tag is 5 characters: 30 px of text plus its padding; two side by side pass 60 px.
        Tip tip = Tip.card().width(60).tags(Span.chip("EPIC!", Palette.Role.ACCENT), Span.chip("SWORD", Palette.Role.LINK)).build();
        TipLayout l = TipLayout.of(new TipStatTest.Font(), tip, null);
        List<int[]> fills = chips(l);
        assertEquals(2, fills.size());
        assertEquals(0, fills.get(1)[0]);
        assertEquals(fills.get(0)[1] + TipLayout.PITCH, fills.get(1)[1]);
        assertEquals("SWORD", textAt(l, fills.get(1)));
    }

    private static String textAt(TipLayout l, int[] fill) {
        for (int i = 0; i < l.kind.length; i++) {
            if (l.kind[i] == TipLayout.TEXT && l.ys[i] == fill[1] + 1) {
                return (String) l.objs[i];
            }
        }
        return null;
    }
}
