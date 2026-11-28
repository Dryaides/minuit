package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.theme.Themes;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsFloatRowTest {

    /** A volume at 0.5 in quarter steps: one step right is 0.75, and the row's reset brings back the default. */
    @Test
    void floatRowStepsByItsStepAndResetsToDefault() {
        SettingsModel model = new SettingsModel();
        float[] value = {0.5F};
        Setting<Float> volume = model.add(Setting.of("volume", 0.5F, () -> value[0], v -> value[0] = v));
        SettingsPanel panel = SettingsPanel.fullScreenThemed(FullScreen.Mode.EDGE_TO_EDGE, Themes.SLATE, null, 960, 540,
                        model, "Trailblazer", () -> { }, null)
                .tab("audio", Icon.SPEAKER, "Audio")
                .slider(volume, "Volume", "", 0F, 1F, 0.25F, null);
        model.begin();
        panel.rebuildContent();

        SettingRowComponent row = panel.tabs().get(0).rows.get(0).built;
        BaseComponent slider = row.stops().get(0);
        assertTrue(slider instanceof SliderComponent);
        slider.keyPressed(InputKey.RIGHT, false);
        assertEquals(0.75F, value[0]);

        List<BaseComponent> stops = panel.tabs().get(0).rows.get(0).built.stops();
        BaseComponent reset = stops.get(stops.size() - 1);
        assertTrue(reset instanceof ButtonComponent, "reset glyph shown after the change");
        reset.mouseClicked(reset.x + 1, reset.y + 1, 0);
        assertEquals(0.5F, value[0]);
    }
}
