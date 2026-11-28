package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.ScreenBackground;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * The settings grid's columns at the window sizes of the full-screen design's table (FT3): the space left beside the
 * rail, then how many columns and how wide.
 */
class FullScreenTest {

    private static void check(int space, int count, int width) {
        Box[] columns = FullScreen.columns(new Box("space", 0, 0, space, 100), 280, 340, 2);
        assertEquals(count, columns.length, "columns at " + space);
        for (Box column : columns) {
            assertEquals(width, column.w(), "width at " + space);
        }
    }

    @Test
    void oneColumnUntilTwoOfTheNarrowestFit() {
        check(224, 1, 224);
        check(330, 1, 330);
        check(384, 1, 340);
        check(544, 1, 340);
    }

    @Test
    void twoColumnsAtTheirWidestOnWideWindows() {
        check(757, 2, 340);
        check(864, 2, 340);
        check(1184, 2, 340);
    }

    /** Rule for a screen's look: player over mod default, mod over player where the mod fixes it. */
    @Test
    void lookResolvesAgainstThePlayersSettings() {
        FullScreen.Look.Resolved nothing = FullScreen.Look.NONE.resolve(80, 75, true, ScreenBackground.NONE);
        assertEquals(80, nothing.faceOpacity());
        assertEquals(75, nothing.dim());
        assertEquals(true, nothing.blur());

        FullScreen.Look modDefault = FullScreen.Look.NONE.faceOpacity(40);
        assertEquals(90, modDefault.resolve(90, 75, true, ScreenBackground.NONE).faceOpacity());
        assertEquals(40, modDefault.fixed(FullScreen.Part.FACE_OPACITY)
                .resolve(90, 75, true, ScreenBackground.NONE).faceOpacity());

        FullScreen.Look.Resolved bars = FullScreen.Look.NONE.barsOnly().resolve(80, 75, true, ScreenBackground.NONE);
        assertEquals(0, bars.dim());
        assertEquals(false, bars.blur());
        assertEquals(40, FullScreen.Look.NONE.barsOnly().dim(40).resolve(80, 75, true, ScreenBackground.NONE).dim());
        assertEquals(50, FullScreen.Look.NONE.barsOnly().resolve(80, 50, true, ScreenBackground.NONE).dim());
    }

    /** Cover fit at 960x540 GUI scale 2: a 480x270 picture takes 4 screen pixels a pixel, a 4K photo shrinks to fit. */
    @Test
    void imageCoversTheWindow() {
        assertEquals(4F, ScreenBackground.coverScale(480, 270, 1920, 1080));
        assertEquals(5F, ScreenBackground.coverScale(400, 270, 1920, 1080));
        assertEquals(0.5F, ScreenBackground.coverScale(3840, 2160, 1920, 1080));
    }

    private static final class Bare extends FullScreenPanel {
        Bare() {
            super(FullScreen.Mode.FRAMED, Themes.MINIMALIST, (k, a) -> k, 960, 540);
        }
    }

    /** No game host: the panel wears the client config's no-file defaults, face 80 % and dim 75 %; a host's values win. */
    @Test
    void aPanelWearsTheHostsLookOrTheConfigDefaults() {
        HostState.FullScreenLook was = HostState.fullScreen();
        try {
            HostState.fullScreen(null);
            Palette defaults = Themes.MINIMALIST.withFace(0.80F, 75).palette();
            assertEquals(defaults, new Bare().theme().palette());

            HostState.fullScreen(new HostState.FullScreenLook(40, 50, true, null));
            Palette player = Themes.MINIMALIST.withFace(0.40F, 50).palette();
            assertNotEquals(defaults, player);
            assertEquals(player, new Bare().theme().palette());
        } finally {
            HostState.fullScreen(was);
        }
    }
}
