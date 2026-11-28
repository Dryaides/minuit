package dev.dryaides.minuit.widget;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsFileTest {

    private enum Hand { LEFT, RIGHT }

    private static final class Store {
        final Map<String, Object> values = new HashMap<>();
        final SettingsModel model = new SettingsModel();
        final Setting<Boolean> sounds = of("sounds", true);
        final Setting<Double> gain = of("gain", 0.5);
        final Setting<Hand> hand = of("hand", Hand.RIGHT);
        final Setting<String> nickname = of("nickname", "");

        @SuppressWarnings("unchecked")
        <T> Setting<T> of(String id, T def) {
            values.put(id, def);
            return model.add(Setting.of(id, def, () -> (T) values.get(id), v -> values.put(id, v)));
        }
    }

    /**
     * A player's file holds a key from a newer version of the mod ("glow"); a change saved and read back by a fresh
     * game keeps the player's values and leaves "glow" in the file.
     */
    @Test
    void roundTripKeepsValuesAndUnknownKey(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("mymod.json");
        Files.writeString(file, "{\"sounds\": false, \"glow\": 3}", StandardCharsets.UTF_8);
        Store first = new Store();
        SettingsFile saved = SettingsFile.at(file, first.model).load();
        assertEquals(false, first.sounds.get());
        first.gain.set(0.75);
        first.hand.set(Hand.LEFT);
        first.nickname.set("Steve");
        assertTrue(saved.save());

        Store next = new Store();
        SettingsFile.at(file, next.model).load();
        assertEquals(false, next.sounds.get());
        assertEquals(0.75, next.gain.get());
        assertEquals(Hand.LEFT, next.hand.get());
        assertEquals("Steve", next.nickname.get());
        assertTrue(Files.readString(file, StandardCharsets.UTF_8).contains("\"glow\": 3"));
    }

    /** A file cut in half by a crash: every setting goes back to its default, nothing throws. */
    @Test
    void brokenFileFallsBackToDefaults(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("mymod.json");
        Files.writeString(file, "{\"sounds\": false, \"gain\": 0.", StandardCharsets.UTF_8);
        Store store = new Store();
        store.sounds.set(false);
        store.hand.set(Hand.LEFT);
        SettingsFile.at(file, store.model).load();
        assertEquals(true, store.sounds.get());
        assertEquals(0.5, store.gain.get());
        assertEquals(Hand.RIGHT, store.hand.get());
    }
}
