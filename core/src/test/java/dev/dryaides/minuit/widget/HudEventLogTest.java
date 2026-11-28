package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.internal.HostState;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Gold picked up twice within 1.5 s reads as one line; past the cap the oldest line leaves first. */
class HudEventLogTest {
    private long now;

    @AfterEach
    void realClock() {
        HostState.clock(System::currentTimeMillis);
    }

    @Test
    void sameKindInsideTheWindowMergesAndALatePostStartsANewLine() {
        HostState.clock(() -> this.now);
        HudEventLog log = new HudEventLog("t", "e", HudAnchor.BOTTOM_RIGHT);
        this.now = 1000;
        log.post("gold", HudEventLog.Tone.GOOD, null, 3, "Gold");
        this.now = 2000;
        log.post("gold", HudEventLog.Tone.GOOD, null, 5, "Gold");
        log.post("xp", HudEventLog.Tone.ACCENT, null, 15, "Exp");
        assertEquals(List.of("+8 Gold", "+15 Exp"), log.lines());
        this.now = 4000;
        log.post("gold", HudEventLog.Tone.GOOD, null, 2, "Gold");
        assertEquals(List.of("+8 Gold", "+15 Exp", "+2 Gold"), log.lines());
        this.now = 2000 + 4000 + 500;
        assertEquals(List.of("+2 Gold"), log.lines());
    }

    @Test
    void pastTheCapTheOldestLineLeavesFirst() {
        HostState.clock(() -> this.now);
        HudEventLog log = new HudEventLog("t", "e", HudAnchor.BOTTOM_RIGHT).cap(3);
        this.now = 1000;
        log.post(null, HudEventLog.Tone.GOOD, null, 0, "A");
        log.post(null, HudEventLog.Tone.GOOD, null, 0, "B");
        log.post(null, HudEventLog.Tone.GOOD, null, 0, "C");
        log.post(null, HudEventLog.Tone.BAD, null, 0, "D");
        assertEquals(List.of("B", "C", "D"), log.lines());
    }
}
