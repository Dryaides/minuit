package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** idle-mc round 3: a reward under 1 counts up to its own value, not to a whole "0". */
class ToastCountTest {

    @Test
    void halfCountsUpToHalfWithOneDecimal() {
        ToastSpec toast = ToastSpec.of("Sold", "").count(0.5, 1, "");
        assertEquals("0.5", toast.count().textAt(ToastSpec.COUNT_MS));
    }
}
