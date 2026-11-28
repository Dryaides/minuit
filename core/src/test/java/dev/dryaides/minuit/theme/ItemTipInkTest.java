package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.widget.Ink;
import dev.dryaides.minuit.widget.SeriesColors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * RULES: a game tooltip in a theme draws on the theme's dark face, even for a light theme, and keeps every
 * colour the game shows, at its vanilla value when that reads, else moved in lightness only.
 */
class ItemTipInkTest {

    @Test
    void lightThemeTooltipIsDarkAndKeepsVanillaColours() {
        ItemTipLook look = new ItemTipLook(new Theme("light", dev.dryaides.minuit.internal.ThemeFiles.builtIn("cream", ThemeChoice.Variant.LIGHT), FrameStyles.BUBBLY));
        assertTrue(SeriesColors.oklab(look.face())[0] < 0.4D, "a light theme's tooltip face is dark");
        assertEquals(0xFF55FFFF, look.inkOf(0x55FFFF), "enchanted name aqua");
        assertEquals(0xFF55FF55, look.inkOf(0x55FF55), "attribute green");
        int blue = 0x5555FF;
        int ink = look.inkOf(blue);
        assertTrue(Shapes.contrast(ink, look.face()) >= Ink.CHAT);
        double[] before = SeriesColors.oklab(0xFF000000 | blue);
        double[] after = SeriesColors.oklab(ink);
        assertEquals(Math.atan2(before[2], before[1]), Math.atan2(after[2], after[1]), Math.toRadians(3));
    }
}
