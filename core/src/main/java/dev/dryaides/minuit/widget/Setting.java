package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.KeyBinding;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * One value of a settings screen: an id, a default, and how to read and write it. The mod keeps its own storage;
 * the setting only forwards to the supplier and consumer it was given.
 */
public final class Setting<T> {

    private final String id;
    private final Supplier<T> defaultValue;
    private final Supplier<T> get;
    private final Consumer<T> set;
    private SettingsModel model;

    private Setting(String id, Supplier<T> defaultValue, Supplier<T> get, Consumer<T> set) {
        this.id = Objects.requireNonNull(id, "id");
        this.defaultValue = defaultValue;
        this.get = Objects.requireNonNull(get, "get");
        this.set = Objects.requireNonNull(set, "set");
    }

    public static <T> Setting<T> of(String id, T defaultValue, Supplier<T> get, Consumer<T> set) {
        return new Setting<>(id, () -> defaultValue, get, set);
    }

    static <T> Setting<T> withLiveDefault(String id, Supplier<T> defaultValue, Supplier<T> get, Consumer<T> set) {
        return new Setting<>(id, Objects.requireNonNull(defaultValue, "defaultValue"), get, set);
    }

    public String id() {
        return id;
    }

    public T defaultValue() {
        return defaultValue.get();
    }

    public T get() {
        return get.get();
    }

    /** Calls the mod's setter, then the listeners of the model this setting was added to. */
    public void set(T value) {
        set.accept(value);
        if (model != null) model.changed();
    }

    /** A key binding is one mutable object that holds its own default, so it answers for itself. */
    public boolean isDefault() {
        T value = get();
        if (value instanceof KeyBinding) {
            return ((KeyBinding) value).isDefault();
        }
        return Objects.equals(value, defaultValue.get());
    }

    /** Puts the default back without telling the model; a key binding resets itself, its default is itself. */
    void resetQuietly() {
        T value = get();
        if (value instanceof KeyBinding) {
            ((KeyBinding) value).reset();
        } else {
            set.accept(defaultValue.get());
        }
    }

    void setQuietly(T value) {
        set.accept(value);
    }

    void attach(SettingsModel model) {
        if (this.model != null && this.model != model) {
            throw new IllegalStateException("setting " + id + " already belongs to another model");
        }
        this.model = model;
    }
}
