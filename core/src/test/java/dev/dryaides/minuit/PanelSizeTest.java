package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The centred panel's size from the screen (12 px margins, 6 under 480 wide, capped at 640 x 384, never under
 * 376 x 240 unless the screen is smaller), at GUI scales 1 to 4 of a 1280x720 and a 1920x1080 window; and family cards across for a width.
 */
class PanelSizeTest {

    private static void size(int screenW, int screenH, int w, int h) {
        assertEquals(w, SettingsPanel.roomy(SettingsPanel.WIDTH, SettingsPanel.ROOMY_W, screenW, screenW),
                "width on " + screenW + "x" + screenH);
        assertEquals(h, SettingsPanel.roomy(SettingsPanel.HEIGHT, SettingsPanel.ROOMY_H, screenH, screenW),
                "height on " + screenW + "x" + screenH);
    }

    @Test
    void window1280x720() {
        size(1280, 720, 640, 384);
        size(640, 360, 616, 336);
        size(427, 240, 415, 240);
        size(320, 180, 320, 180);
    }

    /** A screen under the 376 x 240 floor: the panel takes the whole side it lacks, never more. */
    @Test
    void underTheFloor() {
        size(350, 240, 350, 240);
        size(370, 200, 370, 200);
    }

    @Test
    void window1920x1080() {
        size(1920, 1080, 640, 384);
        size(960, 540, 640, 384);
        size(640, 360, 616, 336);
        size(480, 270, 456, 246);
    }

    /** 107 px cards 8 apart: 2 in 290 (the old 420 panel's grid), 3 from 337, never 4 (three a row at most). */
    @Test
    void familyColumns() {
        assertEquals(2, ThemePickerPanel.columns(true, 290));
        assertEquals(2, ThemePickerPanel.columns(true, 336));
        assertEquals(3, ThemePickerPanel.columns(true, 337));
        assertEquals(3, ThemePickerPanel.columns(true, 451));
        assertEquals(3, ThemePickerPanel.columns(true, 480));
    }
}
