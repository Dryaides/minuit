package dev.dryaides.minuit;

import dev.dryaides.minuit.SplitPaneComponent.Orientation;
import dev.dryaides.minuit.SplitPaneComponent.Side;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The SplitPane bench state: a scroll box declared 10 px tall, placed in a 60 px pane, snapped back to
 * 10 px at its first draw. The pane's height becomes the box's declared height.
 */
class ScrollInPaneTest {
    private final ScrollComponent scroll = new ScrollComponent(new Box("scroll", 0, 0, 10, 10));

    /** Places the scroll box, holding one child {@code contentH} tall, as the second pane; returns that pane's height. */
    private int place(boolean fit, int contentH) {
        scroll.fit(fit);
        scroll.add(new ButtonComponent(new Box("b", 0, 0, 10, contentH), "Fits the pane", () -> { }));
        SplitPaneComponent split = new SplitPaneComponent(new Box("s", 6, 6, 218, 60), Orientation.HORIZONTAL,
                new ButtonComponent(new Box("first", 0, 0, 10, 10), "First", () -> { }), scroll);
        return split.paneBox(Side.SECOND).h();
    }

    @Test
    void fitOffTakesThePaneHeight() {
        int pane = place(false, 20);
        assertEquals(pane, scroll.h);
    }

    @Test
    void fitOnHugsShortContent() {
        place(true, 20);
        assertEquals(20, scroll.h);
    }

    @Test
    void fitOnCapsTallContentByThePane() {
        int pane = place(true, 100);
        assertEquals((int) Math.round(pane * ScrollComponent.NORMAL), scroll.h);
    }
}
