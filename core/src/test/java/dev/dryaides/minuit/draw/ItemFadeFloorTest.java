package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.internal.RasterDraw;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemFadeFloorTest {

    /**
     * The game draws an item model opaque whatever the fade, so an item under a 0.4 fade is dropped and one under
     * 0.6 drawn; a peek's 0.8 panel holding a 0.5 toast-like fade (0.4 in all) drops it too.
     */
    @Test
    void itemsGoUnderHalfOpacity() {
        Draw d = new RasterDraw(16, 16);
        d.pushAlpha(0.4F);
        assertFalse(d.itemShown());
        d.popAlpha();
        d.pushAlpha(0.6F);
        assertTrue(d.itemShown());
        d.popAlpha();
        d.pushAlpha(0.8F);
        d.pushAlpha(0.5F);
        assertFalse(d.itemShown());
    }
}
