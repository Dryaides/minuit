package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.GaugeComponent;
import java.time.Duration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/** A range so wide that the first tick index saturates at Long.MIN_VALUE must draw no ticks, not loop for ever. */
class GaugeTickBoundTest {
    @Test
    void hugeRangeWithFineTicksDrawsInBoundedTime() {
        GaugeComponent gauge = new GaugeComponent(new Box("g", 0, 0, 120, 120), 0, 100, 42)
                .range(-1e16, 100).ticks(0.001);
        Draw d = TextMeasure.draw();
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> gauge.draw(d, Themes.MINIMALIST, 0, 0, 1F));
    }
}
