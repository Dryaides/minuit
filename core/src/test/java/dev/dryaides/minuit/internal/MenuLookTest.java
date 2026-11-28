package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Box;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuLookTest {

    /**
     * Reference (mceternal2 title): one picture behind every menu, the title its own, the pause menu
     * back to the game's blur. Each kind falls back to the shared background unless it names its own or "game".
     */
    @Test
    void eachKindTakesItsOwnBackgroundElseTheSharedOne() {
        MenuLook look = MenuLook.read(Map.of(
                "background", "harbour",
                "title", Map.of("background", Map.of("image", "eternal:textures/gui/title.png", "width", 640, "height", 360)),
                "pause", Map.of("background", "game")));
        assertEquals("harbour", look.page(MenuLook.MENUS).background());
        assertTrue(look.page(MenuLook.TITLE).background() instanceof dev.dryaides.minuit.theme.ScreenBackground.Painter);
        assertNull(look.page(MenuLook.PAUSE).background());
        assertTrue(look.page(MenuLook.PAUSE).game());
    }

    /**
     * A 16x16 mascot at scale 2 standing on the first button's right end, 4 px in: the mascot's feet on the
     * button's top edge and its right side 4 px left of the button's right edge.
     */
    @Test
    void mascotStandsOnTheButton() {
        MenuLook.Piece mascot = MenuLook.Piece.read(Map.of("image", "eternal:textures/gui/mascot.png", "width", 16,
                "height", 16, "scale", 2, "anchor", "button.0", "at", List.of(1, 0), "offset", List.of(-4, -32)));
        Box button = new Box("button.0", 100, 120, 200, 20);
        Box box = MenuLook.anchor(mascot.anchor(), 427, 240, List.of(button), null, 3);
        int[] at = mascot.place(box);
        assertEquals(button.y(), at[1] + 32);
        assertEquals(button.right() - 4, at[0] + 32);
    }

    /** A point name on the anchor places the piece: bottom_right puts its corner in the screen's corner. */
    @Test
    void pointNameOnTheScreenAnchor() {
        MenuLook.Piece prop = MenuLook.Piece.read(Map.of("image", "eternal:textures/gui/potion.png", "width", 24,
                "height", 32, "anchor", "screen.bottom_right"));
        int[] at = prop.place(MenuLook.anchor(prop.anchor(), 427, 240, List.of(), null, 3));
        assertEquals(427, at[0] + 24);
        assertEquals(240, at[1] + 32);
    }

    /**
     * A 512 px wide logo on a 1280 px window at GUI scale 3 (427 GUI px, 80 % room = 1024.8 screen px): two screen
     * pixels a texel fit (1024 px), three do not; a 2000 px logo shrinks to the room exactly.
     */
    @Test
    void logoKeepsWholeScreenPixelsPerTexel() {
        float room = 0.8F * 427;
        assertEquals(2F, MenuLook.logoScale(512, room, 3) * 3, 1E-4F);
        assertEquals(room, 2000 * MenuLook.logoScale(2000, room, 3), 1E-2F);
    }
    /**
     * WCAG's reference pair: white on #767676 is 4.54:1, the lightest grey that passes for body text; #777777 is
     * 4.48:1 and fails. A picture dark at the top and white at the bottom reads fine under a screen title and not
     * under the title screen's version and copyright lines.
     */
    @Test
    void whiteTextContrastFollowsWcagOverTheStripItSitsOn() {
        int w = 4;
        int h = 24;
        int[] grey = new int[w * h];
        java.util.Arrays.fill(grey, 0xFF767676);
        assertEquals(4.54, MenuLook.whiteContrast(grey, w, h, 0, h), 0.01);
        java.util.Arrays.fill(grey, 0xFF777777);
        assertTrue(MenuLook.whiteContrast(grey, w, h, 0, h) < MenuLook.TEXT_CONTRAST);

        int[] split = new int[w * h];
        java.util.Arrays.fill(split, 0, w * h / 2, 0xFF202020);
        java.util.Arrays.fill(split, w * h / 2, w * h, 0xFFFFFFFF);
        assertTrue(MenuLook.whiteContrast(split, w, h, 0, h / 8) >= MenuLook.TEXT_CONTRAST);
        assertEquals(1.0, MenuLook.whiteContrast(split, w, h, h - h / 12, h), 1E-9);
    }
}
