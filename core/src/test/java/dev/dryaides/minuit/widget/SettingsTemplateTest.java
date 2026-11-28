package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The template's bar: Cancel goes back to the values the screen opened with, Reset all to the defaults. */
class SettingsTemplateTest {

    private enum Camera { SMOOTH, SNAPPY }

    private final Map<String, Object> store = new HashMap<>();
    private final SettingsModel model = new SettingsModel();
    private int saves;
    private int closes;

    @SuppressWarnings("unchecked")
    private <T> Setting<T> of(String id, T def) {
        store.put(id, def);
        return model.add(Setting.of(id, def, () -> (T) store.get(id), v -> store.put(id, v)));
    }

    private SettingsPanel open(Setting<Boolean> on, Setting<Integer> strength, Setting<Camera> camera) {
        model.onChange(() -> saves++);
        SettingsPanel panel = SettingsTemplate.of("Mod", model)
                .row(on, "On")
                .row(strength, "Strength").range(0, 100, 5).unit("%")
                .row(camera, "Camera")
                .panel(Themes.SLATE, null, 480, 270, () -> closes++);
        model.begin();
        return panel;
    }

    private static void click(SettingsPanel panel, String label) {
        for (BaseComponent w : panel.widgets()) {
            if (w instanceof ButtonComponent b && label.equals(b.label()) && b.visible()) {
                assertTrue(panel.mouseClicked(b.x + b.w / 2.0, b.y + b.h / 2.0, 0), label + " takes the click");
                panel.mouseReleased(b.x + b.w / 2.0, b.y + b.h / 2.0, 0);
                return;
            }
        }
        throw new AssertionError("no button " + label);
    }

    /** The player had changed Strength in an earlier session; this session's edits go, that one stays. */
    @Test
    void cancelPutsBackTheOpeningValuesNotTheDefaults() {
        Setting<Boolean> on = of("on", true);
        Setting<Integer> strength = of("strength", 50);
        Setting<Camera> camera = of("camera", Camera.SMOOTH);
        strength.set(70);
        SettingsPanel panel = open(on, strength, camera);

        on.set(false);
        strength.set(20);
        camera.set(Camera.SNAPPY);
        int before = saves;
        click(panel, "Cancel");

        assertEquals(true, on.get());
        assertEquals(70, strength.get());
        assertEquals(Camera.SMOOTH, camera.get());
        assertEquals(1, closes);
        assertTrue(saves > before, "the restored values reach the mod's save");
    }

    /** Reset all goes to the defaults; Cancel after it still returns to what the screen opened with. */
    @Test
    void resetAllGoesToDefaultsAndCancelUndoesIt() {
        Setting<Boolean> on = of("on", true);
        Setting<Integer> strength = of("strength", 50);
        Setting<Camera> camera = of("camera", Camera.SMOOTH);
        on.set(false);
        camera.set(Camera.SNAPPY);
        SettingsPanel panel = open(on, strength, camera);
        strength.set(90);

        panel.resetAll();
        assertEquals(true, on.get());
        assertEquals(50, strength.get());
        assertEquals(Camera.SMOOTH, camera.get());
        assertEquals(0, model.changedFromDefault());

        click(panel, "Cancel");
        assertEquals(false, on.get());
        assertEquals(50, strength.get());
        assertEquals(Camera.SNAPPY, camera.get());
    }
}
