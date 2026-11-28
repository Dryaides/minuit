package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ToastLeave;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A toast leaves over 300 ms on ease-out cubic: opacity 1 - (1 - (1 - t/300)^3) = (left/300)^3, so 1 as the
 * leave starts, 1/8 halfway (150 ms left), 0 when it has left.
 */
class ToastLeaveFadeTest {
    @Test
    void fadesOutOverThreeHundredMs() {
        assertEquals(1F, ToastArt.leaveAlpha(300), 1e-4F);
        assertEquals(0.125F, ToastArt.leaveAlpha(150), 1e-4F);
        assertEquals(0F, ToastArt.leaveAlpha(0), 1e-4F);
    }

    /** The item icon cannot fade: it stays while the card is half opaque or more, (239/300)^3 = 0.506, not at 238 (0.499). */
    @Test
    void itemIconLeavesAtHalfOpacity() {
        ToastSpec toast = ToastSpec.of("Saved", "Backup").icon(ItemView.of("minecraft:diamond"));
        assertEquals(1, items(toast, 239));
        assertEquals(0, items(toast, 238));
    }

    /** The game's slide: the card and its item stay whole up to the moment the toast leaves, as before the fade. */
    @Test
    void slideKeepsTheCardWhole() {
        ToastSpec toast = ToastSpec.of("Saved", "Backup").icon(ItemView.of("minecraft:diamond"));
        HostState.toastLeave(ToastLeave.SLIDE);
        try {
            for (long leftMs : new long[] {299, 150, 1, 0}) {
                Counter d = new Counter();
                ToastArt.draw(d, null, toast, 0, 0, 5000, false, leftMs);
                assertEquals(1, d.items, "item at " + leftMs);
                assertEquals(1F, d.itemAlpha, 1e-6F, "alpha at " + leftMs);
            }
        } finally {
            HostState.toastLeave(ToastLeave.FADE);
        }
    }

    private static int items(ToastSpec toast, long leftMs) {
        Counter d = new Counter();
        ToastArt.draw(d, null, toast, 0, 0, 5000, false, leftMs);
        return d.items;
    }

    private static final class Counter extends Draw {
        int items;
        float itemAlpha;

        @Override
        public void item(ItemView item, int x, int y) {
            if (itemShown()) {
                this.items++;
                this.itemAlpha = alpha();
            }
        }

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
}
