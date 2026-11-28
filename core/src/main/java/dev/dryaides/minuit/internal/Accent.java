package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.ThemeChoice;

import java.util.List;
import java.util.Locale;

public record Accent(String id, int light, int dark) {

    static final List<String> BUILT_IN = List.of("blue", "green", "orange", "rose", "violet", "midnight");

    private static volatile List<Accent> presets;

    public static List<Accent> presets() {
        List<Accent> list = presets;
        if (list == null) {
            list = ThemeFiles.builtInAccents();
            presets = list;
        }
        return list;
    }

    static void load(List<Accent> list) {
        presets = List.copyOf(list);
    }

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

    public static boolean isHex(String id) {
        return id != null && id.trim().matches("#[0-9a-fA-F]{6}");
    }

    public static Accent custom(String hex) {
        if (!isHex(hex)) {
            return null;
        }
        String id = hex.trim().toLowerCase(Locale.ROOT);
        int c = 0xFF000000 | Integer.parseInt(id.substring(1), 16);
        return new Accent(id, c, Shapes.mix(c, 0xFFFFFFFF, 0.15F));
    }

    public static boolean dark(Palette p) {
        return Shapes.luminance(p.surface()) < 0.18;
    }

    public int on(Palette p) {
        return dark(p) ? this.dark : this.light;
    }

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
        int deep = RoleSteps.deep(c);
        int onFill = RoleSteps.textOn(c);
        int hover = RoleSteps.hover(c);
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

    public static Palette apply(Palette p, String id) {
        Accent a = byId(id);
        return a == null ? p : a.over(p);
    }
}
