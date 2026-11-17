package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.SettingsJson;
import dev.dryaides.minuit.internal.port.Platform;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

/**
 * A settings model kept as one JSON file, {@code config/<name>.json}, each setting under its id. Booleans, numbers,
 * strings and enums (by constant name) are stored; key bindings are not. Keys no setting claims stay in the file.
 * A missing or broken file puts the defaults back and logs one line.
 *
 * <pre>{@code
 * SettingsFile file = SettingsFile.of("mymod", model).load();
 * model.onChange(file::save);
 * }</pre>
 */
@Incubating
public final class SettingsFile {

    private final SettingsModel model;
    private final Path path;
    private final SettingsJson json;

    private SettingsFile(Path path, SettingsModel model) {
        this.path = Objects.requireNonNull(path, "path");
        this.model = Objects.requireNonNull(model, "model");
        this.json = new SettingsJson(path);
    }

    /** {@code config/<name>.json} in the game folder. */
    @Incubating
    public static SettingsFile of(String name, SettingsModel model) {
        return new SettingsFile(Platform.gameDir().resolve("config").resolve(name + ".json"), model);
    }

    /** Any path, for a file outside the config folder. */
    @Incubating
    public static SettingsFile at(Path path, SettingsModel model) {
        return new SettingsFile(path, model);
    }

    @Incubating
    public Path path() {
        return path;
    }

    /** Reads the file into the model's settings. */
    @Incubating
    public SettingsFile load() {
        json.load(model);
        return this;
    }

    /** Writes the settings; false if the file could not be written, with one line in the log. */
    @Incubating
    public boolean save() {
        try {
            json.save(model);
            return true;
        } catch (IOException e) {
            Platform.note("[minuit] could not write " + path.getFileName() + ": " + e.getMessage());
            return false;
        }
    }
}
