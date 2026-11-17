package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The armed second click: the first click never runs the action, a second within the timeout runs it once. */
class ConfirmClickTest {

    private long now = 1000;

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
    }

    @Test
    void secondClickInTimeRuns() {
        HostState.clock(() -> this.now);
        int[] runs = {0};
        ButtonComponent button = new ButtonComponent(new Box("b", 0, 0, 100, 20), "Delete", () -> runs[0]++)
                .clickToConfirm("Sure?", 3000);
        button.mouseClicked(10, 10, 0);
        assertEquals(0, runs[0]);
        assertTrue(button.armed());
        this.now += 2999;
        button.mouseClicked(10, 10, 0);
        assertEquals(1, runs[0]);
        assertFalse(button.armed());
    }

    @Test
    void armedClickTimesOut() {
        HostState.clock(() -> this.now);
        int[] runs = {0};
        ButtonComponent button = new ButtonComponent(new Box("b", 0, 0, 100, 20), "Delete", () -> runs[0]++)
                .clickToConfirm("Sure?", 3000);
        button.mouseClicked(10, 10, 0);
        this.now += 3000;
        assertFalse(button.armed());
        // past the timeout a click arms again instead of running
        button.mouseClicked(10, 10, 0);
        assertEquals(0, runs[0]);
        assertTrue(button.armed());
    }

    @Test
    void aHeldEnterArmsButItsRepeatsNeverConfirm() {
        HostState.clock(() -> this.now);
        int[] runs = {0};
        ButtonComponent button = new ButtonComponent(new Box("b", 0, 0, 100, 20), "Delete", () -> runs[0]++)
                .clickToConfirm("Sure?", 3000);
        assertTrue(button.activate());
        assertTrue(button.armed());
        // the system's repeat: 500 ms delay, then a press every 30 ms while the key stays down, for one second
        this.now += 500;
        for (int i = 0; i < 34; i++) {
            button.activate();
            this.now += 30;
        }
        assertEquals(0, runs[0]);
        // the key goes up; a new press, after the repeat gap, is the confirmation
        this.now += 700;
        assertTrue(button.activate());
        assertEquals(1, runs[0]);
    }

    @Test
    void aFastDoubleClickDoesNotConfirm() {
        HostState.clock(() -> this.now);
        int[] runs = {0};
        ButtonComponent button = new ButtonComponent(new Box("b", 0, 0, 100, 20), "Delete", () -> runs[0]++)
                .clickToConfirm("Sure?", 3000);
        button.mouseClicked(10, 10, 0);
        this.now += 150;
        button.mouseClicked(10, 10, 0);
        assertEquals(0, runs[0]);
        assertTrue(button.armed());
    }
}
