package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.internal.GlassPalette;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.ScreenBackground;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class ThemeFiles {

    public static final String ROOT = "minuit";

    private static final String THEMES = "themes";
    private static final String CHROMAS = "chromas";
    private static final String SERIES = "series";
    private static final Map<Palette, int[]> SERIES_OF = new java.util.concurrent.ConcurrentHashMap<>();
    private static final String PALETTES = "palettes";
    private static final String ACCENTS = "accents";
    private static final String BACKGROUNDS = "backgrounds";
    private static volatile Map<String, int[]> seriesPalettes = Map.of();
    private static final String FAMILY_FILE = "family.json";
    private static final int DEFAULT_ORDER = 100;
    private static final Palette.Role[] ROLES = Palette.Role.values();
    private static final String[] ROLE_NAMES = new String[ROLES.length];

    static {
        for (int i = 0; i < ROLES.length; i++) {
            StringBuilder name = new StringBuilder();
            for (String word : ROLES[i].name().toLowerCase(Locale.ROOT).split("_")) {
                name.append(name.length() == 0 ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1));
            }
            ROLE_NAMES[i] = name.toString();
        }
    }

    private ThemeFiles() {
    }

    public record Entry(String source, String namespace, String path, String text) {
    }

    public static final class BadFile extends Exception {
        public BadFile(String field, String message) {
            super(field.isEmpty() ? message : field + ": " + message);
        }
    }

    public record FamilyFile(FrameStyle style, int order, boolean privateOnly, List<String> chromas,
                             Map<ThemeChoice.Variant, List<Override>> override, ImageFamily.Sheet sprites, dev.dryaides.minuit.widget.TitleFont titleFont) {
    }

    public record Override(int role, boolean alphaOnly, int value) {
    }

    public record ChromaFile(int order, Palette light, Palette dark) {
    }

    public static FamilyFile family(String text) throws BadFile {
        Map<String, Object> root = object(text);
        String name = string(root, "style");
        FrameStyle style = FrameStyles.byName(name);
        if (style == null) {
            throw new BadFile("style", "no drawing style named \"" + name + "\", known: " + FrameStyles.names());
        }
        boolean privateOnly = false;
        Object flag = root.get("private");
        if (flag != null) {
            if (!(flag instanceof Boolean b)) {
                throw new BadFile("private", "not true or false");
            }
            privateOnly = b;
        }
        List<String> chromas = new ArrayList<>();
        Object list = root.get("chromas");
        if (list != null) {
            if (!(list instanceof List<?> ids)) {
                throw new BadFile("chromas", "not a list of chroma ids");
            }
            for (Object id : ids) {
                if (!(id instanceof String chroma)) {
                    throw new BadFile("chromas", Json.write(id) + " is not a chroma id");
                }
                chromas.add(chroma.trim().toLowerCase(Locale.ROOT));
            }
        }
        ImageFamily.Sheet sprites = root.containsKey("sprites") ? ImageFamily.parse(root.get("sprites")) : null;
        return new FamilyFile(style, order(root), privateOnly, chromas, override(root.get("override")), sprites,
                titleFont(root.get("titleFont")));
    }

    private static dev.dryaides.minuit.widget.TitleFont titleFont(Object e) throws BadFile {
        if (e == null) {
            return null;
        }
        if (e instanceof Boolean b) {
            return b ? dev.dryaides.minuit.widget.TitleFont.builtIn() : null;
        }
        if (e instanceof String id) {
            try {
                return dev.dryaides.minuit.widget.TitleFont.load(id);
            } catch (IllegalArgumentException bad) {
                throw new BadFile("titleFont", bad.getMessage());
            }
        }
        throw new BadFile("titleFont", "not true or a font id");
    }

    private static Map<ThemeChoice.Variant, List<Override>> override(Object element) throws BadFile {
        Map<ThemeChoice.Variant, List<Override>> out = new EnumMap<>(ThemeChoice.Variant.class);
        if (element == null) {
            return out;
        }
        Map<String, Object> halves = asObject(element);
        if (halves == null) {
            throw new BadFile("override", "not an object");
        }
        Map<String, Integer> index = roleIndex();
        for (Map.Entry<String, Object> half : halves.entrySet()) {
            String where = "override." + half.getKey();
            ThemeChoice.Variant variant = switch (half.getKey()) {
                case "light" -> ThemeChoice.Variant.LIGHT;
                case "dark" -> ThemeChoice.Variant.DARK;
                case "glass" -> ThemeChoice.Variant.GLASS;
                default -> throw new BadFile(where, "unknown variant, use light, dark or glass");
            };
            Map<String, Object> values = asObject(half.getValue());
            if (values == null) {
                throw new BadFile(where, "not an object");
            }
            List<Override> roles = new ArrayList<>();
            for (Map.Entry<String, Object> role : values.entrySet()) {
                String field = where + "." + role.getKey();
                Integer at = index.get(role.getKey());
                if (at == null) {
                    throw new BadFile(field, "unknown role");
                }
                Object value = role.getValue();
                String text = value instanceof String t ? t : "";
                if (text.length() == 3 && hex(text)) {
                    roles.add(new Override(at, true, Integer.parseInt(text.substring(1), 16)));
                } else {
                    roles.add(new Override(at, false, colour(value, field)));
                }
            }
            out.put(variant, roles);
        }
        return out;
    }

    public static ChromaFile chroma(String text) throws BadFile {
        Map<String, Object> root = object(text);
        Map<String, Object> halves = asObject(root.get("variants"));
        if (halves == null) {
            throw new BadFile("variants", "missing, or not an object");
        }
        for (String key : halves.keySet()) {
            if (!key.equals("light") && !key.equals("dark")) {
                throw new BadFile("variants." + key, "unknown variant, use light or dark");
            }
        }
        Palette light = halves.containsKey("light") ? palette(halves.get("light"), "variants.light") : null;
        Palette dark = halves.containsKey("dark") ? palette(halves.get("dark"), "variants.dark") : null;
        if (light == null && dark == null) {
            throw new BadFile("variants", "needs light, dark or both");
        }
        return new ChromaFile(order(root), light, dark);
    }

    private static final Set<String> OPTIONAL = Set.of("link", "backdrop", "line", "mark", "slot", "value");

    public static Palette palette(Object element, String where) throws BadFile {
        Map<String, Object> o = asObject(element);
        if (o == null) {
            throw new BadFile(where, "not an object");
        }
        Map<String, Integer> index = roleIndex();
        for (String key : o.keySet()) {
            if (!index.containsKey(key) && !SERIES.equals(key)) {
                throw new BadFile(where + "." + key, "unknown role");
            }
        }
        int[] colours = new int[ROLES.length];
        for (int i = 0; i < ROLES.length; i++) {
            String field = where + "." + ROLE_NAMES[i];
            Object value = o.get(ROLE_NAMES[i]);
            if (value == null) {
                if (OPTIONAL.contains(ROLE_NAMES[i])) {
                    continue;
                }
                throw new BadFile(field, "missing");
            }
            colours[i] = colour(value, field);
        }
        Palette palette = build(colours);
        Object series = o.get(SERIES);
        if (series != null) {
            if (!(series instanceof List<?> stops) || stops.isEmpty()) {
                throw new BadFile(where + "." + SERIES, "not a list of colours");
            }
            int[] list = new int[stops.size()];
            for (int i = 0; i < list.length; i++) {
                list[i] = colour(stops.get(i), where + "." + SERIES + "[" + i + "]");
            }
            SERIES_OF.put(palette, list);
        }
        return palette;
    }

    private static Accent accent(String id, Map<String, Object> root) throws BadFile {
        for (String key : root.keySet()) {
            if (!key.equals("order") && !key.equals("light") && !key.equals("dark")) {
                throw new BadFile(key, "unknown field, use order, light and dark");
            }
        }
        for (String key : new String[] {"light", "dark"}) {
            if (!root.containsKey(key)) {
                throw new BadFile(key, "missing");
            }
        }
        return new Accent(id, colour(root.get("light"), "light") | 0xFF000000,
                colour(root.get("dark"), "dark") | 0xFF000000);
    }

    public static List<Accent> builtInAccents() {
        List<Accent> out = new ArrayList<>();
        for (String id : Accent.BUILT_IN) {
            String path = "/assets/minuit/" + ROOT + "/" + ACCENTS + "/" + id + ".json";
            try (InputStream in = ThemeFiles.class.getResourceAsStream(path)) {
                if (in == null) {
                    throw new IllegalStateException("minuit built-in theme file missing: " + path);
                }
                out.add(accent(id, object(new String(in.readAllBytes(), StandardCharsets.UTF_8))));
            } catch (IOException | BadFile e) {
                throw new IllegalStateException("minuit built-in theme file " + path + ": " + e.getMessage(), e);
            }
        }
        return out;
    }

    public static int[] seriesPalette(String id) {
        return seriesPalettes.get(id);
    }

    public static int[] seriesPaletteFile(String text) throws BadFile {
        Map<String, Object> root;
        try {
            root = asObject(Json.parse(text));
        } catch (IllegalArgumentException e) {
            root = null;
        }
        if (root == null) {
            throw new BadFile("file", "not a JSON object");
        }
        if (!(root.get("colors") instanceof List<?> colors) || colors.isEmpty()) {
            throw new BadFile("colors", "missing, or not a list of colours");
        }
        int[] out = new int[colors.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = colour(colors.get(i), "colors[" + i + "]") | 0xFF000000;
        }
        return out;
    }

    public static int[] series(Palette palette) {
        return SERIES_OF.get(palette);
    }

    public static Palette apply(Palette palette, List<Override> overrides) {
        if (palette == null || overrides == null || overrides.isEmpty()) {
            return palette;
        }
        int[] colours = new int[ROLES.length];
        for (int i = 0; i < ROLES.length; i++) {
            colours[i] = palette.get(ROLES[i]);
        }
        for (Override o : overrides) {
            colours[o.role()] = o.alphaOnly() ? o.value() << 24 | colours[o.role()] & 0xFFFFFF : o.value();
        }
        Palette applied = build(colours);
        int[] series = SERIES_OF.get(palette);
        if (series != null) {
            SERIES_OF.put(applied, series);
        }
        return applied;
    }

    static int colour(Object value, String field) throws BadFile {
        String text = value instanceof String t ? t : "";
        if (!(text.length() == 7 || text.length() == 9) || !hex(text)) {
            throw new BadFile(field, Json.write(value) + " is not a colour, use #RRGGBB or #AARRGGBB");
        }
        long rgb = Long.parseLong(text.substring(1), 16);
        return (int) (text.length() == 7 ? 0xFF000000L | rgb : rgb);
    }

    private static boolean hex(String text) {
        return text.startsWith("#") && text.substring(1).chars().allMatch(c -> Character.digit(c, 16) >= 0);
    }

    private static Map<String, Integer> roleIndex() {
        Map<String, Integer> index = new LinkedHashMap<>();
        for (int i = 0; i < ROLES.length; i++) {
            index.put(ROLE_NAMES[i], i);
        }
        return index;
    }

    private static Palette build(int[] v) {
        return new Palette(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12], v[13],
                v[14], v[15], v[16], v[17], v[18], v[19], v[20], v[21], v[22], v[23], v[24], v[25], v[26], v[27], v[28],
                v[29], v[30], v[31], v[32], v[33], v[34], v[35]);
    }

    private record Found(String id, String nameKey, ChromaFile file, boolean official) {
    }

    /**
     * The families the entries make, ordered as the theme page lists them. A later entry at the
     * same path replaces an earlier one; a chroma file in a family folder joins that family from
     * any namespace. Every skipped file or family gets one line on {@code log}.
     */
    public static List<ThemeFamily> assemble(List<Entry> entries, Consumer<String> log) {
        Map<String, FamilyFile> families = new LinkedHashMap<>();
        Map<String, String> owners = new LinkedHashMap<>();
        Map<String, Found> shared = new LinkedHashMap<>();
        Map<String, Map<String, Found>> local = new LinkedHashMap<>();
        Map<String, int[]> palettes = new LinkedHashMap<>();
        Map<String, Accent> accents = new LinkedHashMap<>();
        Map<String, Integer> accentOrder = new LinkedHashMap<>();
        Map<String, ScreenBackground> backgrounds = new LinkedHashMap<>();
        for (Entry entry : entries) {
            String[] parts = entry.path().toLowerCase(Locale.ROOT).split("/");
            try {
                if (parts.length == 2 && parts[0].equals(CHROMAS) && parts[1].endsWith(".json")) {
                    String id = stem(parts[1]);
                    shared.put(id, new Found(id, "minuit.chroma." + id, chroma(entry.text()),
                            entry.namespace().equals("minuit")));
                } else if (parts.length == 2 && parts[0].equals(ACCENTS) && parts[1].endsWith(".json")) {
                    String id = stem(parts[1]);
                    Map<String, Object> root = object(entry.text());
                    accents.put(id, accent(id, root));
                    accentOrder.put(id, order(root));
                } else if (parts.length == 2 && parts[0].equals(BACKGROUNDS) && parts[1].endsWith(".json")) {
                    String id = stem(parts[1]);
                    backgrounds.put(id, background(id, object(entry.text())));
                } else if (parts.length == 2 && parts[0].equals(PALETTES) && parts[1].endsWith(".json")) {
                    palettes.put(entry.namespace() + ":" + stem(parts[1]), seriesPaletteFile(entry.text()));
                } else if (parts.length == 3 && parts[0].equals(THEMES) && parts[2].equals(FAMILY_FILE)) {
                    families.put(parts[1], family(entry.text()));
                    owners.put(parts[1], entry.namespace());
                } else if (parts.length == 3 && parts[0].equals(THEMES) && parts[2].endsWith(".json")) {
                    String id = stem(parts[2]);
                    local.computeIfAbsent(parts[1], k -> new LinkedHashMap<>())
                            .put(id, new Found(id, "minuit.chroma." + parts[1] + "." + id, chroma(entry.text()),
                                    entry.namespace().equals("minuit")));
                } else {
                    log.accept("minuit theme file " + entry.source()
                            + " skipped: not at chromas/<chroma>.json, accents/<id>.json, backgrounds/<id>.json, palettes/<id>.json or themes/<family>/<file>.json");
                }
            } catch (BadFile e) {
                log.accept("minuit theme file " + entry.source() + " skipped: " + e.getMessage());
            }
        }
        seriesPalettes = Map.copyOf(palettes);
        ScreenBackground.load(List.copyOf(backgrounds.values()));
        if (!accents.isEmpty()) {
            Accent.load(accents.values().stream()
                    .sorted(Comparator.comparingInt((Accent a) -> accentOrder.get(a.id())).thenComparing(Accent::id))
                    .toList());
        }
        Comparator<Found> byOrder = Comparator.<Found>comparingInt(f -> f.file().order()).thenComparing(Found::id);
        List<Found> sharedOrdered = shared.values().stream().sorted(byOrder).toList();
        record Ordered(int order, ThemeFamily family) {
        }
        List<Ordered> out = new ArrayList<>();
        families.forEach((id, file) -> {
            List<Found> recommended = new ArrayList<>();
            for (String chromaId : file.chromas()) {
                Found found = shared.get(chromaId);
                if (found == null) {
                    log.accept("minuit theme family " + id + ": recommended chroma " + chromaId + " not found");
                } else if (!recommended.contains(found)) {
                    recommended.add(found);
                }
            }
            local.getOrDefault(id, Map.of()).values().stream().sorted(byOrder).forEach(recommended::add);
            List<Found> others = sharedOrdered.stream()
                    .filter(f -> recommended.stream().noneMatch(r -> r.id().equals(f.id())))
                    .toList();
            if (recommended.isEmpty() && others.isEmpty()) {
                log.accept("minuit theme family " + id + " skipped: no chroma");
                return;
            }
            String owner = file.privateOnly() ? owners.get(id) : null;
            FrameStyle style = file.sprites() == null ? file.style() : new ImageFamily(file.style(), file.sprites(),
                    owners.get(id) + ":" + ROOT + "/" + THEMES + "/" + id + "/" + file.sprites().folder() + "/");
            if (file.titleFont() != null) {
                style = FrameStyles.titled(style, file.titleFont());
            }
            out.add(new Ordered(file.order(), new ThemeFamily(id, owner, style,
                    dress(recommended, file, "minuit".equals(owners.get(id))),
                    dress(others, file, "minuit".equals(owners.get(id))))));
        });
        local.keySet().stream().filter(id -> !families.containsKey(id)).forEach(id ->
                log.accept("minuit theme family " + id + " skipped: chroma files but no family.json"));
        return out.stream()
                .sorted(Comparator.comparingInt(Ordered::order).thenComparing(o -> o.family().id()))
                .map(Ordered::family)
                .toList();
    }

    private static List<ThemeFamily.Chroma> dress(List<Found> chromas, FamilyFile family, boolean minuitFamily) {
        List<Override> light = family.override().get(ThemeChoice.Variant.LIGHT);
        List<Override> dark = family.override().get(ThemeChoice.Variant.DARK);
        List<Override> glass = family.override().get(ThemeChoice.Variant.GLASS);
        return chromas.stream()
                .map(f -> {
                    Palette l = apply(f.file().light(), light);
                    Palette d = apply(f.file().dark(), dark);
                    Palette g = apply(GlassPalette.of(d != null ? d : l), glass);
                    DarkTwin.pair(l, d);
                    if (f.official() && minuitFamily) {
                        OfficialPalettes.mark(l);
                        OfficialPalettes.mark(d);
                        OfficialPalettes.mark(g);
                    }
                    return new ThemeFamily.Chroma(f.id(), f.nameKey(), l, d, g);
                })
                .toList();
    }

    private static String stem(String file) {
        return file.substring(0, file.length() - ".json".length());
    }

    /**
     * The theme files of a resource reload, in any order, to {@link Themes#load}: the {@code minuit}
     * namespace first, then by id, so another mod's or a pack's file at the same path wins. Returns
     * the count line for the log.
     */
    public static String reload(List<Entry> found, Consumer<String> warn) {
        List<Entry> entries = found.stream()
                .sorted(Comparator.comparing((Entry e) -> !e.namespace().equals("minuit"))
                        .thenComparing(e -> e.namespace() + ":" + ROOT + "/" + e.path()))
                .toList();
        Themes.load(assemble(entries, warn));
        TextMeasure.fontChanged();
        ImageFamily.reloaded();
        return "minuit: " + Themes.families(null).size() + " theme families from " + entries.size() + " files";
    }

    public static List<Entry> fromDirectory(Path root, String namespace) throws IOException {
        List<Entry> entries = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root, 3)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                String rel = root.relativize(file).toString().replace('\\', '/');
                entries.add(new Entry(namespace + ":" + ROOT + "/" + rel, namespace, rel,
                        Files.readString(file, StandardCharsets.UTF_8)));
            }
        }
        return entries;
    }

    public static Palette builtIn(String chroma, ThemeChoice.Variant variant) {
        return builtInAt("/assets/minuit/" + ROOT + "/" + CHROMAS + "/" + chroma + ".json", variant);
    }

    public static Palette builtIn(String family, String chroma, ThemeChoice.Variant variant) {
        return builtInAt("/assets/minuit/" + ROOT + "/" + THEMES + "/" + family + "/" + chroma + ".json", variant);
    }

    private static Palette builtInAt(String path, ThemeChoice.Variant variant) {
        try (InputStream in = ThemeFiles.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("minuit built-in theme file missing: " + path);
            }
            ChromaFile file = chroma(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            Palette half = variant == ThemeChoice.Variant.DARK
                    || (variant == ThemeChoice.Variant.AUTO && file.dark() != null) ? file.dark() : file.light();
            if (variant == ThemeChoice.Variant.GLASS) {
                return OfficialPalettes.mark(GlassPalette.of(file.dark() != null ? file.dark() : file.light()));
            }
            if (half == null) {
                throw new IllegalStateException("minuit built-in theme file " + path + " has no " + variant.id());
            }
            return OfficialPalettes.mark(half);
        } catch (IOException | BadFile e) {
            throw new IllegalStateException("minuit built-in theme file " + path + ": " + e.getMessage(), e);
        }
    }

    private static ScreenBackground background(String id, Map<String, Object> root) throws BadFile {
        if (root.containsKey("image")) {
            for (String key : root.keySet()) {
                if (!Set.of("image", "width", "height", "order").contains(key)) {
                    throw new BadFile(key, "unknown field, an image takes image, width, height and order");
                }
            }
            int width = number(root, "width", 0);
            int height = number(root, "height", 0);
            if (width < 1 || width > 8192 || height < 1 || height > 8192) {
                throw new BadFile("width", "width and height 1 to 8192, the picture's size in pixels");
            }
            return new ScreenBackground(id, "minuit.background." + id, order(root),
                    ScreenBackground.image(string(root, "image"), width, height));
        }
        for (String key : root.keySet()) {
            if (!Set.of("texture", "size", "scale", "tint", "order").contains(key)) {
                throw new BadFile(key, "unknown field, use texture, size, scale, tint and order, or image, width, height and order");
            }
        }
        String texture = string(root, "texture");
        int size = number(root, "size", 16);
        int scale = number(root, "scale", 2);
        if (size < 1 || size > 512 || scale < 1 || scale > 8) {
            throw new BadFile("size", "size 1 to 512 and scale 1 to 8");
        }
        Object tint = root.get("tint");
        float strength = 0.6F;
        if (tint != null) {
            if (!(tint instanceof Double d)) {
                throw new BadFile("tint", "not a number");
            }
            strength = Math.max(0F, Math.min(1F, d.floatValue()));
        }
        return new ScreenBackground(id, "minuit.background." + id, order(root),
                ScreenBackground.tile(texture, size, scale, strength));
    }

    private static int number(Map<String, Object> o, String key, int fallback) throws BadFile {
        Object value = o.get(key);
        if (value == null) {
            return fallback;
        }
        if (!(value instanceof Double d)) {
            throw new BadFile(key, "not a number");
        }
        return d.intValue();
    }

    private static Map<String, Object> object(String text) throws BadFile {
        Object root;
        try {
            root = Json.parse(text);
        } catch (IllegalArgumentException e) {
            throw new BadFile("", "not valid JSON (" + e.getMessage() + ")");
        }
        Map<String, Object> o = asObject(root);
        if (o == null) {
            throw new BadFile("", "not a JSON object");
        }
        return o;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> asObject(Object value) {
        return value instanceof Map<?, ?> m ? (Map<String, Object>) m : null;
    }

    private static String string(Map<String, Object> o, String key) throws BadFile {
        if (!(o.get(key) instanceof String value)) {
            throw new BadFile(key, "missing, or not a string");
        }
        return value;
    }

    private static int order(Map<String, Object> o) throws BadFile {
        Object value = o.get("order");
        if (value == null) {
            return DEFAULT_ORDER;
        }
        if (!(value instanceof Double d)) {
            throw new BadFile("order", "not a number");
        }
        return d.intValue();
    }
}
