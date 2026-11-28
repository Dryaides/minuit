package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Thin rows take the 9 px mark, rows with room the 16 px one, whatever the GUI scale. */
class MarkSizeTest {
    @Test
    void theKnownRowsGetTheirMark() {
        assertFalse(MarkSize.AUTO.large(RowLook.POPUP_ROW), "context menu row");
        assertFalse(MarkSize.AUTO.large(14), "sidebar row");
        assertFalse(MarkSize.AUTO.large(SideRailComponent.SIZE), "side rail tab");
        assertTrue(MarkSize.AUTO.large(16 + 2), "sidebar row with iconSize 16");
        assertTrue(MarkSize.LARGE.large(RowLook.POPUP_ROW), "forced large in a context menu");
        assertFalse(MarkSize.SMALL.large(16 + 2), "forced small in a roomy row");
    }
}
