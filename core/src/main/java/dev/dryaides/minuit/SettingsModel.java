package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * The settings of one screen: the opening snapshot ("Undo changes (n)"), the default check ("Changed (n)", reset),
 * the change listener where the mod saves, and where the player is, so a rebuilt panel opens where the old one was.
 */
@Incubating
public final class SettingsModel {

    private final Map<String, Setting<?>> settings = new LinkedHashMap<>();
    private final Map<String, Object> snapshot = new LinkedHashMap<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private final List<BooleanSupplier> views = new ArrayList<>();
    private String tab;

    // view state kept across panel rebuilds; authors never set it
    double scroll;
    String query = "";
    boolean changedOnly;

    public SettingsModel() {
    }

    /** Ids are unique in one model. */
    public <T> Setting<T> add(Setting<T> setting) {
        Objects.requireNonNull(setting, "setting");
        if (settings.containsKey(setting.id())) {
            throw new IllegalArgumentException("duplicate setting id " + setting.id());
        }
        setting.attach(this);
        settings.put(setting.id(), setting);
        snapshot.put(setting.id(), held(setting));
        return setting;
    }

    public List<Setting<?>> settings() {
        return Collections.unmodifiableList(new ArrayList<>(settings.values()));
    }

    /** Takes the snapshot "Undo changes" returns to. The host calls it when the screen opens. */
    public void begin() {
        for (Setting<?> s : settings.values()) snapshot.put(s.id(), held(s));
    }

    /** Number of settings whose value differs from the snapshot. */
    public int changesSinceBegin() {
        int n = 0;
        for (Setting<?> s : settings.values()) {
            if (!Objects.equals(held(s), snapshot.get(s.id()))) n++;
        }
        return n;
    }

    /** Puts every changed setting back to the snapshot, with one listener call. */
    public void undoChanges() {
        boolean any = false;
        for (Setting<?> s : settings.values()) {
            if (!Objects.equals(held(s), snapshot.get(s.id()))) {
                restore(s, snapshot.get(s.id()));
                any = true;
            }
        }
        if (any) changed();
    }

    /** Number of settings whose value differs from their default. */
    public int changedFromDefault() {
        int n = 0;
        for (Setting<?> s : settings.values()) {
            if (!s.isDefault()) n++;
        }
        return n;
    }

    public void reset(Setting<?> setting) {
        if (settings.get(setting.id()) != setting) {
            throw new IllegalArgumentException("setting " + setting.id() + " is not in this model");
        }
        if (setting.isDefault()) return;
        setting.resetQuietly();
        changed();
    }

    public void resetAll() {
        boolean any = false;
        for (Setting<?> s : settings.values()) {
            if (!s.isDefault()) {
                s.resetQuietly();
                any = true;
            }
        }
        if (any) changed();
    }

    /** Runs after any set, undo or reset; the mod saves here. */
    public SettingsModel onChange(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
        return this;
    }

    public String tab() {
        return tab;
    }

    public SettingsModel tab(String id) {
        this.tab = id;
        return this;
    }

    void changed() {
        for (Runnable l : new ArrayList<>(listeners)) l.run();
        for (BooleanSupplier v : new ArrayList<>(views)) {
            if (!v.getAsBoolean()) views.remove(v);
        }
    }

    /** A panel's listener: called after every change, dropped once it answers false (its panel is gone). */
    void watch(BooleanSupplier view) {
        views.add(view);
    }

    /** A key binding is one mutable object: the snapshot keeps what it holds, not the object itself. */
    private record Bind(KeyBinding binding, Object state) {
    }

    private static Object held(Setting<?> setting) {
        Object value = setting.get();
        return value instanceof KeyBinding binding ? new Bind(binding, binding.state()) : value;
    }

    @SuppressWarnings("unchecked")
    private static <T> void restore(Setting<T> setting, Object value) {
        if (value instanceof Bind bind) {
            bind.binding().restore(bind.state());
        } else {
            setting.setQuietly((T) value);
        }
    }
}
