package dev.dryaides.minuit.internal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.dryaides.minuit.Setting;
import dev.dryaides.minuit.SettingsModel;
import dev.dryaides.minuit.internal.port.Platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * The gson side of {@link dev.dryaides.minuit.SettingsFile}, kept here so nothing a draw path or the browser build
 * reaches names gson. It holds the last root read, so keys no setting claims are written back untouched.
 */
public final class SettingsJson {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private JsonObject root = new JsonObject();

    public SettingsJson(Path file) {
        this.file = file;
    }

    /** Reads the file into the model; a missing or broken file puts every default back and logs one line. */
    public void load(SettingsModel model) {
        JsonObject read;
        try {
            if (!Files.isRegularFile(file)) {
                Platform.note("[minuit] " + file.getFileName() + " not found, settings at their defaults");
                root = new JsonObject();
                resetPlain(model);
                return;
            }
            JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) throw new IllegalStateException("not a JSON object");
            read = parsed.getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            Platform.note("[minuit] " + file.getFileName() + " unreadable (" + e.getMessage()
                    + "), settings at their defaults");
            root = new JsonObject();
            resetPlain(model);
            return;
        }
        root = read;
        for (Setting<?> s : model.settings()) {
            JsonElement value = read.get(s.id());
            if (value == null || !value.isJsonPrimitive()) {
                if (plain(s)) model.reset(s);
                continue;
            }
            apply(model, s, value.getAsJsonPrimitive());
        }
    }

    /** Writes every setting over the root last read, through a temp file then a move. */
    public void save(SettingsModel model) throws IOException {
        for (Setting<?> s : model.settings()) {
            JsonPrimitive value = primitive(s.get());
            if (value != null) root.add(s.id(), value);
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** A key binding or any other object has no plain JSON value here, so the file leaves it alone. */
    private static boolean plain(Setting<?> s) {
        Object kind = s.defaultValue() != null ? s.defaultValue() : s.get();
        return kind instanceof Boolean || kind instanceof Number || kind instanceof String || kind instanceof Enum;
    }

    private static void resetPlain(SettingsModel model) {
        for (Setting<?> s : model.settings()) {
            if (plain(s)) model.reset(s);
        }
    }

    private static JsonPrimitive primitive(Object v) {
        if (v instanceof Boolean) return new JsonPrimitive((Boolean) v);
        if (v instanceof Number) return new JsonPrimitive((Number) v);
        if (v instanceof String) return new JsonPrimitive((String) v);
        if (v instanceof Enum) return new JsonPrimitive(((Enum<?>) v).name());
        return null;
    }

    /** A value of the wrong kind leaves that setting at its default; the other keys still load. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void apply(SettingsModel model, Setting<?> s, JsonPrimitive p) {
        Object kind = s.defaultValue() != null ? s.defaultValue() : s.get();
        Object value = null;
        try {
            if (kind instanceof Boolean && p.isBoolean()) value = p.getAsBoolean();
            else if (kind instanceof Integer && p.isNumber()) value = p.getAsInt();
            else if (kind instanceof Long && p.isNumber()) value = p.getAsLong();
            else if (kind instanceof Float && p.isNumber()) value = p.getAsFloat();
            else if (kind instanceof Double && p.isNumber()) value = p.getAsDouble();
            else if (kind instanceof String && p.isString()) value = p.getAsString();
            else if (kind instanceof Enum && p.isString()) value = Enum.valueOf(((Enum) kind).getDeclaringClass(), p.getAsString());
        } catch (RuntimeException e) {
            value = null;
        }
        if (value == null) {
            if (plain(s)) model.reset(s);
            return;
        }
        ((Setting) s).set(value);
    }
}
