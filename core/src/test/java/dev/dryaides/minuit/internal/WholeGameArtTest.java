package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class WholeGameArtTest {

    /**
     * The game stretches the button sprite to any width by its nine-slice border, tiling the middle. A 300 px button
     * built that way from the 200 px sprite must be the button the family draws at 300 px, or wide buttons in the
     * game's screens would differ from minuit's own. A smooth family's sprite is drawn at a higher scale with its
     * middle cut short; the game tiles it in GUI pixels all the same.
     */
    @Test
    void buttonSpriteTiledByTheGameMatchesTheFamilyAtAnotherWidth() {
        Palette p = Themes.SLATE.palette();
        List<String> off = new ArrayList<>();
        for (String name : FrameStyles.names()) {
            FrameStyle f = FrameStyles.byName(name);
            WholeGameArt.Sprite button = WholeGameArt.sprites(new Theme(name, p, f)).stream()
                    .filter(s -> s.path().endsWith("/button.png")).findFirst().orElse(null);
            if (button == null) {
                continue;
            }
            int wide = 300;
            Insets b = FrameStyle.bleedOf(f);
            RasterDraw drawn = WholeGameArt.canvas(wide, 20, button.scale());
            f.button(drawn, p, b.left(), b.top(), wide - b.left() - b.right(), 20 - b.top() - b.bottom(), null,
                    p.raised(), Shapes.Relief.RAISED);
            int[] tiled = tile(button, wide);
            if (!java.util.Arrays.equals(drawn.pixels(), tiled)) {
                off.add(name);
            }
        }
        assertEquals(List.of(), off, "families whose button the game's nine-slice cannot rebuild");
    }

    /**
     * The game's nine_slice at the sprite's own scale: corners and edges kept, the middle GUI columns repeated from
     * the left border on.
     */
    static int[] tile(WholeGameArt.Sprite s, int wide) {
        int k = s.scale();
        int left = s.border()[0] * k;
        int right = s.border()[2] * k;
        int middle = s.texW() - left - right;
        int tw = wide * k;
        int[] out = new int[tw * s.texH()];
        for (int y = 0; y < s.texH(); y++) {
            for (int x = 0; x < tw; x++) {
                int from = x < left ? x : x >= tw - right ? x - (tw - s.texW()) : left + (x - left) % middle;
                out[y * tw + x] = s.argb()[y * s.texW() + from];
            }
        }
        return out;
    }

    /** The PNG a pack ships must decode, in a decoder that is not ours, to the pixels drawn, alpha included. */
    @Test
    void pngDecodesToTheDrawnPixels() throws Exception {
        int w = 7;
        int h = 3;
        int[] argb = new int[w * h];
        for (int i = 0; i < argb.length; i++) {
            argb[i] = (i * 37 & 0xFF) << 24 | i * 0x0A1B2C;
        }
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(PngWriter.encode(w, h, argb)));
        assertNotNull(img);
        int[] read = img.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < argb.length; i++) {
            if ((argb[i] >>> 24) == 0) {
                read[i] &= 0xFF000000;
                argb[i] &= 0xFF000000;
            }
        }
        assertArrayEquals(argb, read);
    }

    /**
     * A container background laid out as the game's (panel face C6 grey, its empty slot measured from the 1.21.1
     * inventory texture: 37 grey top and left, white bottom and right, 8B face): the slot gets the theme's slot,
     * another 8B grey becomes the palette's well, a coloured pixel stays, and a texture in another look is left alone.
     */
    @Test
    void containerKeepsTheGameLayoutInTheThemeColours() {
        int w = 64;
        int h = 40;
        int[] src = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean rim = x == 0 || y == 0 || x == w - 1 || y == h - 1;
                src[y * w + x] = rim ? 0xFF000000 : 0xFFC6C6C6;
            }
        }
        int sx = 7;
        int sy = 7;
        for (int i = 0; i < 18; i++) {
            for (int j = 0; j < 18; j++) {
                int c = 0xFF8B8B8B;
                if ((i == 0 && j < 17) || (j == 0 && i < 17)) {
                    c = 0xFF373737;
                } else if ((i == 17 && j > 0) || (j == 17 && i > 0)) {
                    c = 0xFFFFFFFF;
                }
                src[(sy + i) * w + sx + j] = c;
            }
        }
        src[20 * w + 40] = 0xFF8B8B8B;
        src[30 * w + 40] = 0xFFFF0000;

        Theme theme = Themes.SLATE;
        int[] out = WholeGameArt.container(theme, w, h, src);
        assertNotNull(out);
        assertEquals(theme.palette().well(), out[20 * w + 40], "the game's well grey takes the palette's well");
        assertEquals(0xFFFF0000, out[30 * w + 40], "coloured art stays");
        RasterDraw expected = new RasterDraw(w, h);
        theme.frame().panel(expected, theme.palette(), 0, 0, w, h);
        theme.frame().slot(expected, theme.palette(), sx, sy, false, false);
        for (int i = 0; i < 18; i++) {
            int at = (sy + i) * w + sx + i;
            assertEquals(expected.pixels()[at], out[at], "the slot is the theme's slot on the theme's panel");
        }

        src[4 * w + 4] = 0xFF303030;
        assertNull(WholeGameArt.container(theme, w, h, src), "a panel in another pack's look keeps that look");
    }
}
