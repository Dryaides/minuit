package dev.dryaides.minuit.internal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.dryaides.minuit.widget.HudMode;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.internal.ThemeChoices;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientConfigFile {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String OLD_OWN = "own";
    /**
     * Families merged into another, by saved id: the family it became, the chroma that keeps its colours when the
     * file names none, the variant it forces (null keeps the saved one) and the chromas that left with it. Wiki
     * joined Bedrock and lives on as Bedrock's wiki chroma. Glass became a mode: a glass
     * choice reads as Vanilla in glass, its own chromas clear and green gone to the family's first.
     */
    private static final Map<String, Merged> MERGED = Map.of(
            "wiki", new Merged("bedrock", "wiki", null, Set.of()),
            "glass", new Merged("vanilla", "", ThemeChoice.Variant.GLASS, Set.of("clear", "green")),
            "leather", new Merged("bubbly", "cream", null, Set.of("paper")));

    private record Merged(String family, String chroma, ThemeChoice.Variant variant, Set<String> gone) {
    }

    private ClientConfigFile() {
    }

    public record TabPlace(boolean shown, int offsetX, int offsetY) {
        public static final TabPlace DEFAULT = new TabPlace(false, 0, 0);
    }

    public static final class Settings {
        public static final Settings NONE = new Settings(new JsonObject(), null, Map.of());
        private static final Object ABSENT = new Object();

        private final JsonObject own;
        private final JsonObject pack;
        private final ThemeChoices choices;
        private final Map<dev.dryaides.minuit.Feature, Set<String>> asks;
        private final Map<ClientKey<?>, Object> read = new ConcurrentHashMap<>();

        private Settings(JsonObject own, JsonObject pack, Map<dev.dryaides.minuit.Feature, Set<String>> asks) {
            this.own = own;
            this.pack = pack;
            this.choices = choicesOf(own, pack);
            this.asks = asks;
        }

        public Settings withAsks(Map<dev.dryaides.minuit.Feature, Set<String>> asks) {
            return new Settings(this.own, this.pack, Map.copyOf(asks));
        }

        public Set<String> withheld() {
            return get(FeatureAsks.WITHHELD);
        }

        private boolean asked(dev.dryaides.minuit.Feature feature) {
            Set<String> mods = this.asks.get(feature);
            if (mods == null) {
                return false;
            }
            Set<String> withheld = withheld();
            for (String mod : mods) {
                if (!withheld.contains(mod)) {
                    return true;
                }
            }
            return false;
        }

        public Map<String, String> ownEntries() {
            Map<String, String> out = new java.util.TreeMap<>();
            this.own.entrySet().forEach(e -> {
                if (!"version".equals(e.getKey())) {
                    out.put(e.getKey(), e.getValue().toString());
                }
            });
            return out;
        }

        public ThemeChoices choices() {
            return this.choices;
        }

        @SuppressWarnings("unchecked")
        public <T> T get(ClientKey<T> key) {
            Object value = this.read.get(key);
            if (value == null) {
                // Not computeIfAbsent: an asked key reads WITHHELD through get, a nested update the map refuses.
                T t = valueOf(key);
                Object prior = this.read.putIfAbsent(key, t == null ? ABSENT : t);
                value = prior != null ? prior : t == null ? ABSENT : t;
            }
            return value == ABSENT ? null : (T) value;
        }

        private <T> T valueOf(ClientKey<T> key) {
            T mine = key.read(plain(this.own.get(key.key())));
            if (mine != null) {
                return mine;
            }
            if (key.fromPack() && this.pack != null) {
                T theirs = key.read(plain(this.pack.get(key.key())));
                if (theirs != null) {
                    return theirs;
                }
            }
            if (key.feature() != null && asked(key.feature())) {
                return key.asked();
            }
            return key.fallback();
        }

        public boolean isSet(ClientKey<?> key) {
            return key.read(plain(this.own.get(key.key()))) != null;
        }

        public boolean packSets(ClientKey<?> key) {
            return key.fromPack() && this.pack != null && key.read(plain(this.pack.get(key.key()))) != null;
        }

        public <T> Settings with(ClientKey<T> key, T value) {
            JsonObject next = this.own.deepCopy();
            if (value == null) {
                next.remove(key.key());
            } else {
                next.add(key.key(), json(key.write(value)));
            }
            return new Settings(next, this.pack, this.asks);
        }

        public Settings withChoices(ThemeChoices picked) {
            JsonObject next = this.own.deepCopy();
            if (!Objects.equals(picked.global(), this.choices.global())) {
                if (picked.global() == null) {
                    next.remove("global");
                } else {
                    next.add("global", json(picked.global()));
                }
            }
            JsonObject mods = new JsonObject();
            picked.mods().forEach((id, choice) -> mods.add(id, choice == null ? JsonNull.INSTANCE : json(choice)));
            next.add("mods", mods);
            if (picked.ownLook().isEmpty()) {
                next.remove("ownLook");
            } else {
                JsonArray marks = new JsonArray();
                picked.ownLook().forEach(marks::add);
                next.add("ownLook", marks);
            }
            return new Settings(next, this.pack, this.asks);
        }

        private static ThemeChoices choicesOf(JsonObject own, JsonObject pack) {
            ThemeChoice global = choice(own.get("global"));
            if (global == null && pack != null) {
                global = choice(pack.get("global"));
            }
            Map<String, ThemeChoice> mods = new LinkedHashMap<>();
            if (own.get("mods") instanceof JsonObject byMod) {
                byMod.entrySet().forEach(e -> mods.put(e.getKey(), choice(e.getValue())));
            }
            Set<String> ownLook = new TreeSet<>();
            if (own.get("ownLook") instanceof JsonArray marks) {
                marks.forEach(m -> {
                    if (m.isJsonPrimitive() && m.getAsJsonPrimitive().isString()) {
                        ownLook.add(m.getAsString());
                    }
                });
            }
            return new ThemeChoices(global, mods, ownLook);
        }
    }

    public static boolean playerList(Settings player, Settings pack, boolean serverAsks) {
        Settings s = pack == null ? player : resolve(player, pack);
        ClientKey<Boolean> key = ServerPlayerList.KEY;
        return s.isSet(key) || s.packSets(key) ? s.get(key) : serverAsks || s.get(key);
    }

    public static Settings resolve(Settings player, Settings pack) {
        return new Settings(player.own, pack == null ? player.pack : pack.own, player.asks);
    }

    /** The file's shape since 3.0: a key the file names is the player's, whatever its value. */
    private static final int VERSION = 3;

    /**
     * The keys a 2.x file wrote every time, with the value it wrote when the player had left them alone: in a file
     * without {@code version}, a key at that value reads as unset. 2.x wrote the theme tab shown at no offset.
     */
    private static final List<Map.Entry<ClientKey<?>, Object>> UNSET_IN_2X = List.of(
            Map.entry(ContainerTab.KEY, new TabPlace(true, 0, 0)),
            Map.entry(ItemTips.KEY, ItemTips.GAME),
            Map.entry(WholeGame.KEY, false),
            Map.entry(GameToasts.KEY, GameToasts.GAME),
            Map.entry(ToastLeave.KEY, ToastLeave.FADE),
            Map.entry(ChatBubbles.KEY, false),
            Map.entry(HostState.HUD_MODE, HudMode.FULL));

    public static Settings parse(String text) {
        JsonObject root = object(text);
        if (integer(root, "version") < VERSION) {
            from2x(root);
        }
        if (!root.has("itemTips") && flag(root, "themedItemTips")) {
            root.addProperty("itemTips", "themed");
        }
        root.remove("themedItemTips");
        root.remove("version");
        return new Settings(root, null, java.util.Collections.emptyMap());
    }

    public static Settings parsePack(String text) {
        return new Settings(object(text), null, java.util.Collections.emptyMap());
    }

    private static JsonObject object(String text) {
        try {
            if (JsonParser.parseString(text) instanceof JsonObject root) {
                return root;
            }
        } catch (JsonParseException e) {
        }
        return new JsonObject();
    }

    /** A 2.x file: its {@code theme} becomes the global choice, its untouched switches unset. */
    private static void from2x(JsonObject root) {
        if (!root.has("global") && !root.has("mods") && root.get("theme") instanceof JsonObject old
                && !OLD_OWN.equals(string(old, "family"))) {
            root.add("global", old);
        }
        root.remove("theme");
        for (Map.Entry<ClientKey<?>, Object> unset : UNSET_IN_2X) {
            String key = unset.getKey().key();
            if (unset.getValue().equals(unset.getKey().read(plain(root.get(key))))) {
                root.remove(key);
            }
        }
    }

    public static String write(Settings settings) {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        if (!settings.own.has("mods")) {
            root.add("mods", new JsonObject());
        }
        if (!settings.own.has(HostState.REDUCED_MOTION.key())) {
            root.addProperty(HostState.REDUCED_MOTION.key(), false);
        }
        settings.own.entrySet().forEach(e -> root.add(e.getKey(), e.getValue().deepCopy()));
        return GSON.toJson(root) + "\n";
    }

    private static Object plain(JsonElement e) {
        if (e == null || e.isJsonNull()) {
            return null;
        }
        if (e instanceof JsonPrimitive p) {
            return p.isBoolean() ? Boolean.valueOf(p.getAsBoolean()) : p.isNumber() ? p.getAsNumber() : p.getAsString();
        }
        if (e instanceof JsonArray a) {
            List<Object> list = new ArrayList<>();
            a.forEach(x -> list.add(plain(x)));
            return list;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        e.getAsJsonObject().entrySet().forEach(x -> map.put(x.getKey(), plain(x.getValue())));
        return map;
    }

    private static JsonElement json(Object plain) {
        if (plain == null) {
            return JsonNull.INSTANCE;
        }
        if (plain instanceof Boolean b) {
            return new JsonPrimitive(b);
        }
        if (plain instanceof Number n) {
            return new JsonPrimitive(n);
        }
        if (plain instanceof Map<?, ?> m) {
            JsonObject o = new JsonObject();
            m.forEach((k, v) -> o.add(String.valueOf(k), json(v)));
            return o;
        }
        if (plain instanceof List<?> l) {
            JsonArray a = new JsonArray();
            l.forEach(v -> a.add(json(v)));
            return a;
        }
        return new JsonPrimitive(String.valueOf(plain));
    }

    public static Settings load(Path file) {
        try {
            if (Files.isRegularFile(file)) {
                return parse(Files.readString(file, StandardCharsets.UTF_8));
            }
            save(file, Settings.NONE);
        } catch (IOException ignored) {
        }
        return Settings.NONE;
    }

    public static Settings loadPack(Path file) {
        try {
            if (Files.isRegularFile(file)) {
                return parsePack(Files.readString(file, StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
        }
        return Settings.NONE;
    }

    public static void save(Path file, Settings settings) throws IOException {
        JsonObject root = JsonParser.parseString(write(settings)).getAsJsonObject();
        JsonArray seen = seenArray(file);
        if (seen.size() > 0) {
            root.add(HINTS_SEEN, seen);
        }
        writeRoot(file, root);
    }

    private static final String HINTS_SEEN = "hintsSeen";

    public static Set<String> hintsSeen(Path file) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        seenArray(file).forEach(e -> {
            if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
                keys.add(e.getAsString());
            }
        });
        return keys;
    }

    public static void markHintSeen(Path file, String key) throws IOException {
        JsonObject root = readRoot(file);
        JsonArray seen = root.get(HINTS_SEEN) instanceof JsonArray old ? old
                : new JsonArray();
        for (JsonElement e : seen) {
            if (e.isJsonPrimitive() && key.equals(e.getAsString())) {
                return;
            }
        }
        seen.add(key);
        root.add(HINTS_SEEN, seen);
        writeRoot(file, root);
    }

    private static JsonArray seenArray(Path file) {
        return readRoot(file).get(HINTS_SEEN) instanceof JsonArray seen ? seen
                : new JsonArray();
    }

    private static JsonObject readRoot(Path file) {
        try {
            if (Files.isRegularFile(file)) {
                JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                if (root instanceof JsonObject o) {
                    return o;
                }
            }
        } catch (IOException | JsonParseException | IllegalStateException ignored) {
        }
        return new JsonObject();
    }

    private static void writeRoot(Path file, JsonObject root) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static ThemeChoice choiceOf(Object plain) {
        return plain instanceof Map<?, ?> ? choice(json(plain)) : null;
    }

    public static Object plainOf(ThemeChoice choice) {
        return plain(json(choice));
    }

    private static ThemeChoice choice(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject o = element.getAsJsonObject();
        String family = string(o, "family");
        if (family == null || family.isBlank()) {
            return null;
        }
        String chroma = string(o, "chroma");
        ThemeChoice.Variant variant = ThemeChoice.Variant.parse(string(o, "variant"));
        Merged merged = MERGED.get(family);
        if (merged != null) {
            family = merged.family();
            chroma = chroma == null || chroma.isBlank() || merged.gone().contains(chroma) ? merged.chroma() : chroma;
            variant = merged.variant() == null ? variant : merged.variant();
        }
        // paper was offered under every family before it left: a saved one reads as cream
        if ("paper".equals(chroma)) {
            chroma = "cream";
        }
        return new ThemeChoice(family, chroma, variant, accent(string(o, "accent")));
    }

    private static boolean flag(JsonObject o, String key) {
        JsonElement flag = o.get(key);
        return flag != null && flag.isJsonPrimitive() && flag.getAsJsonPrimitive().isBoolean() && flag.getAsBoolean();
    }

    private static int integer(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsInt() : 0;
    }

    /** The saved accent id; "dryaides", a preset of the first releases, became "midnight". */
    private static String accent(String id) {
        return "dryaides".equals(id) ? "midnight" : id;
    }

    private static JsonObject json(ThemeChoice choice) {
        JsonObject o = new JsonObject();
        o.addProperty("family", choice.family());
        o.addProperty("chroma", choice.chroma());
        o.addProperty("variant", choice.variant().id());
        if (!choice.accent().isEmpty()) {
            o.addProperty("accent", choice.accent());
        }
        return o;
    }

    private static String string(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : null;
    }
}
