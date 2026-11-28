package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HoldToConfirmTest {

    private long now = 1000;

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
    }

    /** A 1000 ms hold let go at 999 ms does nothing; held the full 1000 ms it runs the action once. */
    @Test
    void actionRunsOnlyAfterTheFullHold() {
        HostState.clock(() -> this.now);
        int[] runs = {0};
        ButtonComponent button = new ButtonComponent(new Box("b", 0, 0, 100, 20), "Delete", () -> runs[0]++)
                .holdToConfirm(1000);

        button.mouseClicked(10, 10, 0);
        this.now += 999;
        button.holdTick();
        button.mouseReleased(10, 10, 0);
        button.holdTick();
        assertEquals(0, runs[0]);

        button.mouseClicked(10, 10, 0);
        this.now += 500;
        button.holdTick();
        assertEquals(0.5F, button.holdFill(), 1e-6F);
        this.now += 500;
        button.holdTick();
        this.now += 50;
        button.holdTick();
        button.mouseReleased(10, 10, 0);
        assertEquals(1, runs[0]);
    }
}
