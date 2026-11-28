package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.ScreenBackground;
import dev.dryaides.minuit.client.MinuitClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class MenuLook {

    public static final String TITLE = "title";
    public static final String PAUSE = "pause";
    public static final String MENUS = "menus";

    /** {@code menus}: {@code background}, then per kind {@code background}, {@code logo}, {@code splash}, {@code decor}. */
    public static final ClientKey<MenuLook> KEY = new ClientKey<>("menus", null, true, MenuLook::read, m -> m.plain);

    /**
     * {@code containers}: {@code decor} placed on the game's container screens (inventory, chests, furnaces...),
     * anchors {@code panel}, {@code panel.title} and {@code screen}, each with an optional point name.
     */
    public static final ClientKey<List<Piece>> CONTAINERS = new ClientKey<>("containers", List.of(), true,
            plain -> plain instanceof Map<?, ?> m ? pieces(m.get("decor")) : null, list -> null);

    /**
     * {@code cursor}: the pointer's arrow, {@code {image, width, height, hotspot: [x, y], scale}}; {@code scale}
     * screen pixels a texel, whole. The text and resize pointers stay the system's.
     */
    public static final ClientKey<Cursor> CURSOR = new ClientKey<>("cursor", null, true, Cursor::read, c -> null);

    /** The vanilla logo's box when the pack sets none: 256 by 44, centred, 30 from the top. */
    static final int GAME_LOGO_W = 256;
    static final int GAME_LOGO_H = 44;
    static final int GAME_LOGO_Y = 30;

    private static final String[] POINTS = {"top_left", "top", "top_right", "left", "center", "right",
            "bottom_left", "bottom", "bottom_right"};

    public record Art(String image, int width, int height) {
        static Art read(Map<?, ?> m) {
            if (!(m.get("image") instanceof String image) || image.isBlank()) {
                return null;
            }
            int w = whole(m.get("width"), 0);
            int h = whole(m.get("height"), 0);
            return w > 0 && h > 0 ? new Art(image, w, h) : null;
        }
    }

    public record Piece(Art art, int scale, String anchor, float ax, float ay, int dx, int dy, boolean under) {

        static Piece read(Object plain) {
            if (!(plain instanceof Map<?, ?> m)) {
                return null;
            }
            Art art = Art.read(m);
            if (art == null) {
                return null;
            }
            String anchor = m.get("anchor") instanceof String s ? s : "screen";
            float[] at = pointOf(anchor);
            if (at != null) {
                anchor = anchor.substring(0, anchor.lastIndexOf('.'));
            } else {
                at = new float[]{0F, 0F};
            }
            if (m.get("at") instanceof List<?> l && l.size() == 2 && l.get(0) instanceof Number x
                    && l.get(1) instanceof Number y) {
                at = new float[]{x.floatValue(), y.floatValue()};
            }
            int dx = 0;
            int dy = 0;
            if (m.get("offset") instanceof List<?> o && o.size() == 2) {
                dx = whole(o.get(0), 0);
                dy = whole(o.get(1), 0);
            }
            return new Piece(art, Math.max(1, whole(m.get("scale"), 1)), anchor, at[0], at[1], dx, dy,
                    "under".equals(m.get("layer")));
        }

        int[] place(Box box) {
            int pw = this.art.width * this.scale;
            int ph = this.art.height * this.scale;
            return new int[]{box.x() + Math.round(this.ax * (box.w() - pw)) + this.dx,
                    box.y() + Math.round(this.ay * (box.h() - ph)) + this.dy};
        }

        void draw(Draw d, Box box) {
            int[] at = place(box);
            d.push(at[0], at[1], this.scale);
            d.blit(this.art.image, 0, 0, 0, 0, this.art.width, this.art.height, this.art.width, this.art.height, 1F);
            d.pop();
        }
    }

    public record Cursor(Art art, int hotX, int hotY, int scale) {
        static Cursor read(Object plain) {
            if (!(plain instanceof Map<?, ?> m)) {
                return null;
            }
            Art art = Art.read(m);
            if (art == null) {
                return null;
            }
            int hx = 0;
            int hy = 0;
            if (m.get("hotspot") instanceof List<?> l && l.size() == 2) {
                hx = Math.max(0, Math.min(art.width - 1, whole(l.get(0), 0)));
                hy = Math.max(0, Math.min(art.height - 1, whole(l.get(1), 0)));
            }
            return new Cursor(art, hx, hy, Math.max(1, Math.min(8, whole(m.get("scale"), 1))));
        }
    }

    public static Cursor cursor() {
        return !on() || GameArea.MENUS.theme() == null ? null : MinuitClient.cursorLook();
    }

    public record Logo(Art art, boolean hide, int y, float maxWidth) {
        static Logo read(Object plain) {
            if ("hide".equals(plain)) {
                return new Logo(null, true, GAME_LOGO_Y, 0.8F);
            }
            if (!(plain instanceof Map<?, ?> m)) {
                return null;
            }
            Art art = Art.read(m);
            if (art == null) {
                return null;
            }
            float max = m.get("maxWidth") instanceof Number n ? Math.max(0.1F, Math.min(1F, n.floatValue())) : 0.8F;
            return new Logo(art, false, whole(m.get("y"), GAME_LOGO_Y), max);
        }
    }

    public record Page(Object background, boolean game, Logo logo, boolean hideSplash, List<Piece> decor, Art picture) {
        static final Page EMPTY = new Page(null, false, null, false, List.of(), null);
    }

    private final Object plain;
    private final Page base;
    private final Map<String, Page> pages;

    private MenuLook(Object plain, Page base, Map<String, Page> pages) {
        this.plain = plain;
        this.base = base;
        this.pages = pages;
    }

    static MenuLook read(Object plain) {
        if (!(plain instanceof Map<?, ?> m)) {
            return null;
        }
        Page base = page(m);
        Map<String, Page> pages = new HashMap<>();
        for (String kind : new String[]{TITLE, PAUSE, MENUS}) {
            if (m.get(kind) instanceof Map<?, ?> k) {
                pages.put(kind, merged(page(k), base));
            }
        }
        return new MenuLook(plain, base, pages);
    }

    private static Page page(Map<?, ?> m) {
        Object bg = m.get("background");
        boolean game = "game".equals(bg);
        Object background = game ? null : backgroundOf(bg);
        List<Piece> decor = pieces(m.get("decor"));
        Art picture = !game && bg instanceof Map<?, ?> bm ? Art.read(bm) : null;
        return new Page(background, game, Logo.read(m.get("logo")), "hide".equals(m.get("splash")), decor, picture);
    }

    static Object backgroundOf(Object plain) {
        if (plain instanceof String id && !id.isBlank()) {
            return id;
        }
        if (!(plain instanceof Map<?, ?> m)) {
            return null;
        }
        Art art = Art.read(m);
        if (art != null) {
            return ScreenBackground.image(art.image, art.width, art.height);
        }
        if (m.get("texture") instanceof String tex && !tex.isBlank()) {
            float tint = m.get("tint") instanceof Number n ? n.floatValue() : 0F;
            return ScreenBackground.tile(tex, Math.max(1, whole(m.get("size"), 16)), Math.max(1, whole(m.get("scale"), 1)), tint);
        }
        return null;
    }

    static List<Piece> pieces(Object plain) {
        if (!(plain instanceof List<?> list)) {
            return List.of();
        }
        List<Piece> out = new ArrayList<>();
        for (Object o : list) {
            Piece p = Piece.read(o);
            if (p != null) {
                out.add(p);
            }
        }
        return List.copyOf(out);
    }

    Page page(String kind) {
        return this.pages.getOrDefault(kind, this.base);
    }

    private static Page merged(Page own, Page base) {
        boolean ownBg = own.background != null || own.game;
        return new Page(ownBg ? own.background : base.background, ownBg ? own.game : base.game,
                own.logo != null ? own.logo : base.logo, own.hideSplash || base.hideSplash,
                own.decor.isEmpty() ? base.decor : own.decor, ownBg ? own.picture : base.picture);
    }


    public static boolean on() {
        return MinuitClient.on(Feature.MENUS);
    }

    static Page active(String kind) {
        if (kind == null || !on() || GameArea.MENUS.theme() == null || OtherMenuMods.ownScreen(kind)) {
            return null;
        }
        MenuLook look = MinuitClient.menuLook();
        return look == null ? null : look.page(kind);
    }

    public static boolean background(Draw d, String kind, int width, int height, Supplier<List<Box>> widgets) {
        Page page = active(kind);
        if (page == null || page.background == null) {
            return false;
        }
        ScreenBackground.Painter painter = page.background instanceof ScreenBackground.Painter p ? p : null;
        if (painter == null) {
            ScreenBackground named = ScreenBackground.byId((String) page.background);
            if (named == null) {
                return false;
            }
            painter = named::paint;
        }
        Palette palette = GameArea.MENUS.palette();
        painter.paint(d, palette, width, height);
        decor(d, page, true, width, height, widgets);
        return true;
    }

    public static void over(Draw d, String kind, int width, int height, Supplier<List<Box>> widgets) {
        Page page = active(kind);
        if (page != null) {
            decor(d, page, false, width, height, widgets);
        }
    }

    private static void decor(Draw d, Page page, boolean under, int width, int height, Supplier<List<Box>> boxes) {
        List<Box> widgets = null;
        for (Piece p : page.decor) {
            if (p.under == under) {
                widgets = widgets != null ? widgets : boxes.get();
                Box box = anchor(p.anchor, width, height, widgets, page.logo, Math.max(1, d.guiScale()));
                if (box != null) {
                    p.draw(d, box);
                }
            }
        }
    }

    public static void containerDecor(Draw d, int width, int height, int left, int top, int w, int h) {
        if (!on() || GameArea.INVENTORIES.theme() == null) {
            return;
        }
        List<Piece> decor = MinuitClient.containerDecor();
        if (decor == null || decor.isEmpty()) {
            return;
        }
        for (Piece p : decor) {
            Box box = containerAnchor(p.anchor, width, height, left, top, w, h);
            if (box != null) {
                p.draw(d, box);
            }
        }
    }

    static Box containerAnchor(String anchor, int width, int height, int left, int top, int w, int h) {
        switch (anchor) {
            case "screen":
                return new Box("screen", 0, 0, width, height);
            case "panel":
                return new Box("panel", left, top, w, h);
            case "panel.title":
                return new Box("panel.title", left + 8, top + 6, Math.max(0, w - 16), 9);
            default:
                return null;
        }
    }

    public static boolean logo(Draw d, int screenWidth, float alpha) {
        Page page = active(TITLE);
        Logo logo = page == null ? null : page.logo;
        if (logo == null) {
            return false;
        }
        if (logo.art != null) {
            float s = logoScale(logo.art.width, logo.maxWidth * screenWidth, Math.max(1, d.guiScale()));
            d.push((screenWidth - logo.art.width * s) / 2F, logo.y, s);
            d.blit(logo.art.image, 0, 0, 0, 0, logo.art.width, logo.art.height, logo.art.width, logo.art.height, alpha);
            d.pop();
        }
        return true;
    }

    /**
     * True when the pack changes the title's background, logo or splash: on 1.12.2 the port then draws the title
     * screen itself, since the game draws all three in one method with no hook between.
     */
    public static boolean titleChanged() {
        Page page = active(TITLE);
        return page != null && (page.background != null || page.logo != null || page.hideSplash);
    }

    public static boolean hideSplash() {
        Page page = active(TITLE);
        return page != null && page.hideSplash;
    }

    static float logoScale(int logoWidth, float room, int guiScale) {
        float fit = room * guiScale / logoWidth;
        float screenPx = fit >= 1F ? (float) Math.floor(fit + 1E-4F) : fit;
        return screenPx / guiScale;
    }

    static Box anchor(String anchor, int width, int height, List<Box> widgets, Logo logo, int guiScale) {
        switch (anchor) {
            case "screen":
                return new Box("screen", 0, 0, width, height);
            case "logo":
                return logoBox(width, logo, guiScale);
            case "buttons": {
                if (widgets.isEmpty()) {
                    return null;
                }
                int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
                for (Box b : widgets) {
                    x0 = Math.min(x0, b.x());
                    y0 = Math.min(y0, b.y());
                    x1 = Math.max(x1, b.right());
                    y1 = Math.max(y1, b.y() + b.h());
                }
                return new Box("buttons", x0, y0, x1 - x0, y1 - y0);
            }
            default:
                if (anchor.startsWith("button.")) {
                    try {
                        int n = Integer.parseInt(anchor.substring(7));
                        return n >= 0 && n < widgets.size() ? widgets.get(n) : null;
                    } catch (NumberFormatException e) {
                        return null;
                    }
                }
                return null;
        }
    }

    static Box logoBox(int width, Logo logo, int guiScale) {
        if (logo == null || logo.art == null) {
            return new Box("logo", width / 2 - GAME_LOGO_W / 2, GAME_LOGO_Y, GAME_LOGO_W, GAME_LOGO_H);
        }
        float s = logoScale(logo.art.width, logo.maxWidth * width, guiScale);
        int w = Math.round(logo.art.width * s);
        return new Box("logo", Math.round((width - logo.art.width * s) / 2F), logo.y, w, Math.round(logo.art.height * s));
    }

    @FunctionalInterface
    public interface Opener {
        java.io.InputStream open(String texture) throws java.io.IOException;
    }

    /** The WCAG ratio below which the game's white text over a pack picture is logged as hard to read. */
    static final double TEXT_CONTRAST = 4.5;

    private static final java.util.Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void checkContrast(Opener open, java.util.function.Consumer<String> warn) {
        MenuLook look = MinuitClient.menuLook();
        if (look == null || !on()) {
            return;
        }
        for (String kind : new String[]{TITLE, PAUSE, MENUS}) {
            Art art = look.page(kind).picture;
            if (art == null || WARNED.contains(art.image + " " + kind)) {
                continue;
            }
            int[] argb;
            int w;
            int h;
            try (java.io.InputStream in = open.open(art.image)) {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(in);
                if (img == null) {
                    continue;
                }
                w = img.getWidth();
                h = img.getHeight();
                argb = img.getRGB(0, 0, w, h, null, 0, w);
            } catch (java.io.IOException | RuntimeException e) {
                continue;
            }
            boolean bottom = TITLE.equals(kind);
            double ratio = whiteContrast(argb, w, h, bottom ? h - Math.max(1, h / 12) : 0, bottom ? h : Math.max(1, h / 8));
            if (ratio < TEXT_CONTRAST) {
                WARNED.add(art.image + " " + kind);
                warn.accept(String.format(Locale.ROOT, "minuit menus: white text on the %s screen reads at %.1f:1 over %s"
                        + " along its %s edge (4.5:1 wanted); darken that strip of the picture", kind, ratio, art.image,
                        bottom ? "bottom" : "top"));
            }
        }
    }

    static double whiteContrast(int[] argb, int w, int h, int y0, int y1) {
        double sum = 0;
        int n = 0;
        for (int y = Math.max(0, y0); y < Math.min(h, y1); y++) {
            for (int x = 0; x < w; x++) {
                sum += dev.dryaides.minuit.draw.Shapes.luminance(argb[y * w + x]);
                n++;
            }
        }
        double mean = n == 0 ? 0 : sum / n;
        return 1.05 / (mean + 0.05);
    }

    static float[] pointOf(String anchor) {
        int dot = anchor.lastIndexOf('.');
        if (dot < 0) {
            return null;
        }
        String point = anchor.substring(dot + 1).toLowerCase(Locale.ROOT);
        for (int i = 0; i < POINTS.length; i++) {
            if (POINTS[i].equals(point)) {
                return new float[]{(i % 3) / 2F, (i / 3) / 2F};
            }
        }
        return null;
    }

    static int whole(Object plain, int fallback) {
        return plain instanceof Number n ? n.intValue() : fallback;
    }
}
