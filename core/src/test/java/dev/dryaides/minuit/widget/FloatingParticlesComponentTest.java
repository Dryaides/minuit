package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FloatingParticlesComponentTest {

    private long now = 5000;

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
        HostState.reducedMotion(false);
    }

    private FloatingParticlesComponent glint() {
        return new FloatingParticlesComponent(new Box("slot", 0, 0, 18, 18), FloatingParticlesComponent.sparkle()[0])
                .seed(3L);
    }

    /** One sprite per 500 ms: two seconds of frames at 60 fps give four, whatever the jitter draws. */
    @Test
    void emitsFourInTwoSecondsAtEvery500() {
        HostState.clock(() -> this.now);
        FloatingParticlesComponent on = glint().every(500);
        FloatingParticlesComponent off = glint();
        long end = this.now + 2000;
        for (; this.now <= end; this.now += 16) {
            on.pump(this.now);
            off.pump(this.now);
        }
        assertEquals(4, on.emitted());
        assertEquals(0, off.emitted());
        assertEquals(0, off.alive());
    }

    /** A player who asked for no motion sees no sprite, from a burst or from the ambient emission. */
    @Test
    void nothingAliveWithoutMotion() {
        HostState.clock(() -> this.now);
        HostState.reducedMotion(true);
        FloatingParticlesComponent p = glint().every(500);
        p.burst();
        for (int i = 0; i < 200; i++) {
            this.now += 16;
            p.pump(this.now);
        }
        assertEquals(0, p.alive());
    }
}
