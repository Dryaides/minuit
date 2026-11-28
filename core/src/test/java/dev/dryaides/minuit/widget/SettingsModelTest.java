package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.KeyPress;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsModelTest {

    private int volume = 50;
    private boolean subtitles = true;
    private int saves;

    private Setting<Integer> volumeSetting() {
        return Setting.of("volume", 50, () -> volume, v -> volume = v);
    }

    private Setting<Boolean> subtitleSetting() {
        return Setting.of("subtitles", true, () -> subtitles, v -> subtitles = v);
    }

    /** The screen opens at volume 50 with subtitles on; the player moves volume twice and turns subtitles off. Undo restores both. */
    @Test
    void undoReturnsTheOpeningValuesAfterSeveralSets() {
        Setting<Integer> vol = volumeSetting();
        Setting<Boolean> sub = subtitleSetting();
        SettingsModel m = new SettingsModel();
        m.add(vol);
        m.add(sub);
        m.begin();
        vol.set(80);
        vol.set(20);
        sub.set(false);
        assertEquals(2, m.changesSinceBegin());
        m.undoChanges();
        assertEquals(50, volume);
        assertEquals(true, subtitles);
        assertEquals(0, m.changesSinceBegin());
    }

    /** Saved volume is 20 (default 50): it counts as changed; setting it to 50 brings the count to 0. */
    @Test
    void changedCountIsZeroAfterASetBackToDefault() {
        volume = 20;
        Setting<Integer> vol = volumeSetting();
        SettingsModel m = new SettingsModel();
        m.add(vol);
        m.begin();
        assertEquals(1, m.changedFromDefault());
        vol.set(50);
        assertEquals(0, m.changedFromDefault());
    }

    /** Three sets save three times; one undo of two changed settings saves once more, not twice. */
    @Test
    void undoCallsOnChangeOnce() {
        Setting<Integer> vol = volumeSetting();
        Setting<Boolean> sub = subtitleSetting();
        SettingsModel m = new SettingsModel().onChange(() -> saves++);
        m.add(vol);
        m.add(sub);
        m.begin();
        vol.set(10);
        vol.set(30);
        sub.set(false);
        assertEquals(3, saves);
        m.undoChanges();
        assertEquals(4, saves);
    }

    /** The player binds A, then B on the opened screen; undo gives back A on the same binding object. */
    @Test
    void undoRebindsTheKeyHeldWhenTheScreenOpened() {
        int[] code = {65};
        KeyBinding binding = new KeyBinding() {
            public String keyName() { return String.valueOf((char) code[0]); }
            public boolean isDefault() { return code[0] == 65; }
            public java.util.List<String> conflicts() { return java.util.List.of(); }
            public void bind(KeyPress key) { code[0] = key.code(); }
            public void unbind() { code[0] = -1; }
            public void reset() { code[0] = 65; }
            public Object state() { return code[0]; }
            public void restore(Object state) { code[0] = (Integer) state; }
        };
        Setting<KeyBinding> key = Setting.of("key", binding, () -> binding, b -> { });
        SettingsModel m = new SettingsModel();
        m.add(key);
        m.begin();
        binding.bind(KeyPress.key(66, 0));
        key.set(binding);
        assertEquals(1, m.changesSinceBegin());
        m.undoChanges();
        assertEquals("A", binding.keyName());
        assertEquals(0, m.changesSinceBegin());
    }
    /** The player turns volume to 80 and subtitles off, then resets volume: one row left changed, by either count. */
    @Test
    void twoEditsAndOneResetLeaveOneChange() {
        Setting<Integer> vol = volumeSetting();
        Setting<Boolean> sub = subtitleSetting();
        SettingsModel m = new SettingsModel();
        m.add(vol);
        m.add(sub);
        m.begin();
        vol.set(80);
        sub.set(false);
        assertEquals(2, m.changedFromDefault());
        m.reset(vol);
        assertEquals(1, m.changedFromDefault());
        assertEquals(1, m.changesSinceBegin());
        assertEquals(50, volume);
    }
}
