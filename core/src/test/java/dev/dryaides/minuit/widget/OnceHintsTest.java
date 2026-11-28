package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.internal.ClientConfigFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A one-time hint shows once, and stays seen across a settings save and a new session reading the file. */
class OnceHintsTest {

    @AfterEach
    void restore() {
        OnceHints.store(OnceHints.memory());
    }

    @Test
    void shownOnce() {
        OnceHints.store(OnceHints.memory());
        assertTrue(OnceHints.showOnce("mod:paint_intro"));
        assertFalse(OnceHints.showOnce("mod:paint_intro"));
        assertTrue(OnceHints.showOnce("mod:other"));
    }

    @Test
    void seenKeySurvivesASettingsSave(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("minuit-client.json");
        ClientConfigFile.save(file, ClientConfigFile.Settings.NONE);
        ClientConfigFile.markHintSeen(file, "mod:paint_intro");
        ClientConfigFile.save(file, ClientConfigFile.Settings.NONE.with(dev.dryaides.minuit.internal.HostState.REDUCED_MOTION, true));
        assertEquals(Set.of("mod:paint_intro"), ClientConfigFile.hintsSeen(file));
        assertTrue(ClientConfigFile.load(file).get(dev.dryaides.minuit.internal.HostState.REDUCED_MOTION));
    }
}
