package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Palette;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The header of tooltip_icon_name_badge_annotated and tooltip_title_bar_corner_letter and the
 * short and long forms of tooltip_item_expanded_with_shift. Font of 6 px a character, 8 px high.
 */
class TipHeaderFormTest {

    private static int index(TipLayout l, int kind, Object obj) {
        for (int i = 0; i < l.kind.length; i++) {
            if (l.kind[i] == kind && (obj == null || obj.equals(l.objs[i]))) {
                return i;
            }
        }
        fail("no step of kind " + kind);
        return -1;
    }

    /** WCAG 2 contrast ratio, written out here as the oracle. */
    private static double contrast(int a, int b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(int rgb) {
        double[] c = {(rgb >> 16 & 0xFF) / 255D, (rgb >> 8 & 0xFF) / 255D, (rgb & 0xFF) / 255D};
        for (int i = 0; i < 3; i++) {
            c[i] = c[i] <= 0.04045 ? c[i] / 12.92 : Math.pow((c[i] + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    /**
     * A 22 px square at the head's top left, the 16 px picture in its middle (3 px in), the title 4 px after the
     * square; title and subtitle, 8 px each on a 10 px pitch, centred in the 22 px head: rows at 2 and 12.
     */
    @Test
    void framedPictureSetsTitleAndSubtitleBesideIt() {
        IconArt art = Icon.FLAME.glyph16();
        Tip tip = Tip.card().iconFramed(art).title("Blade").subtitle("Sword").build();
        TipLayout l = TipLayout.of(new TipStatTest.Font(), tip, null);
        int frame = index(l, TipLayout.ICON_FRAME, null);
        assertEquals(0, l.xs[frame]);
        assertEquals(0, l.ys[frame]);
        assertEquals(22, l.as[frame]);
        int icon = index(l, TipLayout.ICON, art);
        assertEquals(3, l.xs[icon]);
        assertEquals(3, l.ys[icon]);
        int title = index(l, TipLayout.TEXT, "Blade");
        int sub = index(l, TipLayout.TEXT, "Sword");
        assertEquals(26, l.xs[title]);
        assertEquals(2, l.ys[title]);
        assertEquals(26, l.xs[sub]);
        assertEquals(12, l.ys[sub]);
        assertTrue(l.h >= 22);
    }

    @Test
    void badgeEndsAtTheContentsRightEdge() {
        Tip tip = Tip.card().iconFramed(Icon.FLAME.glyph16()).title("Smithing Template").badge("TRIM")
                .badgeFill(0x8B0000).line(Span.of("Dune Armor Trim and more words", Palette.Role.TEXT)).build();
        TipLayout l = TipLayout.of(new TipStatTest.Font(), tip, null);
        int pill = index(l, TipLayout.FILL, null);
        assertEquals(l.w, l.as[pill]);
        assertEquals(0xFFFFFF, TipStatTest.textInk(l, "TRIM"));
    }

    /** The game's Rarity colours (ChatFormatting WHITE, YELLOW, AQUA, LIGHT_PURPLE) and a dark one, as bars. */
    @Test
    void titleReadsOnTheBarInEveryRarity() {
        for (int rgb : new int[] {0xFFFFFF, 0xFFFF55, 0x55FFFF, 0xFF55FF, 0x5555FF, 0x8B0000}) {
            Tip tip = Tip.card().title("Legendary Sword").decor(rgb, Tip.Decor.BAR).build();
            TipLayout l = TipLayout.of(new TipStatTest.Font(), tip, null);
            int bar = l.colors[index(l, TipLayout.FILL, null)] & 0xFFFFFF;
            int ink = TipStatTest.textInk(l, "Legendary Sword");
            assertTrue(contrast(ink, bar) >= 4.5, Integer.toHexString(rgb));
        }
    }

    private static Tip expanding() {
        return Tip.card().title("Blade")
                .line(Span.of("Attack +7", Palette.Role.TEXT))
                .held()
                .line(Span.of("Sets the target on fire.", Palette.Role.TEXT))
                .always()
                .line(Span.of("Fire +3", Palette.Role.TEXT))
                .held()
                .line(Span.of("Doubled on ice.", Palette.Role.TEXT))
                .expandHint("{Shift} More")
                .build();
    }

    @Test
    void shortFormShowsTheHintWhereTheHeldPartsStart() {
        Tip tip = expanding();
        assertEquals(tip.parts(), tip.parts(false));
        List<Tip.Part> shown = tip.parts(false);
        assertEquals(3, shown.size());
        assertEquals(new Tip.Hint("{Shift} More", null, false), shown.get(1));
    }

    @Test
    void longFormIsTallerAndKeepsEveryShortPartInOrder() {
        Tip tip = expanding();
        List<Tip.Part> all = tip.parts(true);
        assertEquals(4, all.size());
        int at = 0;
        for (Tip.Part p : tip.parts(false)) {
            if (p instanceof Tip.Hint) {
                continue;
            }
            while (at < all.size() && !all.get(at).equals(p)) {
                at++;
            }
            assertTrue(at < all.size(), "short part missing from the long form: " + p);
        }
        TipStatTest.Font d = new TipStatTest.Font();
        assertTrue(TipLayout.of(d, tip, null, true).h > TipLayout.of(d, tip, null, false).h);
    }

    /** A 9 px glyph in the 22 px square sits in its middle: (22 - 9) / 2 = 6 px in on both axes. */
    @Test
    void framedSmallGlyphIsCentred() {
        IconArt nine = new IconArt() {
            @Override
            public int width() {
                return 9;
            }

            @Override
            public int height() {
                return 9;
            }

            @Override
            public void draw(Draw d, int x, int y, int color, float alpha) {
            }
        };
        TipLayout l = TipLayout.of(new TipStatTest.Font(), Tip.card().iconFramed(nine).title("Blade").build(), null);
        int icon = index(l, TipLayout.ICON, nine);
        assertEquals(6, l.xs[icon]);
        assertEquals(6, l.ys[icon]);
    }

    /**
     * A tip with an item part, cut for the game's pipeline: the run before the item keeps the whole header (framed
     * picture, subtitle, title ink, chip, badge fill, frame) and drops only the corner mark, which the game's box has
     * no room for. A header made of a subtitle alone is still a run of its own.
     */
    @Test
    void pipelineRunKeepsTheHeader() {
        Tip tip = Tip.card().iconFramed(Icon.FLAME.glyph16()).title("Blade").subtitle("Sword").titleInk(Palette.Role.BAD)
                .titleChip(Span.chip("RARE", Palette.Role.LINK)).badge("NEW").badgeFill(Palette.Role.GOOD)
                .frame(TipFrame.rarity(Rarity.RARE).shine(true)).cornerMark("R")
                .item(ItemView.of("minecraft:stick")).build();
        List<dev.dryaides.minuit.internal.TipRuns.Run> runs = dev.dryaides.minuit.internal.TipRuns.split(tip);
        assertEquals(2, runs.size());
        Tip head = runs.get(0).own();
        assertTrue(head.iconFramed());
        assertEquals("Sword", head.subtitle());
        assertEquals(Palette.Role.BAD, head.titleInk());
        assertEquals("RARE", head.titleChip().text());
        assertEquals(Palette.Role.GOOD, head.badgeFill());
        assertEquals(0x6B8CFF, head.decorRgb());
        assertTrue(head.shine());
        assertEquals(null, head.cornerLetter());

        Tip subOnly = Tip.card().subtitle("Sword").item(ItemView.of("minecraft:stick")).build();
        assertEquals(2, dev.dryaides.minuit.internal.TipRuns.split(subOnly).size());
    }

    /** A held line after an item: the long form's run after the item holds it, the short form's holds the hint. */
    @Test
    void pipelineRunsFollowTheForm() {
        Tip tip = Tip.card().title("Blade").item(ItemView.of("minecraft:stick")).held()
                .line(Span.of("Forged in the Nether", Palette.Role.TEXT_SOFT)).build();
        List<dev.dryaides.minuit.internal.TipRuns.Run> lng = dev.dryaides.minuit.internal.TipRuns.split(tip.form(true));
        assertEquals(3, lng.size());
        assertEquals(1, lng.get(2).own().parts().size());
        assertTrue(lng.get(2).own().parts().get(0) instanceof Tip.Line);
        List<dev.dryaides.minuit.internal.TipRuns.Run> shrt = dev.dryaides.minuit.internal.TipRuns.split(tip.form(false));
        assertEquals(3, shrt.size());
        assertTrue(shrt.get(2).own().parts().get(0) instanceof Tip.Hint);
    }
}
