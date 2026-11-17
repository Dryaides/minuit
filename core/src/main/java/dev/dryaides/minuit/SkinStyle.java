package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.DelegatingFrameStyle;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * A frame whose parts wear a {@link Skin}'s pictures where it has one and the wrapped family's look elsewhere.
 * Not API; reach it through {@link Theme#withSkin} and {@link BaseComponent#skin(Skin)}.
 */
final class SkinStyle extends DelegatingFrameStyle {
    private static final String[] ROLE_PARTS = rolePartNames();
    /** Per texture picture: average rgb of its region weighted by alpha, and its mean alpha in the top byte. */
    private static final Map<Picture, Integer> AVERAGES = new IdentityHashMap<>();
    private static int averagesGeneration = ImageFamily.generation();

    final Skin skin;
    /** For one widget's skin: the theme it was given, which its children get back. Null for a theme's skin. */
    final Theme under;
    private FrameStyle iconStyle;

    SkinStyle(FrameStyle base, Skin skin, Theme under) {
        super(base);
        this.skin = skin;
        this.under = under;
    }

    /** {@code theme} without a widget's own skin, as the widget was given it. */
    static Theme unskinned(Theme theme) {
        return theme.frame() instanceof SkinStyle s && s.under != null ? s.under : theme;
    }

    private static String[] rolePartNames() {
        ButtonComponent.Role[] roles = ButtonComponent.Role.values();
        String[] names = new String[roles.length];
        for (int i = 0; i < roles.length; i++) {
            names[i] = "button." + roles[i].name().toLowerCase(Locale.ROOT);
        }
        return names;
    }

    /** {@code face} multiplies a {@link Picture#FACE} picture; any other keeps its own tint. */
    private static void put(Draw d, Picture pic, int x, int y, int w, int h, int face, float alpha) {
        int argb = pic.tint() == Picture.FACE ? face : 0xFFFFFFFF;
        int a = Math.round((argb >>> 24) * Math.max(0F, Math.min(1F, alpha)));
        if (a > 0) {
            pic.fill(d, x, y, w, h, (argb & 0xFFFFFF) | a << 24);
        }
    }

    private boolean plain(Draw d, String part, String fallback, int x, int y, int w, int h, int face) {
        Picture pic = this.skin.find(part, fallback);
        if (pic == null) {
            return false;
        }
        put(d, pic, x, y, w, h, face, 1F);
        return true;
    }

    private Picture buttonRest(ButtonComponent.Role role) {
        return this.skin.find(role == null ? "button" : ROLE_PARTS[role.ordinal()], "button");
    }

    private Picture buttonShown(Picture rest, boolean active, boolean pressed) {
        Picture state = !active ? this.skin.exact("button.disabled") : pressed ? this.skin.exact("button.pressed") : null;
        return state != null ? state : rest;
    }

    private boolean skinButton(Draw d, ButtonComponent.Role role, int x, int y, int w, int h, int color, boolean pressed) {
        Picture rest = buttonRest(role);
        if (rest == null) {
            return false;
        }
        put(d, buttonShown(rest, d.partActive, pressed), x, y, w, h, color, 1F);
        Picture hover = d.partActive && !pressed && d.partHover > 0F ? this.skin.exact("button.hover") : null;
        if (hover != null) {
            put(d, hover, x, y, w, h, color, d.partHover);
        }
        return true;
    }

    /**
     * The label ink for a button drawn by {@code frame}: {@code ink} moved to read on the average of the skin's
     * picture when the frame is skinned, else {@code ink} as is.
     */
    static int buttonInk(FrameStyle frame, Draw d, Palette p, ButtonComponent.Role role, boolean pressed, int face, int ink) {
        if (!(frame instanceof SkinStyle s)) {
            return ink;
        }
        Picture rest = s.buttonRest(role);
        if (rest == null) {
            return ink;
        }
        Picture shown = s.buttonShown(rest, d.partActive, pressed);
        Picture hover = d.partActive && !pressed && d.partHover >= 0.5F ? s.skin.exact("button.hover") : null;
        return inkOn(p, hover != null ? hover : shown, face, ink);
    }

    private static int inkOn(Palette p, Picture pic, int face, int ink) {
        int avg = average(pic);
        if (avg == 0) {
            return ink;
        }
        int tint = pic.tint() == Picture.FACE ? face : pic.tint();
        int r = ((avg >> 16) & 0xFF) * ((tint >> 16) & 0xFF) / 255;
        int g = ((avg >> 8) & 0xFF) * ((tint >> 8) & 0xFF) / 255;
        int b = (avg & 0xFF) * (tint & 0xFF) / 255;
        float shownAlpha = (avg >>> 24) / 255F * (tint >>> 24) / 255F;
        int under = Shapes.mix(p.surface() | 0xFF000000, 0xFF000000 | r << 16 | g << 8 | b, shownAlpha);
        return Shapes.textFor(p, ink, under);
    }

    /** 0 when the picture is not a readable texture. Render thread only, as the image source is. */
    private static int average(Picture pic) {
        int generation = ImageFamily.generation();
        if (generation != averagesGeneration) {
            averagesGeneration = generation;
            AVERAGES.clear();
        }
        Integer known = AVERAGES.get(pic);
        if (known != null) {
            return known;
        }
        String texture = pic.textureId();
        ImageSource src = ImageFamily.source();
        ImageSource.Pixels px = texture == null || src == null ? null : src.read(texture);
        if (px == null) {
            return 0;
        }
        float sx = px.w() / (float) Math.max(1, pic.fileW());
        float sy = px.h() / (float) Math.max(1, pic.fileH());
        int u0 = Math.round(pic.regionU() * sx);
        int v0 = Math.round(pic.regionV() * sy);
        int u1 = Math.min(px.w(), Math.round((pic.regionU() + pic.sourceWidth()) * sx));
        int v1 = Math.min(px.h(), Math.round((pic.regionV() + pic.sourceHeight()) * sy));
        long a = 0;
        long r = 0;
        long g = 0;
        long b = 0;
        long n = 0;
        for (int v = v0; v < v1; v++) {
            for (int u = u0; u < u1; u++) {
                int c = px.argb()[v * px.w() + u];
                int ca = c >>> 24;
                a += ca;
                r += (long) ((c >> 16) & 0xFF) * ca;
                g += (long) ((c >> 8) & 0xFF) * ca;
                b += (long) (c & 0xFF) * ca;
                n++;
            }
        }
        int avg = a == 0 ? 0 : (int) (a / Math.max(1, n)) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a);
        AVERAGES.put(pic, avg);
        return avg;
    }

    @Override
    public FrameStyle iconStyle() {
        FrameStyle inner = this.base.iconStyle();
        if (inner == this.base) {
            return this;
        }
        if (this.iconStyle == null) {
            this.iconStyle = new SkinStyle(inner, this.skin, this.under);
        }
        return this.iconStyle;
    }

    @Override
    public void panel(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, "panel", null, x, y, w, h, p.surface())) {
            this.base.panel(d, p, x, y, w, h);
        }
    }

    @Override
    public void header(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, "header", null, x, y, w, h, p.surface())) {
            this.base.header(d, p, x, y, w, h);
        }
    }

    @Override
    public void section(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, "section", null, x, y, w, h, p.section())) {
            this.base.section(d, p, x, y, w, h);
        }
    }

    @Override
    public void popup(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, "popup", null, x, y, w, h, p.surface())) {
            this.base.popup(d, p, x, y, w, h);
        }
    }

    @Override
    public void toast(Draw d, Palette p, int x, int y, int w, int h) {
        if (!plain(d, "toast", null, x, y, w, h, p.surface())) {
            this.base.toast(d, p, x, y, w, h);
        }
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        if (!plain(d, "well", null, x, y, w, h, p.well())) {
            this.base.well(d, p, x, y, w, h, focused);
        }
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused, boolean lit) {
        if (!plain(d, "well", null, x, y, w, h, p.well())) {
            this.base.well(d, p, x, y, w, h, focused, lit);
        }
    }

    @Override
    public void field(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        if (!plain(d, "field", "well", x, y, w, h, p.well())) {
            this.base.field(d, p, x, y, w, h, focused);
        }
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, boolean highlight) {
        if (!plain(d, "raised", null, x, y, w, h, color)) {
            this.base.raised(d, p, x, y, w, h, color, highlight);
        }
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, Shapes.Relief relief) {
        if (!plain(d, "raised", null, x, y, w, h, color)) {
            this.base.raised(d, p, x, y, w, h, color, relief);
        }
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color, Shapes.Relief relief) {
        if (!skinButton(d, role, x, y, w, h, color, relief == Shapes.Relief.PRESSED)) {
            this.base.button(d, p, x, y, w, h, role, color, relief);
        }
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color, Shapes.Relief relief, int sunk) {
        if (!skinButton(d, role, x, y, w, h, color, relief == Shapes.Relief.PRESSED || sunk > 0)) {
            this.base.button(d, p, x, y, w, h, role, color, relief, sunk);
        }
    }

    @Override
    public void track(Draw d, Palette p, int x, int y, int w, int h, int color) {
        if (!plain(d, "track", null, x, y, w, h, color)) {
            this.base.track(d, p, x, y, w, h, color);
        }
    }

    @Override
    public void slot(Draw d, Palette p, int x, int y, boolean hovered, boolean marked) {
        Picture rest = this.skin.find("slot", null);
        if (rest == null) {
            this.base.slot(d, p, x, y, hovered, marked);
            return;
        }
        Picture hover = hovered ? this.skin.exact("slot.hover") : null;
        put(d, hover != null ? hover : rest, x, y, 18, 18, p.well(), 1F);
        if (hovered && hover == null) {
            d.fill(x + 1, y + 1, x + 17, y + 17, Shapes.SLOT_HOVER_BACK);
        }
        if (marked) {
            Shapes.ring(d, x, y, 18, 18, 0, p.accent());
        }
    }

    /** True when {@code frame} wears a skin with a tab picture: tabs are then drawn by the tab part. */
    static boolean skinsTabs(FrameStyle frame) {
        return frame instanceof SkinStyle s && s.skin.find("tab", null) != null;
    }

    private Picture tabPicture(boolean selected) {
        Picture chosen = selected ? this.skin.exact("tab.selected") : null;
        return chosen != null ? chosen : this.skin.find("tab", null);
    }

    @Override
    public void tab(Draw d, Palette p, int x, int y, int w, int h, boolean selected, boolean lit) {
        Picture pic = tabPicture(selected);
        if (pic == null) {
            this.base.tab(d, p, x, y, w, h, selected, lit);
            return;
        }
        put(d, pic, x, y, w, h, selected ? p.surface() : p.raised(), 1F);
    }

    @Override
    public int tabText(Palette p, boolean selected, boolean active) {
        int ink = this.base.tabText(p, selected, active);
        Picture pic = tabPicture(selected);
        return pic == null ? ink : inkOn(p, pic, selected ? p.surface() : p.raised(), ink);
    }
}
