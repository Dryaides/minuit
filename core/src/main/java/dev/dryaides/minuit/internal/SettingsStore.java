package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsFile;
import dev.dryaides.minuit.widget.SettingsModel;
import java.util.HashMap;
import java.util.Map;

public interface SettingsStore {

    boolean save(String name, SettingsModel model);

    void load(String name, SettingsModel model);

    static SettingsStore files() {
        return new SettingsStore() {
            @Override
            public boolean save(String name, SettingsModel model) {
                return SettingsFile.of(name, model).save();
            }

            @Override
            public void load(String name, SettingsModel model) {
                SettingsFile.of(name, model).load();
            }
        };
    }

    static SettingsStore memory() {
        Map<String, Map<String, Object>> saved = new HashMap<>();
        return new SettingsStore() {
            @Override
            public boolean save(String name, SettingsModel model) {
                Map<String, Object> values = new HashMap<>();
                for (Setting<?> s : model.settings()) values.put(s.id(), s.get());
                saved.put(name, values);
                return true;
            }

            @Override
            @SuppressWarnings("unchecked")
            public void load(String name, SettingsModel model) {
                Map<String, Object> values = saved.get(name);
                if (values == null) return;
                for (Setting<?> s : model.settings()) {
                    if (values.containsKey(s.id())) ((Setting<Object>) s).set(values.get(s.id()));
                }
            }
        };
    }
}
