package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.GlassFrame;
import dev.dryaides.minuit.internal.RasterCache;
import dev.dryaides.minuit.internal.ThemeChoices;
import dev.dryaides.minuit.widget.HudLayer;
import dev.dryaides.minuit.internal.ThemeGeneration;
import dev.dryaides.minuit.internal.TipPalettes;
import dev.dryaides.minuit.internal.Accent;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ThemeFiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The presets, the families a player picks from, and the registry a screen is opened through.
 * Every colour comes from the theme files (THEMES.md); the presets read the kit's own.
 *
 * <p>The presets are named after their material, not after a mod: the kit never names a consumer.
 * A mod registers the preset it wears under its own id at client init,
 * {@code Themes.register(Themes.SLATE.as("mymod"))}. That id is the mod's: every screen opened
 * with it wears the player's choice for that mod ({@link ThemeChoices}), and the mod's registered
 * theme until the player picks one. {@link #byId} gives the picked family's colours and shapes,
 * with the mod's own icons kept.
 */
public final class Themes {

    /** Dark slate and a teal signal line, slate's dark half. */
    public static final Theme SLATE = preset("slate", "teal", ThemeChoice.Variant.DARK, FrameStyles.SLATE);

    /** Soft minimalist, its dark half when the chroma ships one (auto). */
    public static final Theme MINIMALIST = preset("soft", "minimalist", ThemeChoice.Variant.AUTO, FrameStyles.SOFT);

    /** The game's own grey panel and bevel, its light half. */
    public static final Theme VANILLA = preset("vanilla", "vanilla", ThemeChoice.Variant.LIGHT, FrameStyles.VANILLA);

    /**
     * The Bedrock family in its Bedrock chroma, its light half: flat grey panels with a green primary. The kit's
     * own, used when nothing else is asked for ({@link #defaultTheme()}).
     */
    public static final Theme BEDROCK = preset("bedrock", "bedrock", ThemeChoice.Variant.LIGHT, FrameStyles.BEDROCK);

    public static final ThemeChoice DEFAULT_CHOICE = new ThemeChoice("bedrock", "bedrock", ThemeChoice.Variant.LIGHT);

    /**
     * A spacecraft display for screens and HUDs over the sky: the Orbit family in its Sunside chroma. Incubating
     * in 2.2, as {@link OrbitFrame} is: its colours and shapes may still change in a minor release.
     */
    public static final Theme ORBIT = new Theme("orbit",
            ThemeFiles.builtIn("orbit", "sunside", ThemeChoice.Variant.DARK), FrameStyles.ORBIT);

    private static final Map<String, Theme> BY_ID = new ConcurrentHashMap<>();
    private static final Set<String> BY_MOD = java.util.Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Map<String, String> NAMES = new ConcurrentHashMap<>();
    private static final Map<String, ThemeFamily.Chroma> OWN = new ConcurrentHashMap<>();

    static {
        TipPalettes.install(Themes::tipPalette);
        TipPalettes.installGameKeysBase(() -> SLATE.palette());
    }
    private static final Map<FrameStyle, GlassFrame> GLASS = new ConcurrentHashMap<>();
    private static final List<ThemeFamily> FAMILIES = new ArrayList<>();
    private static volatile ThemeChoices choices = ThemeChoices.NONE;

    static {
        for (Theme preset : List.of(preset("leather", "cream", ThemeChoice.Variant.LIGHT, FrameStyles.BUBBLY), SLATE,
                MINIMALIST, VANILLA, BEDROCK, ORBIT)) {
            BY_ID.put(preset.id(), preset);
        }
    }

    private Themes() {
    }

    private static Theme preset(String id, String chroma, ThemeChoice.Variant variant, FrameStyle frame) {
        return new Theme(id, ThemeFiles.builtIn(chroma, variant), frame);
    }

    /**
     * The kit's default look, {@link #BEDROCK} since 3.0 ({@link #VANILLA} before). A mod that wants to follow the
     * kit's default as it changes registers {@code Themes.defaultTheme().as("mymod")} instead of naming a preset;
     * one that wants the game's grey look registers {@code Themes.VANILLA.as("mymod")}.
     */
    public static Theme defaultTheme() {
        return BEDROCK;
    }

    /** Client init. A second registration under the same id replaces the first. */
    public static void register(Theme theme) {
        BY_ID.put(theme.id(), theme);
        BY_MOD.add(theme.id());
        OWN.remove(theme.id());
        ThemeGeneration.bump();
    }

    /**
     * {@link #register(Theme)}, with the name the theme page gives the mod's palette in its colours, e.g. the mod's
     * display name. Without one the page shows the id, capitalised.
     */
    public static void register(Theme theme, String name) {
        if (name != null && !name.isBlank()) {
            NAMES.put(theme.id(), name.trim());
        }
        register(theme);
    }

    /** The name of {@code modId}'s own palette on the theme page. */
    public static String ownName(String modId) {
        String name = NAMES.get(modId);
        if (name != null) {
            return name;
        }
        return modId.isEmpty() ? modId : Character.toUpperCase(modId.charAt(0)) + modId.substring(1);
    }

    /**
     * The family whose shapes {@code modId}'s registered theme wears, among those its page offers, or null when it
     * registered none or draws with a frame no family has. The theme page's "Default" card stands for it.
     */
    public static ThemeFamily ownFamily(String modId) {
        if (!isRegistered(modId)) {
            return null;
        }
        FrameStyle frame = registered(modId).frame();
        for (ThemeFamily family : families(modId)) {
            if (FrameStyles.untitled(family.frame()) == FrameStyles.untitled(frame)) {
                return family;
            }
        }
        return null;
    }

    /**
     * The palette {@code own} registered as a chroma ({@link ThemeChoice#OWN_CHROMA}): its one half, light or dark
     * by its surface, and the glass mode derived from it.
     */
    public static ThemeFamily.Chroma ownChroma(Theme own) {
        ThemeFamily.Chroma cached = OWN.get(own.id());
        if (cached != null && cached.palette(ThemeChoice.Variant.AUTO) == own.palette()) {
            return cached;
        }
        Palette p = own.palette();
        boolean dark = Shapes.luminance(p.surface()) < 0.18;
        ThemeFamily.Chroma chroma = new ThemeFamily.Chroma(ThemeChoice.OWN_CHROMA, "", dark ? null : p, dark ? p : null);
        OWN.put(own.id(), chroma);
        return chroma;
    }

    /**
     * The families read from the theme files; they replace the ones before.
     * {@code client.ThemeReload} calls it on every resource reload, a bench may too.
     */
    public static void load(List<ThemeFamily> families) {
        synchronized (FAMILIES) {
            FAMILIES.clear();
            FAMILIES.addAll(families);
        }
        GLASS.clear();
        ThemeGeneration.bump();
    }

    /**
     * The one switch that lists the smooth families ({@link FrameStyle#smooth()}) on theme pages: on in 3.0, open to all.
     */
    static final boolean SMOOTH_LISTED = true;

    private static boolean listed(ThemeFamily f) {
        return SMOOTH_LISTED || !f.frame().smooth() || Boolean.getBoolean("minuit.smoothFamilies");
    }

    /** The families {@code modId}'s theme page offers, in its order: the shared ones and its own. */
    public static List<ThemeFamily> families(String modId) {
        synchronized (FAMILIES) {
            return FAMILIES.stream().filter(f -> (f.shared() || f.owner().equals(modId)) && listed(f)).toList();
        }
    }

    private static volatile ThemeFamily preview;

    /**
     * Not API: the studio's family creator wears the family being made through the player's choices with it, until
     * it calls this with null. A resource reload in between keeps it.
     */
    public static void preview(ThemeFamily family) {
        preview = family;
        ThemeGeneration.bump();
    }

    /** The family {@code modId} may wear under {@code id}, its own first, or null; an unlisted smooth family too. */
    public static ThemeFamily family(String modId, String id) {
        ThemeFamily shown = preview;
        if (shown != null && shown.id().equals(id)) {
            return shown;
        }
        ThemeFamily shared = null;
        List<ThemeFamily> reachable;
        synchronized (FAMILIES) {
            reachable = FAMILIES.stream().filter(f -> f.shared() || f.owner().equals(modId)).toList();
        }
        for (ThemeFamily family : reachable) {
            if (family.id().equals(id)) {
                if (!family.shared()) {
                    return family;
                }
                shared = family;
            }
        }
        return shared;
    }

    /** Sets the player's choices; {@code client.MinuitClient} calls it, a bench may too. */
    public static void choose(ThemeChoices picked) {
        choices = picked == null ? ThemeChoices.NONE : picked;
        ThemeGeneration.bump();
    }

    /**
     * A number that moves whenever {@link #byId} may answer differently: a registration, a reload of the
     * families, a new player choice. A caller that keeps a resolved theme across frames, such as
     * {@link HudLayer}, resolves it again when this changes.
     */
    public static int generation() {
        return ThemeGeneration.get();
    }

    public static ThemeChoices choices() {
        return choices;
    }

    /** True when a mod called {@link #register} under {@code id}, whatever palette it gave. */
    public static boolean isRegistered(String id) {
        return id != null && BY_MOD.contains(id);
    }

    /** The ids every mod registered a theme under, sorted. */
    public static java.util.SortedSet<String> registeredIds() {
        return java.util.Collections.unmodifiableSortedSet(new java.util.TreeSet<>(BY_MOD));
    }

    /**
     * The look the player picked for {@code modId}'s screens (its own choice, else the global one), or empty
     * when {@link #byId} answers the mod's {@link #registered} theme: no choice, own look kept, or a family
     * that mod is not offered.
     */
    public static java.util.Optional<ThemeChoice> picked(String modId) {
        String id = registered(modId).id();
        ThemeChoice choice = choices.forMod(id);
        return choice != null && family(id, choice.family()) != null
                ? java.util.Optional.of(choice) : java.util.Optional.empty();
    }

    /** The theme a mod registered under {@code id}, the player's choice left out, or the default look under {@code id}. */
    public static Theme registered(String id) {
        Theme theme = id == null ? null : BY_ID.get(id);
        return theme != null ? theme : defaultTheme().as(id == null ? defaultTheme().id() : id);
    }

    /** The theme a screen opened with {@code id} wears: {@link #registered} under the player's choice for that mod. */
    public static Theme byId(String id) {
        Theme own = registered(id);
        return colored(resolve(own, choices.forMod(own.id())));
    }

    private record KindKey(String id, String kind) { }

    private record KindHit(Object profiles, int themes, int colors, Theme theme) { }

    private static final Map<KindKey, KindHit> BY_KIND = new ConcurrentHashMap<>();

    /**
     * {@link #byId} under the player's colour layer for the component kind {@code kind} in that mod (keyed like
     * {@code BaseComponent#colorKind()}: {@code button}, {@code slider}...), so a mod drawing through
     * {@link FrameStyle} or {@code GuiDraw} outside a minuit screen wears the same global, mod and kind layers as
     * a widget. Cached until {@link #generation()} or the colour profiles change.
     */
    public static Theme byId(String id, String kind) {
        if (kind == null) {
            return byId(id);
        }
        dev.dryaides.minuit.internal.ColorProfiles colors = HostState.colors();
        int themes = generation();
        int gen = colors.generation();
        KindKey key = new KindKey(id, kind);
        KindHit hit = BY_KIND.get(key);
        if (hit != null && hit.profiles() == colors && hit.themes() == themes && hit.colors() == gen) {
            return hit.theme();
        }
        Theme theme = byId(id);
        Palette p = colors.kind(theme.palette(), theme.id(), kind);
        Theme out = p == null ? theme : new Theme(theme.id(), p, theme.frame(), theme.icons());
        BY_KIND.put(key, new KindHit(colors, themes, gen, out));
        return out;
    }

    static Theme colored(Theme theme) {
        Palette p = theme.palette();
        Palette out = colored(p, theme.id());
        return out == p ? theme : new Theme(theme.id(), out, theme.frame(), theme.icons());
    }

    private static Palette colored(Palette p, String id) {
        dev.dryaides.minuit.internal.ColorProfiles colors = HostState.colors();
        Palette out = colors.over(p, id, id != null && choices.ownLook().contains(id.toLowerCase(java.util.Locale.ROOT)));
        if (out != p) {
            Palette twin = dev.dryaides.minuit.internal.DarkTwin.of(p);
            if (twin != p) {
                dev.dryaides.minuit.internal.DarkTwin.pair(out, colors.over(twin, id,
                        choices.ownLook().contains(id.toLowerCase(java.util.Locale.ROOT))));
            }
        }
        return out;
    }

    /**
     * The palette {@code theme}'s tooltips draw in: the dark half of its chroma in every mode, light and glass
     * included, so the game's text colours keep their values as on its own dark box. A theme
     * from no known chroma keeps a dark palette as it is and gives a light one's glass smoke.
     */
    public static Palette tipPalette(Theme theme) {
        Palette p = theme.palette();
        ThemeChoice picked = choices.forMod(theme.id());
        ThemeFamily family = picked == null ? null : family(theme.id(), picked.family());
        if (family != null) {
            ThemeFamily.Chroma chroma = picked.ownChroma() && isRegistered(theme.id())
                    ? ownChroma(registered(theme.id())) : family.chroma(picked.chroma());
            if (chroma == null) {
                chroma = family.first();
            }
            if (chroma.has(ThemeChoice.Variant.DARK)) {
                return colored(Accent.apply(chroma.palette(ThemeChoice.Variant.DARK), picked.accent()), theme.id());
            }
        } else {
            synchronized (FAMILIES) {
                for (ThemeFamily f : FAMILIES) {
                    for (ThemeFamily.Chroma c : f.chromas()) {
                        if (c.dark() != null && (p.equals(c.light()) || p.equals(c.glass()))) {
                            return colored(c.dark(), theme.id());
                        }
                    }
                }
            }
        }
        return TipPalettes.fallback(theme);
    }

    /**
     * {@code own} under {@code picked}: the picked family's shapes and chroma's palette (the family's
     * first chroma for an unknown one; {@code own}'s palette for {@link ThemeChoice#OWN_CHROMA} when its mod
     * registered one) under the picked accent, {@code own}'s id and icons. {@code own} unchanged for no
     * choice or a family {@code own}'s mod is not offered.
     */
    public static Theme resolve(Theme own, ThemeChoice picked) {
        ThemeFamily family = picked == null ? null : family(own.id(), picked.family());
        if (family == null) {
            return own;
        }
        ThemeFamily.Chroma chroma = picked.ownChroma() && isRegistered(own.id())
                ? ownChroma(own) : family.chroma(picked.chroma());
        if (chroma == null) {
            chroma = family.first();
        }
        // A smooth family blends its own translucent layers in screen pixels; flattening would redraw it in GUI pixels.
        FrameStyle frame = !family.frame().smooth() && (picked.variant() == ThemeChoice.Variant.GLASS
                || RasterCache.ENABLED && !(family.frame() instanceof ImageFamily))
                ? GLASS.computeIfAbsent(family.frame(), GlassFrame::new) : family.frame();
        return new Theme(own.id(), Accent.apply(chroma.palette(picked.variant()), picked.accent()), frame, own.icons());
    }
}
