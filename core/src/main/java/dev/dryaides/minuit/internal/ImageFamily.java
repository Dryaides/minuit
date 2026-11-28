package dev.dryaides.minuit.internal;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.CheckboxComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.FootprintState;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

public final class ImageFamily extends DelegatingFrameStyle {

    private static volatile ImageSource source;

    public static void install(ImageSource imageSource) {
        source = imageSource;
    }

    private static volatile int generation;

    /**
     * The frame clock: about 67 ms a step. A dropped image is freed two steps later, so never while the frame that
     * last blitted it may still render it (26.x draws the GUI after extraction). Tests set it.
     */
    static LongSupplier clock = () -> System.nanoTime() >>> 26;

    public static ImageSource source() {
        return source;
    }

    public static int generation() {
        return generation;
    }

    public static long clockStep() {
        return clock.getAsLong();
    }

    private static final Map<String, ImageSource.Pixels> BAKED = new java.util.concurrent.ConcurrentHashMap<>();

    public static ImageSource.Pixels pixels(String texture) {
        ImageSource.Pixels got = BAKED.get(texture);
        if (got != null) {
            return got;
        }
        ImageSource s = source;
        return s != null && texture.contains("minuit/themes/") ? s.read(texture) : null;
    }

    static void reloaded() {
        BAKED.clear();
        synchronized (RELEASED) {
            RELEASED.clear();
        }
        ModIcons.reloaded();
        generation++;
        ImageSource s = source;
        if (s != null) {
            s.reload();
        }
    }

    public enum Fill { TILE, STRETCH }

    public record Tint(Kind kind, String[] roles) {
        public enum Kind { NONE, MULTIPLY, MAP }

        public static final Tint NONE = new Tint(Kind.NONE, new String[0]);
    }

    public record Sprite(Insets inset, Insets outset, Fill fill, Tint tint, int frames, int frametime) {
    }

    public record Sheet(String folder, int scale, Insets bleed, Map<String, Sprite> sprites, Metrics metrics) {
    }

    public record Metrics(Integer corner, Integer buttonCorner, Insets panelInsets, Integer panelShadow,
                          Integer buttonHeight, Integer tabHeight, Integer tabGap, Integer scrollerGap,
                          Integer pressTravel, Integer pressMs) {
        public static final Metrics NONE = new Metrics(null, null, null, null, null, null, null, null, null, null);
    }

    public static final int FORMAT = 2;

    public record PartInfo(String name, String group, int w, int h, boolean roles) {
    }

    public static final List<PartInfo> PARTS = List.of(
            new PartInfo("panel", "frames", 0, 0, false), new PartInfo("header", "frames", 0, 0, false),
            new PartInfo("section", "frames", 0, 0, false), new PartInfo("popup", "frames", 0, 0, false),
            new PartInfo("toast", "frames", 0, 0, false),
            new PartInfo("well", "fields", 0, 0, false), new PartInfo("well_focused", "fields", 0, 0, false),
            new PartInfo("field", "fields", 0, 0, false), new PartInfo("field_focused", "fields", 0, 0, false),
            new PartInfo("button", "buttons", 0, 0, true), new PartInfo("button_pressed", "buttons", 0, 0, true),
            new PartInfo("tab", "tabs", 0, 0, false), new PartInfo("tab_lit", "tabs", 0, 0, false),
            new PartInfo("tab_selected", "tabs", 0, 0, false), new PartInfo("tab_selected_lit", "tabs", 0, 0, false),
            new PartInfo("checkbox", "choices", 0, 0, false), new PartInfo("checkbox_lit", "choices", 0, 0, false),
            new PartInfo("checkbox_disabled", "choices", 0, 0, false), new PartInfo("checkbox_on", "choices", 0, 0, false),
            new PartInfo("checkbox_on_lit", "choices", 0, 0, false),
            new PartInfo("checkbox_on_disabled", "choices", 0, 0, false),
            new PartInfo("checkbox_mixed", "choices", 0, 0, false), new PartInfo("radio", "choices", 0, 0, false),
            new PartInfo("radio_lit", "choices", 0, 0, false), new PartInfo("radio_disabled", "choices", 0, 0, false),
            new PartInfo("radio_on", "choices", 0, 0, false), new PartInfo("radio_on_lit", "choices", 0, 0, false),
            new PartInfo("radio_on_disabled", "choices", 0, 0, false),
            new PartInfo("track", "sliders", 0, 0, true), new PartInfo("knob", "sliders", 7, 8, false),
            new PartInfo("knob_lit", "sliders", 7, 8, false), new PartInfo("toggle_knob", "sliders", 8, 8, false),
            new PartInfo("toggle_knob_lit", "sliders", 8, 8, false),
            new PartInfo("scroller_track", "sliders", 0, 0, false), new PartInfo("scroller_thumb", "sliders", 0, 0, false),
            new PartInfo("scroller_thumb_lit", "sliders", 0, 0, false),
            new PartInfo("bar", "bars", 0, 0, false), new PartInfo("bar_fill", "bars", 0, 0, false),
            new PartInfo("slot", "inventory", 18, 18, false), new PartInfo("slot_span", "inventory", 0, 0, false),
            new PartInfo("footprint_fits", "inventory", 0, 0, false),
            new PartInfo("footprint_blocked", "inventory", 0, 0, false),
            new PartInfo("hotbar", "hud", 182, 22, false), new PartInfo("hotbar_selection", "hud", 18, 18, false),
            new PartInfo("corner_tl", "decor", 0, 0, false), new PartInfo("corner_tr", "decor", 0, 0, false),
            new PartInfo("corner_bl", "decor", 0, 0, false), new PartInfo("corner_br", "decor", 0, 0, false),
            new PartInfo("banner", "decor", 0, 0, false));

    public static JsonObject write(Sheet sheet) {
        JsonObject o = new JsonObject();
        o.addProperty("format", FORMAT);
        o.addProperty("folder", sheet.folder());
        if (sheet.scale() != 1) {
            o.addProperty("scale", sheet.scale());
        }
        if (sheet.bleed() != null) {
            o.add("bleed", insetsJson(sheet.bleed()));
        }
        Metrics m = sheet.metrics();
        JsonObject mo = new JsonObject();
        putMetric(mo, "corner", m.corner());
        putMetric(mo, "buttonCorner", m.buttonCorner());
        if (m.panelInsets() != null) {
            mo.add("panelInsets", insetsJson(m.panelInsets()));
        }
        putMetric(mo, "panelShadow", m.panelShadow());
        putMetric(mo, "buttonHeight", m.buttonHeight());
        putMetric(mo, "tabHeight", m.tabHeight());
        putMetric(mo, "tabGap", m.tabGap());
        putMetric(mo, "scrollerGap", m.scrollerGap());
        putMetric(mo, "pressTravel", m.pressTravel());
        putMetric(mo, "pressMs", m.pressMs());
        if (mo.size() > 0) {
            o.add("metrics", mo);
        }
        JsonObject parts = new JsonObject();
        for (Map.Entry<String, Sprite> e : sheet.sprites().entrySet()) {
            Sprite sp = e.getValue();
            JsonObject so = new JsonObject();
            boolean all = e.getKey().indexOf('.') >= 0;
            if (all || !sp.inset().equals(Insets.NONE)) {
                so.add("inset", insetsJson(sp.inset()));
            }
            if (all || !sp.outset().equals(Insets.NONE)) {
                so.add("outset", insetsJson(sp.outset()));
            }
            if (all || sp.fill() == Fill.STRETCH) {
                so.addProperty("fill", sp.fill() == Fill.STRETCH ? "stretch" : "tile");
            }
            if (all && sp.tint().kind() == Tint.Kind.NONE) {
                so.addProperty("tint", "none");
            }
            if (sp.tint().kind() == Tint.Kind.MULTIPLY) {
                JsonObject t = new JsonObject();
                t.addProperty("multiply", sp.tint().roles()[0]);
                so.add("tint", t);
            } else if (sp.tint().kind() == Tint.Kind.MAP) {
                JsonObject t = new JsonObject();
                JsonArray stops = new JsonArray();
                for (String r : sp.tint().roles()) {
                    stops.add(r);
                }
                t.add("map", stops);
                so.add("tint", t);
            }
            if (all || sp.frames() > 1) {
                so.addProperty("frames", sp.frames());
                so.addProperty("frametime", sp.frametime());
            }
            parts.add(e.getKey(), so);
        }
        o.add("parts", parts);
        return o;
    }

    private static void putMetric(JsonObject o, String key, Integer value) {
        if (value != null) {
            o.addProperty(key, value);
        }
    }

    private static JsonObject insetsJson(Insets in) {
        JsonObject o = new JsonObject();
        o.addProperty("top", in.top());
        o.addProperty("left", in.left());
        o.addProperty("right", in.right());
        o.addProperty("bottom", in.bottom());
        return o;
    }

    private static final String[] ROLE_NAMES = {
            "frame", "frame_dark", "frame_light", "trim", "surface",
            "surface_edge", "section", "well", "well_edge", "text",
            "text_soft", "text_faint", "raised", "raised_hover", "raised_text",
            "primary", "primary_hover", "primary_text", "accent", "accent_deep",
            "good", "warn", "bad", "destructive", "destructive_hover",
            "destructive_text", "track", "disabled", "disabled_text", "shadow"};

    private static final int[] BUTTON_ROLES = roleIndices("raised", "raised_hover", "primary", "primary_hover",
            "destructive", "destructive_hover", "disabled");
    private static final int[] TRACK_ROLES = roleIndices("track", "accent", "accent_deep", "primary", "primary_hover", "disabled", "well_edge");

    static final int BAKED_MIN = 64;
    static final int BAKED_LIMIT = 256;

    private final Sheet sheet;
    private final String root;
    private final Map<String, Part> parts = new HashMap<>();
    private int seen = generation;
    private int bakedCount;
    private int cap = BAKED_MIN;
    /**
     * Shared by every instance: an icon twin and the screen-held family of a past reload share a root, and a game
     * source that bakes an id already in use closes the texture under it, maybe while a queued draw still holds it.
     */
    private static final AtomicLong SERIAL = new AtomicLong();
    private int[] stops = new int[4];
    private final List<String> dropping = new ArrayList<>();
    private long droppedAt;
    private static final List<Object[]> RELEASED = new ArrayList<>();
    private boolean overLimitLogged;
    private ImageFamily iconStyle;

    private static final class Part {
        final String name;
        final Sprite sprite;
        final ImageSource.Pixels img;
        final PartTable.Region[] plain;
        final int[] tintRoles;
        Bake[] bakes = new Bake[0];
        int bakeCount;
        String[] dotted;

        Part(String name, Sprite sprite, ImageSource.Pixels img, PartTable.Region[] plain) {
            this.name = name;
            this.sprite = sprite;
            this.img = img;
            this.plain = plain;
            String[] roles = sprite == null ? new String[0] : sprite.tint().roles();
            this.tintRoles = new int[roles.length];
            for (int i = 0; i < roles.length; i++) {
                this.tintRoles[i] = roles[i].equals("face") ? -1 : roleIndex(roles[i]);
            }
        }
    }

    private static final class Bake {
        final int[] stops;
        final PartTable.Region[] region;
        long used;

        Bake(int[] stops, PartTable.Region[] region, long used) {
            this.stops = stops;
            this.region = region;
            this.used = used;
        }
    }

    public ImageFamily(FrameStyle base, Sheet sheet, String root) {
        super(base);
        this.sheet = sheet;
        this.root = root;
    }

    public FrameStyle base() {
        return this.base;
    }

    public static Sheet parse(Object element) throws ThemeFiles.BadFile {
        Map<String, Object> o = ThemeFiles.asObject(element);
        if (o == null) {
            throw new ThemeFiles.BadFile("sprites", "not an object");
        }
        int format = o.containsKey("format") ? number(o.get("format"), "sprites.format") : 1;
        if (format < 1 || format > FORMAT) {
            throw new ThemeFiles.BadFile("sprites.format", "this minuit reads formats 1 to " + FORMAT);
        }
        String folder = "sprites";
        if (o.containsKey("folder")) {
            if (!(o.get("folder") instanceof String f) || !f.matches("[a-z0-9_./-]+")) {
                throw new ThemeFiles.BadFile("sprites.folder", "not a lowercase path");
            }
            folder = f;
        }
        int scale = o.containsKey("scale") ? number(o.get("scale"), "sprites.scale") : 1;
        if (scale < 1) {
            throw new ThemeFiles.BadFile("sprites.scale", "below 1");
        }
        Insets bleed = o.containsKey("bleed") ? insets(o.get("bleed"), "sprites.bleed") : null;
        Map<String, Object> list = ThemeFiles.asObject(o.get("parts"));
        if (list == null) {
            throw new ThemeFiles.BadFile("sprites.parts", "missing, or not an object");
        }
        Map<String, Map<String, Object>> raw = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : list.entrySet()) {
            String where = "sprites.parts." + e.getKey();
            if (!e.getKey().matches("[a-z0-9_]+(\\.[a-z0-9_]+)?")) {
                throw new ThemeFiles.BadFile(where, "not a sprite name, part or part.role");
            }
            Map<String, Object> part = ThemeFiles.asObject(e.getValue());
            if (part == null) {
                throw new ThemeFiles.BadFile(where, "not an object");
            }
            raw.put(e.getKey(), part);
        }
        Map<String, Sprite> sprites = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Object>> e : raw.entrySet()) {
            int dot = e.getKey().indexOf('.');
            Map<String, Object> parent = dot < 0 ? null : raw.get(e.getKey().substring(0, dot));
            sprites.put(e.getKey(), sprite(e.getValue(), parent, "sprites.parts." + e.getKey()));
        }
        Metrics metrics = Metrics.NONE;
        if (o.containsKey("metrics")) {
            if (format < 2) {
                throw new ThemeFiles.BadFile("sprites.metrics", "needs \"format\": 2");
            }
            metrics = metrics(o.get("metrics"));
        }
        return new Sheet(folder, scale, bleed, sprites, metrics);
    }

    private static final java.util.Set<String> METRIC_KEYS = java.util.Set.of("corner", "buttonCorner", "panelInsets",
            "panelShadow", "buttonHeight", "tabHeight", "tabGap", "scrollerGap", "pressTravel", "pressMs");

    private static Metrics metrics(Object e) throws ThemeFiles.BadFile {
        Map<String, Object> o = ThemeFiles.asObject(e);
        if (o == null) {
            throw new ThemeFiles.BadFile("sprites.metrics", "not an object");
        }
        for (String key : o.keySet()) {
            if (!METRIC_KEYS.contains(key)) {
                throw new ThemeFiles.BadFile("sprites.metrics." + key, "unknown metric");
            }
        }
        return new Metrics(metric(o, "corner"), metric(o, "buttonCorner"),
                o.containsKey("panelInsets") ? insets(o.get("panelInsets"), "sprites.metrics.panelInsets") : null,
                metric(o, "panelShadow"), metric(o, "buttonHeight"), metric(o, "tabHeight"), signed(o, "tabGap"),
                metric(o, "scrollerGap"), metric(o, "pressTravel"), metric(o, "pressMs"));
    }

    private static Integer metric(Map<String, Object> o, String key) throws ThemeFiles.BadFile {
        return o.containsKey(key) ? number(o.get(key), "sprites.metrics." + key) : null;
    }

    private static Integer signed(Map<String, Object> o, String key) throws ThemeFiles.BadFile {
        if (!o.containsKey(key)) {
            return null;
        }
        if (!(o.get(key) instanceof Double d) || d != Math.floor(d)) {
            throw new ThemeFiles.BadFile("sprites.metrics." + key, "not a whole number of pixels");
        }
        return d.intValue();
    }

    private static Sprite sprite(Map<String, Object> o, Map<String, Object> parent, String where) throws ThemeFiles.BadFile {
        Object inset = field(o, parent, "inset");
        Object outset = field(o, parent, "outset");
        Object fill = field(o, parent, "fill");
        Object tint = field(o, parent, "tint");
        Fill f = Fill.TILE;
        if (fill != null) {
            String text = fill instanceof String t ? t : "";
            f = switch (text) {
                case "tile" -> Fill.TILE;
                case "stretch" -> Fill.STRETCH;
                default -> throw new ThemeFiles.BadFile(where + ".fill", "use tile or stretch");
            };
        }
        Object frames = field(o, parent, "frames");
        Object frametime = field(o, parent, "frametime");
        int n = frames == null ? 1 : number(frames, where + ".frames");
        if (n < 1) {
            throw new ThemeFiles.BadFile(where + ".frames", "below 1");
        }
        int ms = frametime == null ? 100 : number(frametime, where + ".frametime");
        if (ms < 1) {
            throw new ThemeFiles.BadFile(where + ".frametime", "below 1 ms");
        }
        return new Sprite(inset == null ? Insets.NONE : insets(inset, where + ".inset"),
                outset == null ? Insets.NONE : insets(outset, where + ".outset"), f,
                tint == null ? Tint.NONE : tint(tint, where + ".tint"), n, ms);
    }

    private static Object field(Map<String, Object> o, Map<String, Object> parent, String key) {
        return o.containsKey(key) ? o.get(key) : parent != null ? parent.get(key) : null;
    }

    private static Tint tint(Object e, String where) throws ThemeFiles.BadFile {
        if ("none".equals(e)) {
            return Tint.NONE;
        }
        Map<String, Object> o = ThemeFiles.asObject(e);
        if (o != null && o.get("multiply") instanceof String role) {
            checkRole(role, where + ".multiply");
            return new Tint(Tint.Kind.MULTIPLY, new String[]{role});
        }
        if (o != null && o.get("map") instanceof List<?> stops && stops.size() >= 2) {
            String[] roles = new String[stops.size()];
            for (int i = 0; i < roles.length; i++) {
                roles[i] = String.valueOf(stops.get(i));
                checkRole(roles[i], where + ".map[" + i + "]");
            }
            return new Tint(Tint.Kind.MAP, roles);
        }
        throw new ThemeFiles.BadFile(where, "use \"none\", {\"multiply\": role} or {\"map\": [role, role, ...]}");
    }

    private static void checkRole(String role, String where) throws ThemeFiles.BadFile {
        if (!role.equals("face") && !isRole(role)) {
            throw new ThemeFiles.BadFile(where, "unknown role " + role);
        }
    }

    private static Insets insets(Object e, String where) throws ThemeFiles.BadFile {
        if (e instanceof Double) {
            int n = number(e, where);
            return new Insets(n, n, n, n);
        }
        Map<String, Object> o = ThemeFiles.asObject(e);
        if (o == null) {
            throw new ThemeFiles.BadFile(where, "a number or {top, left, right, bottom}");
        }
        for (String key : o.keySet()) {
            if (!key.equals("top") && !key.equals("left") && !key.equals("right") && !key.equals("bottom")) {
                throw new ThemeFiles.BadFile(where + "." + key, "use top, left, right or bottom");
            }
        }
        return new Insets(side(o, "top", where), side(o, "left", where), side(o, "right", where), side(o, "bottom", where));
    }

    private static int side(Map<String, Object> o, String key, String where) throws ThemeFiles.BadFile {
        return o.containsKey(key) ? number(o.get(key), where + "." + key) : 0;
    }

    private static int number(Object e, String where) throws ThemeFiles.BadFile {
        if (!(e instanceof Double d) || d != Math.floor(d) || d < 0) {
            throw new ThemeFiles.BadFile(where, "not a whole number of pixels");
        }
        return d.intValue();
    }

    // Roles by their snake-case names, without reflection: the site's TeaVM build has none for records.

    private static boolean isRole(String role) {
        return roleIndex(role) >= 0;
    }

    private static int roleIndex(String role) {
        for (int i = 0; i < ROLE_NAMES.length; i++) {
            if (ROLE_NAMES[i].equals(role)) {
                return i;
            }
        }
        return -1;
    }

    private static int[] roleIndices(String... roles) {
        int[] out = new int[roles.length];
        for (int i = 0; i < roles.length; i++) {
            out[i] = roleIndex(roles[i]);
        }
        return out;
    }

    static Integer role(Palette p, String role) {
        int i = roleIndex(role);
        return i < 0 ? null : color(p, i);
    }

    private static int color(Palette p, int index) {
        return switch (index) {
            case 0 -> p.frame();
            case 1 -> p.frameDark();
            case 2 -> p.frameLight();
            case 3 -> p.trim();
            case 4 -> p.surface();
            case 5 -> p.surfaceEdge();
            case 6 -> p.section();
            case 7 -> p.well();
            case 8 -> p.wellEdge();
            case 9 -> p.text();
            case 10 -> p.textSoft();
            case 11 -> p.textFaint();
            case 12 -> p.raised();
            case 13 -> p.raisedHover();
            case 14 -> p.raisedText();
            case 15 -> p.primary();
            case 16 -> p.primaryHover();
            case 17 -> p.primaryText();
            case 18 -> p.accent();
            case 19 -> p.accentDeep();
            case 20 -> p.good();
            case 21 -> p.warn();
            case 22 -> p.bad();
            case 23 -> p.destructive();
            case 24 -> p.destructiveHover();
            case 25 -> p.destructiveText();
            case 26 -> p.track();
            case 27 -> p.disabled();
            case 28 -> p.disabledText();
            case 29 -> p.shadow();
            default -> throw new IllegalArgumentException("role " + index);
        };
    }

    static String nearest(Palette p, int color, String[] roles) {
        return ROLE_NAMES[nearest(p, color, roleIndices(roles))];
    }

    private static int nearest(Palette p, int color, int[] roles) {
        int best = roles[0];
        int bestDist = Integer.MAX_VALUE;
        for (int r : roles) {
            int c = color(p, r);
            int dist = Math.abs((c >>> 24) - (color >>> 24));
            for (int sh = 0; sh <= 16; sh += 8) {
                dist += Math.abs((c >> sh & 0xFF) - (color >> sh & 0xFF));
            }
            if (dist < bestDist) {
                best = r;
                bestDist = dist;
            }
        }
        return best;
    }

    static int tint(int argb, Tint.Kind kind, int[] stops) {
        int a = argb >>> 24;
        if (kind == Tint.Kind.NONE || a == 0) {
            return argb;
        }
        int c;
        if (kind == Tint.Kind.MULTIPLY) {
            int t = stops[0];
            c = 0;
            for (int sh = 0; sh <= 16; sh += 8) {
                c |= mul(argb >> sh & 0xFF, t >> sh & 0xFF) << sh;
            }
            c |= (t >>> 24) << 24;
        } else {
            int grey = ((argb >> 16 & 0xFF) + (argb >> 8 & 0xFF) + (argb & 0xFF) + 1) / 3;
            int span = stops.length - 1;
            int at = grey * span;
            int i = Math.min(span - 1, at / 255);
            int frac = at - i * 255;
            int lo = stops[i];
            int hi = stops[i + 1];
            c = 0;
            for (int sh = 0; sh <= 24; sh += 8) {
                int l = lo >>> sh & 0xFF;
                int h = hi >>> sh & 0xFF;
                c |= (l + ((h - l) * frac + (h > l ? 127 : -127)) / 255) << sh;
            }
        }
        return (mul(a, c >>> 24) << 24) | (c & 0xFFFFFF);
    }

    private static int mul(int a, int b) {
        return (a * b + 127) / 255;
    }

    private long begin() {
        long now = clock.getAsLong();
        if (this.seen != generation) {
            this.seen = generation;
            this.parts.clear();
            this.bakedCount = 0;
            this.cap = BAKED_MIN;
            this.dropping.clear();
        }
        if (!this.dropping.isEmpty() && now >= this.droppedAt + 2) {
            ImageSource s = source;
            if (s != null) {
                for (int i = 0; i < this.dropping.size(); i++) {
                    s.drop(this.dropping.get(i));
                    BAKED.remove(this.dropping.get(i));
                }
            }
            this.dropping.clear();
        }
        synchronized (RELEASED) {
            if (!RELEASED.isEmpty()) {
                ImageSource s = source;
                RELEASED.removeIf(r -> {
                    if (now < (long) r[1] + 2) {
                        return false;
                    }
                    if (s != null) {
                        s.drop((String) r[0]);
                    }
                    BAKED.remove((String) r[0]);
                    return true;
                });
            }
        }
        return now;
    }

    public void release() {
        long now = clock.getAsLong();
        synchronized (RELEASED) {
            if (this.seen == generation) {
                for (String t : this.dropping) {
                    RELEASED.add(new Object[] {t, now});
                }
                for (Part pt : this.parts.values()) {
                    for (int b = 0; b < pt.bakeCount; b++) {
                        RELEASED.add(new Object[] {pt.bakes[b].region[0].texture(), now});
                    }
                }
            }
        }
        this.dropping.clear();
        this.parts.clear();
        this.bakedCount = 0;
        if (this.iconStyle != null) {
            this.iconStyle.release();
        }
    }

    private static final Part NO_SOURCE = new Part("", null, null, null);

    private Part part(String name) {
        Part got = this.parts.get(name);
        if (got == null) {
            if (source == null) {
                return NO_SOURCE;
            }
            got = load(name);
            this.parts.put(name, got);
        }
        return got;
    }

    private Part load(String name) {
        Sprite sprite = this.sheet.sprites().get(name);
        if (sprite == null) {
            return new Part(name, null, null, null);
        }
        String file = this.root + name + ".png";
        ImageSource.Pixels img = source.read(file);
        int n = this.sheet.scale();
        if (img == null) {
            warn(file + " is listed but missing: the part draws in the base style until the next reload");
            return new Part(name, sprite, null, null);
        }
        if (img.w() % n != 0 || img.h() % (n * sprite.frames()) != 0) {
            warn(file + " is " + img.w() + "x" + img.h() + ", not a multiple of the scale " + n + " (height: of scale x "
                    + sprite.frames() + " frames): the part draws in the base style until the next reload");
            return new Part(name, sprite, null, null);
        }
        return new Part(name, sprite, img, region(file, img, sprite));
    }

    private PartTable.Region[] region(String texture, ImageSource.Pixels img, Sprite sprite) {
        int n = this.sheet.scale();
        Insets in = sprite.inset();
        int frames = sprite.frames();
        int fh = img.h() / n / frames;
        PartTable.Region[] out = new PartTable.Region[frames];
        for (int i = 0; i < frames; i++) {
            out[i] = new PartTable.Region(texture, 0, i * fh, img.w() / n, fh, img.w() / n, img.h() / n,
                    in.left(), in.top(), in.right(), in.bottom());
        }
        return out;
    }

    static int frame(Sprite sprite, long now) {
        if (sprite.frames() <= 1) {
            return 0;
        }
        return (int) (now * 67L / sprite.frametime() % sprite.frames());
    }

    private static void warn(String line) {
        System.err.println("[minuit] " + line);
    }

    private boolean has(String name) {
        begin();
        return part(name).img != null;
    }

    private Part pick(String a, String b) {
        if (a != null) {
            Part pa = part(a);
            if (pa.img != null) {
                return pa;
            }
        }
        if (b != null) {
            Part pb = part(b);
            if (pb.img != null) {
                return pb;
            }
        }
        return null;
    }

    private String dotted(String base, int role) {
        Part bp = part(base);
        if (bp == NO_SOURCE) {
            return null;
        }
        if (bp.dotted == null) {
            bp.dotted = new String[ROLE_NAMES.length];
        }
        String got = bp.dotted[role];
        if (got == null) {
            got = base + "." + ROLE_NAMES[role];
            bp.dotted[role] = got;
        }
        return got;
    }

    private boolean draw(Draw d, Palette p, Part pt, int face, long now, int x, int y, int w, int h) {
        Sprite sprite = pt.sprite;
        PartTable.Region[] rs = sprite.tint().kind() == Tint.Kind.NONE ? pt.plain : baked(p, pt, face, now);
        if (rs == null) {
            return false;
        }
        PartTable.Region r = rs[frame(sprite, now)];
        Insets o = sprite.outset();
        x -= o.left();
        y -= o.top();
        w += o.left() + o.right();
        h += o.top() + o.bottom();
        if (sprite.fill() == Fill.TILE) {
            NineSlice.tile(d, r, x, y, w, h, 1F);
        } else {
            NineSlice.stretch(d, r, x, y, w, h, 1F);
        }
        return true;
    }

    private PartTable.Region[] baked(Palette p, Part pt, int face, long now) {
        int[] roles = pt.tintRoles;
        int n = roles.length;
        if (this.stops.length < n) {
            this.stops = new int[n];
        }
        int[] s = this.stops;
        for (int i = 0; i < n; i++) {
            s[i] = roles[i] < 0 ? face : color(p, roles[i]);
        }
        for (int b = 0; b < pt.bakeCount; b++) {
            Bake k = pt.bakes[b];
            if (same(k.stops, s, n)) {
                k.used = now;
                return k.region;
            }
        }
        ImageSource src = source;
        if (src == null) {
            return null;
        }
        if (this.bakedCount >= this.cap) {
            evict(now);
            if (this.bakedCount >= this.cap) {
                if (this.cap >= BAKED_LIMIT) {
                    if (!this.overLimitLogged) {
                        this.overLimitLogged = true;
                        warn(this.root + ": one frame needs more than " + BAKED_LIMIT
                                + " tinted images; the rest draw in the base style");
                    }
                    return null;
                }
                this.cap = Math.min(this.cap * 2, BAKED_LIMIT);
            }
        }
        int[] own = Arrays.copyOf(s, n);
        int[] in = pt.img.argb();
        int[] out = new int[in.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = tint(in[i], pt.sprite.tint().kind(), own);
        }
        StringBuilder key = new StringBuilder(this.root.replace(':', '/')).append(pt.name.toLowerCase(Locale.ROOT));
        for (int stop : own) {
            key.append('_').append(Integer.toHexString(stop));
        }
        // A fresh id per bake: an id dropped earlier may still be queued for this frame's render.
        key.append('_').append(SERIAL.getAndIncrement());
        ImageSource.Pixels pixels = new ImageSource.Pixels(pt.img.w(), pt.img.h(), out);
        String id = src.bake(key.toString(), pixels);
        BAKED.put(id, pixels);
        Bake made = new Bake(own, region(id, pt.img, pt.sprite), now);
        if (pt.bakeCount == pt.bakes.length) {
            pt.bakes = Arrays.copyOf(pt.bakes, Math.max(4, pt.bakeCount * 2));
        }
        pt.bakes[pt.bakeCount++] = made;
        this.bakedCount++;
        return made.region;
    }

    private static boolean same(int[] a, int[] b, int n) {
        for (int i = 0; i < n; i++) {
            if (a[i] != b[i]) {
                return false;
            }
        }
        return true;
    }

    private void evict(long now) {
        for (Part pt : this.parts.values()) {
            int kept = 0;
            for (int b = 0; b < pt.bakeCount; b++) {
                Bake k = pt.bakes[b];
                if (k.used == now) {
                    pt.bakes[kept++] = k;
                } else {
                    this.dropping.add(k.region[0].texture());
                    this.droppedAt = now;
                    this.bakedCount--;
                }
            }
            for (int b = kept; b < pt.bakeCount; b++) {
                pt.bakes[b] = null;
            }
            pt.bakeCount = kept;
        }
    }

    private boolean faced(Draw d, Palette p, int[] roles, int color, int x, int y, int w, int h, String a, String b) {
        long now = begin();
        int role = nearest(p, color, roles);
        Part pt = a == null ? null : pick(dotted(a, role), a);
        if (pt == null) {
            pt = pick(dotted(b, role), b);
        }
        return pt != null && draw(d, p, pt, color(p, role), now, x, y, w, h);
    }

    private boolean plain(Draw d, Palette p, int x, int y, int w, int h, String a, String b) {
        long now = begin();
        Part pt = pick(a, b);
        return pt != null && draw(d, p, pt, p.surface(), now, x, y, w, h);
    }

    @Override
    public void panel(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, p, x, y, w, h, null, "panel")) {
            this.base.panel(d, p, x, y, w, h);
        }
        ornament(d, p, "corner_tl", x, y, false, false);
        ornament(d, p, "corner_tr", x + w, y, true, false);
        ornament(d, p, "corner_bl", x, y + h, false, true);
        ornament(d, p, "corner_br", x + w, y + h, true, true);
    }

    @Override
    public void header(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, p, x, y, w, h, null, "header")) {
            this.base.header(d, p, x, y, w, h);
        }
        long now = begin();
        Part b = pick(null, "banner");
        if (b != null) {
            int n = this.sheet.scale();
            Insets o = b.sprite.outset();
            int bw = b.img.w() / n - o.left() - o.right();
            int bh = b.img.h() / n / b.sprite.frames() - o.top() - o.bottom();
            draw(d, p, b, p.surface(), now, x + (w - bw) / 2, y + (h - bh) / 2, bw, bh);
        }
    }

    private void ornament(Draw d, Palette p, String name, int cx, int cy, boolean right, boolean bottom) {
        long now = begin();
        Part c = pick(null, name);
        if (c == null) {
            return;
        }
        int n = this.sheet.scale();
        Insets o = c.sprite.outset();
        int cw = c.img.w() / n - o.left() - o.right();
        int ch = c.img.h() / n / c.sprite.frames() - o.top() - o.bottom();
        draw(d, p, c, p.surface(), now, right ? cx - cw : cx, bottom ? cy - ch : cy, cw, ch);
    }

    @Override
    public void section(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, p, x, y, w, h, null, "section")) {
            this.base.section(d, p, x, y, w, h);
        }
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        if (!plain(d, p, x, y, w, h, focused ? "well_focused" : null, "well")) {
            this.base.well(d, p, x, y, w, h, focused);
        }
    }

    @Override
    public void field(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        if (!plain(d, p, x, y, w, h, focused ? "field_focused" : null, "field")) {
            this.base.field(d, p, x, y, w, h, focused);
        }
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, Shapes.Relief relief) {
        if (!buttonSprite(d, p, x, y, w, h, color, relief)) {
            this.base.raised(d, p, x, y, w, h, color, relief);
        }
    }

    private boolean buttonSprite(Draw d, Palette p, int x, int y, int w, int h, int color, Shapes.Relief relief) {
        return relief == Shapes.Relief.PRESSED
                ? faced(d, p, BUTTON_ROLES, color, x, y, w, h, "button_pressed", "button")
                : faced(d, p, BUTTON_ROLES, color, x, y, w, h, null, "button");
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color,
                       Shapes.Relief relief) {
        Insets b = FrameStyle.bleedOf(this);
        if (!buttonSprite(d, p, x - b.left(), y - b.top(), w + b.left() + b.right(), h + b.top() + b.bottom(), color,
                relief)) {
            this.base.button(d, p, x, y, w, h, role, color, relief);
        }
    }

    @Override
    public void track(Draw d, Palette p, int x, int y, int w, int h, int color) {
        if (!faced(d, p, TRACK_ROLES, color, x, y, w, h, null, "track")) {
            this.base.track(d, p, x, y, w, h, color);
        }
    }

    @Override
    public void knob(Draw d, Palette p, int x, int y, boolean lit) {
        if (!plain(d, p, x, y, 7, 8, lit ? "knob_lit" : null, "knob")) {
            this.base.knob(d, p, x, y, lit);
        }
    }

    @Override
    public void slot(Draw d, Palette p, int x, int y, boolean hovered, boolean marked) {
        if (!plain(d, p, x, y, 18, 18, null, "slot")) {
            this.base.slot(d, p, x, y, hovered, marked);
            return;
        }
        if (hovered) {
            d.fill(x + 1, y + 1, x + 17, y + 17, Shapes.SLOT_HOVER_BACK);
        }
        if (marked) {
            Shapes.ring(d, x, y, 18, 18, 0, p.accent());
        }
    }

    @Override
    public void slotSpan(Draw d, Palette p, int x, int y, int w, int h, boolean lit, boolean marked) {
        if (!plain(d, p, x, y, w, h, "slot_span", "slot")) {
            this.base.slotSpan(d, p, x, y, w, h, lit, marked);
            return;
        }
        if (lit) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, Shapes.SLOT_HOVER_BACK);
        }
        if (marked) {
            Shapes.ring(d, x, y, w, h, 0, p.accent());
        }
    }

    @Override
    public void footprint(Draw d, Palette p, int x, int y, int w, int h, int pitch, FootprintState state,
                          java.util.BitSet bad) {
        boolean blocked = state == FootprintState.BLOCKED;
        if (!plain(d, p, x, y, w, h, blocked ? "footprint_blocked" : "footprint_fits", null)) {
            this.base.footprint(d, p, x, y, w, h, pitch, state, bad);
            return;
        }
        if (blocked && bad != null) {
            int cols = w / pitch;
            for (int i = bad.nextSetBit(0); i >= 0; i = bad.nextSetBit(i + 1)) {
                int cx = x + i % cols * pitch;
                int cy = y + i / cols * pitch;
                d.fill(cx, cy, cx + pitch, cy + pitch, Shapes.alpha(p.bad(), 0x90));
            }
        }
    }

    @Override
    public void footprintRing(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.footprintRing(d, p, x, y, w, h);
    }

    @Override
    public void popup(Draw d, Palette p, int x, int y, int w, int h) {
        if (plain(d, p, x, y, w, h, null, "popup")) {
            return;
        }
        if (has("panel")) {
            this.base.dropShadow(d, p, x, y, w, h, 2);
            panel(d, p, x, y, w, h);
        } else {
            this.base.popup(d, p, x, y, w, h);
        }
    }

    @Override
    public void toast(Draw d, Palette p, int x, int y, int w, int h) {
        if (plain(d, p, x, y, w, h, null, "toast")) {
            return;
        }
        if (has("panel")) {
            panel(d, p, x, y, w, h);
        } else {
            this.base.toast(d, p, x, y, w, h);
        }
    }

    @Override
    public Insets bleed() {
        return this.sheet.bleed() != null ? this.sheet.bleed() : this.base.bleed();
    }

    private static final String[] TAB = {"tab", "tab_lit", "tab_disabled"};
    private static final String[] TAB_SELECTED = {"tab_selected", "tab_selected_lit", "tab_selected_disabled"};
    private static final String[] CHECK_OFF = {"checkbox", "checkbox_lit", "checkbox_disabled"};
    private static final String[] CHECK_ON = {"checkbox_on", "checkbox_on_lit", "checkbox_on_disabled"};
    private static final String[] CHECK_MIXED = {"checkbox_mixed", "checkbox_mixed_lit", "checkbox_mixed_disabled"};
    private static final String[] RADIO_OFF = {"radio", "radio_lit", "radio_disabled"};
    private static final String[] RADIO_ON = {"radio_on", "radio_on_lit", "radio_on_disabled"};
    private static final String[] THUMB = {"scroller_thumb", "scroller_thumb_lit", "scroller_thumb"};
    private static final int[] KNOB_ROLES = roleIndices("raised", "raised_hover", "primary", "primary_hover", "accent",
            "disabled");
    private static final int[] BAR_ROLES = roleIndices("accent", "accent_deep", "primary", "good", "warn", "bad",
            "disabled", "track");

    private boolean stated(Draw d, Palette p, String[] names, boolean lit, boolean active, int x, int y, int w, int h) {
        return plain(d, p, x, y, w, h, !active ? names[2] : lit ? names[1] : null, names[0]);
    }

    @Override
    public void tab(Draw d, Palette p, int x, int y, int w, int h, boolean selected, boolean lit) {
        if (!stated(d, p, selected ? TAB_SELECTED : TAB, lit, true, x, y, w, h)) {
            this.base.tab(d, p, x, y, w, h, selected, lit);
        }
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        if (!stated(d, p, on ? CHECK_ON : CHECK_OFF, lit, active, x, y, side, side)) {
            this.base.checkbox(d, p, x, y, side, on, lit, active);
        }
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side, CheckboxComponent.State state, boolean lit,
                         boolean active) {
        String[] names = state == CheckboxComponent.State.ON ? CHECK_ON
                : state == CheckboxComponent.State.MIXED ? CHECK_MIXED : CHECK_OFF;
        if (!stated(d, p, names, lit, active, x, y, side, side)) {
            this.base.checkbox(d, p, x, y, side, state, lit, active);
        }
    }

    @Override
    public void radio(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        if (!stated(d, p, on ? RADIO_ON : RADIO_OFF, lit, active, x, y, side, side)) {
            this.base.radio(d, p, x, y, side, on, lit, active);
        }
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active, boolean lit) {
        if (!faced(d, p, KNOB_ROLES, face, x, y, 8, 8, lit ? "toggle_knob_lit" : null, "toggle_knob")) {
            this.base.toggleKnob(d, p, x, y, face, active, lit);
        }
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active) {
        toggleKnob(d, p, x, y, face, active, false);
    }

    @Override
    public void scroller(Draw d, Palette p, int x, int y, int h, int thumbY, int thumbH, boolean lit) {
        if (!has("scroller_thumb")) {
            this.base.scroller(d, p, x, y, h, thumbY, thumbH, lit);
            return;
        }
        int w = Math.max(1, dev.dryaides.minuit.widget.ScrollComponent.BAR - scrollerGap());
        plain(d, p, x, y, w, h, null, "scroller_track");
        if (thumbH > 0) {
            stated(d, p, THUMB, lit, true, x, thumbY, w, thumbH);
        }
    }

    @Override
    public void bar(Draw d, Palette p, int x, int y, int w, int h, float value, int color) {
        if (!has("bar") || !has("bar_fill")) {
            this.base.bar(d, p, x, y, w, h, value, color);
            return;
        }
        plain(d, p, x, y, w, h, null, "bar");
        barFill(d, p, x, y, w, h, value, color);
    }

    private void barFill(Draw d, Palette p, int x, int y, int w, int h, float value, int color) {
        int cut = Math.round(Math.max(0F, Math.min(1F, value)) * w);
        if (cut > 0) {
            d.scissor(x, y, x + cut, y + h);
            faced(d, p, BAR_ROLES, color, x, y, w, h, null, "bar_fill");
            d.endScissor();
        }
    }

    @Override
    public void bar(Draw d, Palette p, int x, int y, int w, int h, float value, int color, float trail,
                    int trailColor) {
        if (!has("bar") || !has("bar_fill")) {
            this.base.bar(d, p, x, y, w, h, value, color, trail, trailColor);
            return;
        }
        plain(d, p, x, y, w, h, null, "bar");
        if (trail > value) {
            barFill(d, p, x, y, w, h, trail, trailColor);
        }
        barFill(d, p, x, y, w, h, value, color);
    }

    @Override
    public void hotbar(Draw d, Palette p, int x, int y) {
        if (!plain(d, p, x, y, 182, 22, null, "hotbar")) {
            this.base.hotbar(d, p, x, y);
        }
    }

    @Override
    public void hotbarSelection(Draw d, Palette p, int x, int y) {
        if (!plain(d, p, x, y, 18, 18, null, "hotbar_selection")) {
            this.base.hotbarSelection(d, p, x, y);
        }
    }


    @Override
    public int corner() {
        Integer m = this.sheet.metrics().corner();
        return m != null ? m : this.base.corner();
    }

    @Override
    public int buttonCorner() {
        Integer m = this.sheet.metrics().buttonCorner();
        return m != null ? m : this.base.buttonCorner();
    }

    @Override
    public Insets panelInsets() {
        Insets m = this.sheet.metrics().panelInsets();
        return m != null ? m : this.base.panelInsets();
    }

    @Override
    public int panelShadow() {
        Integer m = this.sheet.metrics().panelShadow();
        return m != null ? m : this.base.panelShadow();
    }

    @Override
    public int buttonHeight() {
        Integer m = this.sheet.metrics().buttonHeight();
        return m != null ? m : this.base.buttonHeight();
    }

    @Override
    public int tabHeight(int base) {
        Integer m = this.sheet.metrics().tabHeight();
        return m != null ? m : this.base.tabHeight(base);
    }

    @Override
    public int tabGap() {
        Integer m = this.sheet.metrics().tabGap();
        return m != null ? m : this.base.tabGap();
    }

    @Override
    public int scrollerGap() {
        Integer m = this.sheet.metrics().scrollerGap();
        return m != null ? m : this.base.scrollerGap();
    }

    @Override
    public int pressTravel() {
        Integer m = this.sheet.metrics().pressTravel();
        return m != null ? m : this.base.pressTravel();
    }

    @Override
    public int pressMs() {
        Integer m = this.sheet.metrics().pressMs();
        return m != null ? m : this.base.pressMs();
    }


    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused, boolean lit) {
        if (!plain(d, p, x, y, w, h, focused ? "well_focused" : null, "well")) {
            this.base.well(d, p, x, y, w, h, focused, lit);
        }
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, boolean highlight) {
        if (!buttonSprite(d, p, x, y, w, h, color, highlight ? Shapes.Relief.RAISED : Shapes.Relief.FLAT)) {
            this.base.raised(d, p, x, y, w, h, color, highlight);
        }
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color,
                       Shapes.Relief relief, int sunk) {
        Insets b = FrameStyle.bleedOf(this);
        if (!buttonSprite(d, p, x - b.left(), y - b.top(), w + b.left() + b.right(), h + b.top() + b.bottom(), color,
                sunk > 0 ? Shapes.Relief.PRESSED : relief)) {
            this.base.button(d, p, x, y, w, h, role, color, relief, sunk);
        }
    }

    @Override
    public FrameStyle iconStyle() {
        FrameStyle inner = this.base.iconStyle();
        if (inner == this.base) {
            return this;
        }
        if (this.iconStyle == null || this.iconStyle.base != inner) {
            this.iconStyle = new ImageFamily(inner, this.sheet, this.root);
        }
        return this.iconStyle;
    }
}
