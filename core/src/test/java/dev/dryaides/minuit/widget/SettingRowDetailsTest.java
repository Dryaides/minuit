package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SettingRowDetailsTest {

    /** A short description is not cut, so only the details tip the row; with none, nothing shows over the text. */
    @Test
    void detailsShowOverTheTextColumnOnly() {
        String details = "Plays a click on every button and a softer one on hover.";
        SettingRowComponent plain = new SettingRowComponent(new Box("row", 0, 0, 400, 30), "Sounds", "A click", null);
        assertNull(plain.tooltipAt(10, 10));

        SettingRowComponent row = new SettingRowComponent(new Box("row", 0, 0, 400, 30), "Sounds", "A click", null)
                .details(details);
        assertEquals(List.of(details), row.tooltipAt(10, 10));
    }
}
