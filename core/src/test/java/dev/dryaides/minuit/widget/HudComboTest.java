package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Three hits two seconds apart keep one combo; a hit four seconds after the last starts a new one. */
class HudComboTest {
    private long now;

    @AfterEach
    void realClock() {
        HostState.clock(System::currentTimeMillis);
    }

    @Test
    void hitsInsideTheWindowAddUpAndALateHitStartsOver() {
        HostState.clock(() -> this.now);
        HudCombo combo = new HudCombo("t", "c", HudAnchor.TOP_RIGHT);
        this.now = 1000;
        combo.hit(4F);
        this.now = 3000;
        combo.hit(1.5F);
        this.now = 5000;
        combo.hit(2.5F);
        assertEquals(3, combo.count());
        assertEquals(8F, combo.total(), 1e-5);
        this.now = 9000;
        assertEquals(0, combo.count());
        combo.hit(6F);
        assertEquals(1, combo.count());
        assertEquals(6F, combo.total(), 1e-5);
    }
}
