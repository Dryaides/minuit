package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Palette.Role;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class ColorProfiles {

    /** The name of the profile the first edit creates when none is active. */
    public static final String FIRST = "Custom";
    public static final String ROLE = "role:";

    public enum Scope {
        GLOBAL("global"),
        MOD("mods"),
        KIND("kinds");

        final String key;

        Scope(String key) {
            this.key = key;
        }
    }

    interface Writer {
        void write(String text);
    }

    private final Supplier<String> readPlayer;
    private final Supplier<String> readPack;
    private final Writer write;
    private Map<String, Object> player;
    private Map<String, Object> pack;
    private boolean dirty;
    private volatile int generation;

    private volatile Map<String, Layer> mods = Map.of();
    private volatile Map<String, Layer> kinds = Map.of();
    private volatile Layer global;
    private volatile boolean indexed;

    private record Layer(Map<String, Integer> light, Map<String, Integer> dark) {
        Map<String, Integer> of(boolean darkVariant) {
            return darkVariant ? this.dark : this.light;
        }
    }

    ColorProfiles(Supplier<String> readPlayer, Supplier<String> readPack, Writer write) {
        this.readPlayer = readPlayer;
        this.readPack = readPack;
        this.write = write;
    }

    public static ColorProfiles files(Supplier<Path> player, Supplier<Path> pack) {
        return new ColorProfiles(() -> read(player.get()), () -> read(pack.get()), text -> {
            Path file = player.get();
            try {
                Files.createDirectories(file.getParent());
                Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(tmp, text + "\n", StandardCharsets.UTF_8);
                try {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ignored) {
            }
        });
    }

    public static ColorProfiles memory() {
        return of(null, null);
    }

    public static ColorProfiles of(String player, String pack) {
        return new ColorProfiles(() -> player, () -> pack, text -> { });
    }

    static ColorProfiles of(String player, String pack, Writer saved) {
        return new ColorProfiles(() -> player, () -> pack, saved);
    }

    private static String read(Path file) {
        try {
            return file != null && Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.UTF_8) : null;
        } catch (IOException e) {
            return null;
        }
    }

    public int generation() {
        return this.generation;
    }

    public Palette over(Palette p, String modId, boolean ownLook) {
        index();
        boolean dark = Accent.dark(p);
        Palette out = p;
        Layer g = this.global;
        if (!ownLook && g != null) {
            out = apply(out, g.of(dark));
        }
        Layer m = modId == null ? null : this.mods.get(modId.toLowerCase(Locale.ROOT));
        if (m != null) {
            out = apply(out, m.of(dark));
        }
        return out;
    }

    public boolean hasKinds() {
        index();
        return !this.kinds.isEmpty();
    }

    public Palette kind(Palette p, String modId, String kind) {
        index();
        if (modId == null || this.kinds.isEmpty()) {
            return null;
        }
        Layer k = this.kinds.get(kindKey(modId, kind));
        if (k == null) {
            return null;
        }
        Map<String, Integer> entries = k.of(Accent.dark(p));
        return entries.isEmpty() ? null : apply(p, entries);
    }

    public static String kindKey(String modId, String kind) {
        return modId.toLowerCase(Locale.ROOT) + "/" + kind;
    }

    static Palette apply(Palette p, Map<String, Integer> entries) {
        if (entries.isEmpty()) {
            return p;
        }
        Palette.Builder b = Palette.builder(p);
        for (RoleSteps.Group g : RoleSteps.Group.values()) {
            Integer c = entries.get(g.id);
            if (c != null) {
                g.write(b, p, c);
            }
        }
        for (Map.Entry<String, Integer> e : entries.entrySet()) {
            if (e.getKey().startsWith(ROLE)) {
                Role role = RoleSteps.role(e.getKey().substring(ROLE.length()));
                if (role != null) {
                    b.set(role, e.getValue());
                }
            }
        }
        return OfficialPalettes.derive(p, b.build());
    }

    private synchronized void index() {
        if (this.indexed) {
            return;
        }
        Map<String, Object> mine = activeProfile(player());
        Map<String, Object> packs = activeProfile(pack());
        Map<String, Layer> g = merge(packs, mine, Scope.GLOBAL);
        this.global = g.get("");
        this.mods = merge(packs, mine, Scope.MOD);
        this.kinds = merge(packs, mine, Scope.KIND);
        this.indexed = true;
    }

    private static Map<String, Layer> merge(Map<String, Object> under, Map<String, Object> over, Scope scope) {
        Map<String, Layer> out = new HashMap<>();
        for (Map<String, Object> profile : List.of(under, over)) {
            if (scope == Scope.GLOBAL) {
                add(out, "", map(profile.get(scope.key)));
            } else {
                for (Map.Entry<String, Object> e : map(profile.get(scope.key)).entrySet()) {
                    add(out, e.getKey().toLowerCase(Locale.ROOT), map(e.getValue()));
                }
            }
        }
        out.values().removeIf(l -> l.light.isEmpty() && l.dark.isEmpty());
        return Map.copyOf(out);
    }

    private static void add(Map<String, Layer> out, String key, Map<String, Object> variants) {
        Layer layer = out.computeIfAbsent(key, k -> new Layer(new LinkedHashMap<>(), new LinkedHashMap<>()));
        colours(map(variants.get("light")), layer.light);
        colours(map(variants.get("dark")), layer.dark);
    }

    private static void colours(Map<String, Object> from, Map<String, Integer> into) {
        for (Map.Entry<String, Object> e : from.entrySet()) {
            Integer c = parseHex(e.getValue());
            if (c != null) {
                into.put(e.getKey(), c);
            }
        }
    }

    public synchronized Map<String, Integer> entries(Scope scope, String key, boolean dark) {
        Map<String, Integer> out = new LinkedHashMap<>();
        colours(map(variants(activeProfile(player()), scope, key).get(dark ? "dark" : "light")), out);
        return out;
    }

    public synchronized Map<String, Integer> packEntries(Scope scope, String key, boolean dark) {
        Map<String, Integer> out = new LinkedHashMap<>();
        colours(map(variants(activeProfile(pack()), scope, key).get(dark ? "dark" : "light")), out);
        return out;
    }

    private static Map<String, Object> variants(Map<String, Object> profile, Scope scope, String key) {
        Map<String, Object> at = map(profile.get(scope.key));
        return scope == Scope.GLOBAL ? at : map(at.get(key.toLowerCase(Locale.ROOT)));
    }

    public synchronized String active() {
        String name = Json.str(player(), "active", null);
        return name != null && profiles(player()).containsKey(name) ? name : null;
    }

    public synchronized List<String> names() {
        return new ArrayList<>(profiles(player()).keySet());
    }

    public synchronized void set(Scope scope, String key, boolean dark, String id, Integer argb) {
        Map<String, Object> profile = editable();
        Map<String, Object> variants = place(profile, scope, key, argb != null);
        if (variants == null) {
            return;
        }
        String v = dark ? "dark" : "light";
        Map<String, Object> entries = child(variants, v, argb != null);
        if (entries == null) {
            return;
        }
        if (argb == null) {
            entries.remove(id);
        } else {
            entries.put(id, hex(argb));
        }
        prune(profile);
        changed();
    }

    public synchronized void reset(Scope scope, String key) {
        String name = active();
        if (name == null) {
            return;
        }
        Map<String, Object> profile = map(profiles(player()).get(name));
        if (scope == Scope.GLOBAL) {
            profile.remove(scope.key);
        } else {
            map(profile.get(scope.key)).remove(key.toLowerCase(Locale.ROOT));
        }
        prune(profile);
        changed();
    }

    public synchronized void activate(String name) {
        if (name == null) {
            player().remove("active");
        } else if (profiles(player()).containsKey(name)) {
            player().put("active", name);
        }
        changed();
    }

    public synchronized String create(String name, boolean fromCurrent) {
        String free = free(name == null || name.isBlank() ? FIRST : name.trim());
        String now = active();
        Object copy = fromCurrent && now != null ? copy(profiles(player()).get(now)) : new LinkedHashMap<>();
        profiles(player()).put(free, copy);
        player().put("active", free);
        changed();
        return free;
    }

    public synchronized boolean rename(String from, String to) {
        Map<String, Object> all = profiles(player());
        if (to == null || to.isBlank() || !all.containsKey(from) || all.containsKey(to.trim())) {
            return false;
        }
        Map<String, Object> rebuilt = new LinkedHashMap<>();
        all.forEach((k, v) -> rebuilt.put(k.equals(from) ? to.trim() : k, v));
        player().put("profiles", rebuilt);
        if (from.equals(Json.str(player(), "active", null))) {
            player().put("active", to.trim());
        }
        changed();
        return true;
    }

    public synchronized String duplicate(String name) {
        Map<String, Object> all = profiles(player());
        if (!all.containsKey(name)) {
            return null;
        }
        String free = free(name);
        all.put(free, copy(all.get(name)));
        changed();
        return free;
    }

    public synchronized void delete(String name) {
        if (profiles(player()).remove(name) != null) {
            if (name.equals(Json.str(player(), "active", null))) {
                player().remove("active");
            }
            changed();
        }
    }

    public synchronized void clear() {
        String name = active();
        if (name != null) {
            profiles(player()).put(name, new LinkedHashMap<>());
            changed();
        }
    }

    public synchronized String export(String name) {
        Object profile = profiles(player()).get(name);
        if (profile == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("minuit-colors", 1.0);
        out.put("name", name);
        out.put("profile", profile);
        return Json.write(out);
    }

    public synchronized String importText(String text) {
        Map<String, Object> in;
        try {
            in = Json.object(text == null ? null : text.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!(in.get("profile") instanceof Map)) {
            return null;
        }
        String free = free(Json.str(in, "name", FIRST));
        profiles(player()).put(free, copy(in.get("profile")));
        player().put("active", free);
        changed();
        return free;
    }

    public Map<String, Integer> globalEntries(boolean dark) {
        index();
        Layer g = this.global;
        return g == null ? Map.of() : Map.copyOf(g.of(dark));
    }

    public synchronized int[] trigger() {
        Map<String, Object> t = map(player().get("trigger"));
        if (t.isEmpty()) {
            return null;
        }
        return new int[] {"mouse".equals(Json.str(t, "kind", "mouse")) ? 1 : 0, Json.num(t, "code", 1), Json.num(t, "mods", 0)};
    }

    public synchronized void trigger(boolean mouse, int code, int mods) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("kind", mouse ? "mouse" : "key");
        t.put("code", (double) code);
        t.put("mods", (double) mods);
        player().put("trigger", t);
        this.dirty = true;
        save();
    }

    public synchronized void defaultTrigger() {
        if (player().remove("trigger") != null) {
            this.dirty = true;
            save();
        }
    }

    public synchronized String snapshot() {
        return Json.write(player());
    }

    public synchronized void restore(String snapshot) {
        this.player = parse(snapshot);
        changed();
    }

    public synchronized void save() {
        if (!this.dirty) {
            return;
        }
        this.dirty = false;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("version", 1.0);
        player().forEach((k, v) -> {
            if (!"version".equals(k)) {
                out.put(k, v);
            }
        });
        this.write.write(Json.write(out));
    }

    private void changed() {
        this.dirty = true;
        this.indexed = false;
        this.generation++;
        ThemeGeneration.bump();
    }

    private Map<String, Object> editable() {
        String name = active();
        if (name == null) {
            name = free(FIRST);
            profiles(player()).put(name, new LinkedHashMap<>());
            player().put("active", name);
        }
        return map(profiles(player()).get(name));
    }

    private static Map<String, Object> place(Map<String, Object> profile, Scope scope, String key, boolean make) {
        Map<String, Object> at = child(profile, scope.key, make);
        if (at == null || scope == Scope.GLOBAL) {
            return at;
        }
        return child(at, key.toLowerCase(Locale.ROOT), make);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> child(Map<String, Object> parent, String key, boolean make) {
        Object v = parent.get(key);
        if (v instanceof Map) {
            return (Map<String, Object>) v;
        }
        if (!make) {
            return null;
        }
        Map<String, Object> made = new LinkedHashMap<>();
        parent.put(key, made);
        return made;
    }

    @SuppressWarnings("unchecked")
    private static boolean prune(Map<String, Object> m) {
        m.values().removeIf(v -> v instanceof Map && prune((Map<String, Object>) v));
        return m.isEmpty();
    }

    private String free(String name) {
        Map<String, Object> all = profiles(player());
        if (!all.containsKey(name)) {
            return name;
        }
        for (int i = 2; ; i++) {
            String next = name + " " + i;
            if (!all.containsKey(next)) {
                return next;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Object copy(Object v) {
        if (v instanceof Map) {
            Map<String, Object> out = new LinkedHashMap<>();
            ((Map<String, Object>) v).forEach((k, x) -> out.put(k, copy(x)));
            return out;
        }
        if (v instanceof List) {
            List<Object> out = new ArrayList<>();
            ((List<Object>) v).forEach(x -> out.add(copy(x)));
            return out;
        }
        return v;
    }

    private Map<String, Object> player() {
        if (this.player == null) {
            this.player = parse(this.readPlayer.get());
        }
        return this.player;
    }

    private Map<String, Object> pack() {
        if (this.pack == null) {
            this.pack = parse(this.readPack.get());
        }
        return this.pack;
    }

    private static Map<String, Object> parse(String text) {
        try {
            return Json.object(text);
        } catch (IllegalArgumentException e) {
            return new LinkedHashMap<>();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> profiles(Map<String, Object> file) {
        Object v = file.get("profiles");
        if (v instanceof Map) {
            return (Map<String, Object>) v;
        }
        Map<String, Object> made = new LinkedHashMap<>();
        file.put("profiles", made);
        return made;
    }

    private static Map<String, Object> activeProfile(Map<String, Object> file) {
        Map<String, Object> all = map(file.get("profiles"));
        String name = Json.str(file, "active", null);
        if (name != null) {
            return map(all.get(name));
        }
        return all.size() == 1 ? map(all.values().iterator().next()) : Map.of();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object v) {
        return v instanceof Map ? (Map<String, Object>) v : new LinkedHashMap<>();
    }

    public static Integer parseHex(Object v) {
        if (!(v instanceof String t)) {
            return null;
        }
        String s = t.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() != 6 && s.length() != 8) {
            return null;
        }
        for (int i = 0; i < s.length(); i++) {
            if (Character.digit(s.charAt(i), 16) < 0 || s.charAt(i) > 'f') {
                return null;
            }
        }
        long n = Long.parseLong(s, 16);
        return s.length() == 6 ? (int) (n | 0xFF000000L) : (int) n;
    }

    public static String hex(int argb) {
        return (argb >>> 24) == 0xFF ? String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF)
                : String.format(Locale.ROOT, "#%08X", argb);
    }
}
