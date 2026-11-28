package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.HostState;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StepsBodyTest {

    @AfterEach
    void restore() {
        HostState.reducedMotion(false);
    }

    /** A 30 px body opened under step 1 pushes step 2 down by exactly its height, on the first frame under reduced motion. */
    @Test
    void openBodyPushesTheStepsBelowByItsHeight() {
        HostState.reducedMotion(true);
        BaseComponent body = new BaseComponent(new Box("body", 0, 0, 0, 30)) {
            @Override
            protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
            }
        };
        StepsComponent steps = new StepsComponent(new Box("s", 0, 0, 200, 200), List.of("a", "b", "c", "d"))
                .vertical(true).body(1, body);
        int closed = steps.markerY(2) - steps.markerY(1);
        steps.current(1);
        assertEquals(closed + 30, steps.markerY(2) - steps.markerY(1));
    }
}
