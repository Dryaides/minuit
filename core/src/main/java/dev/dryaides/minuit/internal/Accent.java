package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Shapes;
import dev.dryaides.minuit.ThemeChoice;

import java.util.List;
import java.util.Locale;

/**
 * An accent overlay: one colour laid over any chroma that replaces only its accent roles (accent,
 * accentDeep, primary and its hover and text), so toggles, sliders, the primary action and the
 * selection take that colour while the rest of the chroma stays. Picked apart from the chroma,
 * kept in {@link ThemeChoice#accent()}; the blank id is no overlay.
 *
 * @param id    the preset's id, as saved in the config
 * @param light the colour on a light variant
 * @param dark  the colour on a dark variant, one step lighter so it holds on a dark surface
 */
public record Accent(String id, int light, int dark) {

    /** Ids of the accents the kit ships, as {@code accents/<id>.json} in its jar, in the order the picker shows them. */
    static final List<String> BUILT_IN = List.of("blue", "green", "orange", "rose", "violet", "midnight");

    private static volatile List<Accent> presets;

    /**
     * The presets in the order a theme page shows them: those the last resource reload found, or
     * the kit's own before any reload.
     */
    public static List<Accent> presets() {
        List<Accent> list = presets;
        if (list == null) {
            list = ThemeFiles.builtInAccents();
            presets = list;
        }
        return list;
    }

    /** Replaces the presets with {@code list}; called by the theme file reload. */
    static void load(List<Accent> list) {
        presets = List.copyOf(list);
    }

    /** The preset saved under {@code id}, a custom {@code "#RRGGBB"}, or null for blank or unknown (no overlay). */
    public static Accent byId(String id) {
        if (id == null) {
            return null;
        }
        String key = id.trim().toLowerCase(Locale.ROOT);
        if (key.startsWith("#")) {
            return custom(key);
        }
        for (Accent a : presets()) {
            if (a.id.equals(key)) {
                return a;
            }
        }
        return null;
    }

    /** True when {@code id} is a well-formed custom accent, {@code "#RRGGBB"}. */
    public static boolean isHex(String id) {
        return id != null && id.trim().matches("#[0-9a-fA-F]{6}");
    }

    /** The accent of a hex code, one step lighter on a dark variant like the presets; null when malformed. */
    public static Accent custom(String hex) {
        if (!isHex(hex)) {
            return null;
        }
        String id = hex.trim().toLowerCase(Locale.ROOT);
        int c = 0xFF000000 | Integer.parseInt(id.substring(1), 16);
        return new Accent(id, c, Shapes.mix(c, 0xFFFFFFFF, 0.15F));
    }

    /** True when {@code p} is a dark variant: its surface is darker than mid grey. */
    public static boolean dark(Palette p) {
        return Shapes.luminance(p.surface()) < 0.18;
    }

    /** The colour this accent takes on {@code p}. */
    public int on(Palette p) {
        return dark(p) ? this.dark : this.light;
    }

    /**
     * {@code p} with its accent roles in this colour. The text on the primary fill is picked by
     * contrast, and the hover steps away from that text (darker under white, lighter under black), so
     * the label reads on the hover at least as well as on the rest face.
     */
    public Palette over(Palette p) {
        Palette twin = DarkTwin.of(p);
        Palette out = paint(p);
        if (twin != p) {
            DarkTwin.pair(out, paint(twin));
        }
        return out;
    }

    private Palette paint(Palette p) {
        boolean dark = dark(p);
        int c = dark ? this.dark : this.light;
        int deep = Shapes.mix(c, 0xFF000000, 0.25F);
        int onFill = whiteOn(c) ? 0xFFFFFFFF : 0xFF09090B;
        int hover = Shapes.mix(c, onFill == 0xFFFFFFFF ? 0xFF000000 : 0xFFFFFFFF, 0.15F);
        return OfficialPalettes.derive(p, new Palette(p.frame(), p.frameDark(), p.frameLight(), p.trim(),
                p.surface(), p.surfaceEdge(), p.section(), p.well(), p.wellEdge(),
                p.text(), p.textSoft(), p.textFaint(),
                p.raised(), p.raisedHover(), p.raisedText(),
                c, hover, onFill,
                c, deep,
                p.good(), p.warn(), p.bad(),
                p.destructive(), p.destructiveHover(), p.destructiveText(),
                p.track(), p.disabled(), p.disabledText(), p.shadow(), p.link(), p.backdrop(), p.line(), 0, p.slot()));
    }

    /**
     * Whether text on the accent {@code fill} is white rather than near-black. WCAG 2 ratios favour black on
     * mid greens and oranges (green-500 #22C55E gives white 2.28:1, black 9.2:1) where white reads better, as
     * shadcn and most kits put it there; so white wins from 2.2:1, and only pale fills (yellow, lime, 1.2 to
     * 2.1:1) keep dark text. The primary button and every face {@link Shapes#textOn} takes for an accent fill
     * share this test.
     */
    public static boolean whiteOn(int fill) {
        return Shapes.contrast(0xFFFFFFFF, fill | 0xFF000000) >= WHITE_FLOOR;
    }

    private static final double WHITE_FLOOR = 2.2;

    /** {@code p} under the accent saved as {@code id}; {@code p} itself for none. */
    public static Palette apply(Palette p, String id) {
        Accent a = byId(id);
        return a == null ? p : a.over(p);
    }
}
