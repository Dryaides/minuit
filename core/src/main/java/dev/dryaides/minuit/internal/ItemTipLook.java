package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Ink;
import dev.dryaides.minuit.widget.PlacedIcon;
import dev.dryaides.minuit.widget.SeriesColors;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.widget.TipInk;
import dev.dryaides.minuit.internal.ThemeGeneration;
import dev.dryaides.minuit.internal.TipPalettes;
import dev.dryaides.minuit.internal.GameArea;

/**
 * A tooltip in a theme's popup: the frame round the lines and the inks that read on it. {@link TipDelay} draws
 * minuit's own tips with it; the game's tooltips wear it too when the player turns on "Theme item tooltips
 * everywhere", through the hooks of each Minecraft version, which call {@link #begin} where the game draws its box,
 * {@link #nextInk} and {@link #keeps} for each text line, and {@link #end} once the tooltip is drawn. Only the box and
 * the text lines change: pictures other mods put in a tooltip (maps, bundles, icons) draw as they always do.
 *
 * <p>Not API: called on the render thread by the kit's own hooks.
 */
@Internal
public final class ItemTipLook implements TipInk {

    /** From the tooltip's lines to the frame's edge, on every side: the game's 3 pixels and its outer line. */
    public static final int PAD = 4;

    private static final double DIM = 3D;
    private static final double RULE = 3D;
    private static final float BAND_MIX = 0.28F;
    private static final int CORNER_MARK = 4;
    private static final int CORNER_SQUARE = 12;

    private static boolean hooked;
    private static ItemTipLook game;
    private static int gameGeneration = -1;
    private static ItemTipLook open;
    private static int line;
    private static ItemTipLook last;
    private static int lastGeneration = -1;
    private static boolean boxed;
    private static int boxX;
    private static int boxY;
    private static int boxW;
    private static int boxH;

    /** The game's own box (1.12.2 to 1.21.1 colours, TooltipRenderUtil): a face, a border fading top to bottom. */
    static final int GAME_FACE = 0xF0100010;
    static final int GAME_BORDER_TOP = 0x505000FF;
    static final int GAME_BORDER_BOTTOM = 0x5028007F;
    static final int[] CHAT = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    static final ItemTipLook GAME = new ItemTipLook();
    private static Palette gameKeys;

    private final Theme theme;
    private final Palette palette;
    private final int face;
    private final int ink;
    private final int soft;

    public ItemTipLook(Theme theme) {
        this.theme = theme;
        Palette p = TipPalettes.of(theme);
        this.palette = p;
        this.face = p.surface() | 0xFF000000;
        this.ink = Ink.on(p, this.face);
        this.soft = Ink.soft(p, this.face);
    }

    private ItemTipLook() {
        this.theme = null;
        this.palette = null;
        this.face = GAME_FACE | 0xFF000000;
        this.ink = 0xFFFFFFFF;
        this.soft = 0xFFAAAAAA;
    }

    static ItemTipLook of(Theme theme) {
        if (theme == null) {
            return GAME;
        }
        if (last == null || last.theme != theme || lastGeneration != ThemeGeneration.get()) {
            last = new ItemTipLook(theme);
            lastGeneration = ThemeGeneration.get();
        }
        return last;
    }

    /** Called by the Minecraft versions whose hooks draw the game's tooltips in the theme, before any screen opens. */
    public static void hook() {
        hooked = true;
    }

    /** True when this Minecraft version can draw the game's tooltips in the theme: the picker offers the option. */
    public static boolean hooked() {
        return hooked;
    }

    /**
     * Starts one of the game's tooltips. Returns the look to draw it in, the theme the player picked for minuit's
     * own screens, or null to leave the game's box: when {@code themed} is false (the option is off, or a mod or
     * the item chose its own tooltip box).
     */
    public static ItemTipLook begin(boolean themed) {
        line = 0;
        open = null;
        boxed = false;
        if (!themed) {
            return null;
        }
        if (game == null || gameGeneration != ThemeGeneration.get()) {
            game = new ItemTipLook(GameArea.TOOLTIPS.look());
            gameGeneration = ThemeGeneration.get();
        }
        open = game;
        return open;
    }

    /** Starts one of the game's tooltips in {@code theme}'s popup; null leaves the game's box and returns null. */
    @Internal
    public static ItemTipLook begin(Theme theme) {
        line = 0;
        boxed = false;
        open = theme == null ? null : of(theme);
        return open;
    }

    @Override
    public Theme theme() {
        return this.theme;
    }

    /** The look of the tooltip being drawn, or null outside a themed one. */
    public static ItemTipLook current() {
        return open;
    }

    /** Ends the tooltip: text drawn after it keeps the game's colours. */
    public static void end() {
        open = null;
        line = 0;
        boxed = false;
    }

    /**
     * Where the game draws the box of the tooltip begun last, its lines filling {@code x, y, w, h}, in its own
     * colours or this look's: the hooks call it after {@link #begin}, so that a minuit tip inside dresses the box
     * ({@link TipLayout#drawInGameBox}). Forgotten at the next {@link #begin} or at {@link #end}.
     */
    public static void box(int x, int y, int w, int h) {
        boxed = true;
        boxX = x;
        boxY = y;
        boxW = w;
        boxH = h;
    }

    static int[] boxAround(int x, int y) {
        if (!boxed || x < boxX || y < boxY || x > boxX + boxW || y > boxY + boxH) {
            return null;
        }
        return new int[] {boxX, boxY, boxW, boxH};
    }

    /** The frame round lines that start at {@code x, y} and fill {@code w} by {@code h}, as the game measures them. */
    public void frame(Draw d, int x, int y, int w, int h) {
        if (this.theme == null) {
            gameBox(d, x, y, w, h);
            return;
        }
        this.theme.frame().popup(d, this.palette, x - PAD, y - PAD, w + 2 * PAD, h + 2 * PAD);
    }

    void decor(Draw d, Tip tip, int x, int y, int w, int h, int bandEnd) {
        decor(d, tip, x, y, w, h, 2 - PAD, bandEnd);
    }

    void decor(Draw d, Tip tip, int x, int y, int w, int h, int bandTop, int bandEnd) {
        int c = decorColor(tip);
        if (c == 0) {
            return;
        }
        int ox = x - PAD;
        int oy = y - PAD;
        int ow = w + 2 * PAD;
        int oh = h + 2 * PAD;
        FrameStyle f = this.theme != null ? this.theme.frame() : null;
        Palette p = this.palette;
        if (tip.decor().contains(Tip.Decor.BAND) && bandEnd > 0) {
            int band = bandFace(c);
            if (f != null) {
                f.plate(d, p, ox + 2, y + bandTop, ow - 4, bandEnd - bandTop, band, 0);
            } else {
                d.fill(ox + 2, y + bandTop, ox + ow - 2, y + bandEnd, band);
            }
        }
        if (tip.decor().contains(Tip.Decor.BAR) && bandEnd > 0 && f != null) {
            f.plate(d, p, ox + 2, y + bandTop, ow - 4, bandEnd - bandTop, c, 0);
        }
        if (tip.decor().contains(Tip.Decor.GLOW)) {
            int outer = Shapes.alpha(c, 0x40);
            int inner = Shapes.alpha(c, 0x70);
            if (f != null) {
                f.ringAround(d, p, ox, oy, ow, oh, 2, outer);
                f.ringAround(d, p, ox, oy, ow, oh, 1, inner);
            } else {
                Shapes.band(d, ox - 2, oy - 2, ow + 4, oh + 4, 0, 2, outer);
                Shapes.band(d, ox - 1, oy - 1, ow + 2, oh + 2, 0, 1, inner);
            }
        }
        if (tip.decor().contains(Tip.Decor.BORDER)) {
            if (f != null) {
                f.panelEdge(d, p, ox, oy, ow, oh, 1, c);
            } else {
                Shapes.ring(d, ox + 1, oy + 1, ow - 2, oh - 2, 0, c);
            }
        }
        if (tip.decor().contains(Tip.Decor.CORNERS)) {
            int k = (f != null ? f.corner() : 0) * 29 / 100 - 1;
            int s = CORNER_MARK;
            int[] xs = {ox + k, ox + ow - k - s};
            int[] ys = {oy + k, oy + oh - k - s};
            for (int cx : xs) {
                for (int cy : ys) {
                    if (f != null) {
                        f.plate(d, p, cx, cy, s, s, c, 0);
                    } else {
                        d.fill(cx, cy, cx + s, cy + s, c);
                    }
                }
            }
        }
    }

    void cornerMark(Draw d, Tip tip, int x, int y, int w, int h) {
        if (this.theme == null || !hasMark(tip)) {
            return;
        }
        int c = mark(tip);
        int s = CORNER_SQUARE;
        int sx = x + w + PAD - 2 - s / 2;
        int sy = y + h + PAD - 2 - s / 2;
        this.theme.frame().plate(d, this.palette, sx, sy, s, s, c, 0);
        int ink = chipInk(c);
        if (tip.cornerIcon() != null) {
            new PlacedIcon(tip.cornerIcon(), TipLayout.INLINE_ICON).draw(d, sx + (s - TipLayout.INLINE_ICON) / 2,
                    sy + (s - TipLayout.INLINE_ICON) / 2, ink, 1F);
        } else {
            d.styled(tip.cornerLetter(), sx + (s - d.width(tip.cornerLetter()) + 1) / 2, sy + 2, ink, 0);
        }
    }

    private static boolean hasMark(Tip tip) {
        return tip.cornerLetter() != null || tip.cornerIcon() != null;
    }

    int markReach(Tip tip) {
        return this.theme == null || !hasMark(tip) ? 0 : CORNER_SQUARE / 2 - 2;
    }

    int markRoom(Tip tip) {
        return this.theme == null || !hasMark(tip) ? 0 : CORNER_SQUARE / 2 + 2 - PAD;
    }

    private int paletteColor(Palette.Role role) {
        return switch (role) {
            case LINK -> this.palette.linkInk();
            case MARK -> this.palette.markInk();
            case SLOT -> this.palette.slotFace();
            case VALUE -> this.palette.valueInk();
            default -> this.palette.get(role);
        };
    }

    void iconFrame(Draw d, int x, int y, int size, int ring) {
        if (this.theme != null) {
            this.theme.frame().iconFrame(d, this.palette, x, y, size);
        } else {
            Shapes.ring(d, x, y, size, size, 0, ring);
        }
    }

    int decorColor(Tip tip) {
        if (tip.decor().isEmpty()) {
            return 0;
        }
        Palette.Role role = tip.decorRole();
        int c = role == null ? tip.decorRgb() : this.theme != null ? paletteColor(role) : gameInk(role);
        return SeriesColors.reach(c | 0xFF000000, this.face, 0D, RULE) | 0xFF000000;
    }

    int bandFace(int decor) {
        return Shapes.mix(this.face, decor, BAND_MIX) | 0xFF000000;
    }

    int mark(Tip tip) {
        int c = decorColor(tip);
        if (c != 0) {
            return c;
        }
        int accent = this.theme != null ? this.palette.accent() : gameInk(Palette.Role.ACCENT);
        return SeriesColors.reach(accent | 0xFF000000, this.face, 0D, RULE) | 0xFF000000;
    }

    int readOn(int ink, int under) {
        return Shapes.contrast(ink, under) >= Ink.TEXT ? ink : SeriesColors.reach(ink, under, 0D, Ink.TEXT) | 0xFF000000;
    }

    /** TooltipRenderUtil.renderTooltipBackground, pixel for pixel. */
    private static void gameBox(Draw d, int x, int y, int w, int h) {
        int i = x - 3;
        int j = y - 3;
        int k = w + 6;
        int l = h + 6;
        d.fill(i, j - 1, i + k, j, GAME_FACE);
        d.fill(i, j + l, i + k, j + l + 1, GAME_FACE);
        d.fill(i, j, i + k, j + l, GAME_FACE);
        d.fill(i - 1, j, i, j + l, GAME_FACE);
        d.fill(i + k, j, i + k + 1, j + l, GAME_FACE);
        int fy = j + 1;
        int fh = l - 2;
        d.gradient(i, fy, i + 1, fy + fh, GAME_BORDER_TOP, GAME_BORDER_TOP, GAME_BORDER_BOTTOM, GAME_BORDER_BOTTOM);
        d.gradient(i + k - 1, fy, i + k, fy + fh, GAME_BORDER_TOP, GAME_BORDER_TOP, GAME_BORDER_BOTTOM,
                GAME_BORDER_BOTTOM);
        d.fill(i, fy - 1, i + k, fy, GAME_BORDER_TOP);
        d.fill(i, fy + fh, i + k, fy + fh + 1, GAME_BORDER_BOTTOM);
    }

    int role(Palette.Role role, int under) {
        int ua = under >>> 24;
        int on = under == 0 ? this.face
                : ua == 0 || ua == 0xFF ? under | 0xFF000000 : Shapes.mix(this.face, under | 0xFF000000, ua / 255F);
        double least = role == Palette.Role.TEXT_FAINT ? DIM : Ink.TEXT;
        if (this.theme == null) {
            int g = gameInk(role);
            return Shapes.contrast(g | 0xFF000000, on) >= least ? g : SeriesColors.reach(g, on, 0D, least) | 0xFF000000;
        }
        if (on == this.face) {
            if (role == Palette.Role.TEXT) {
                return this.ink;
            }
            if (role == Palette.Role.TEXT_SOFT) {
                return this.soft;
            }
        }
        int c = paletteColor(role);
        return Shapes.contrast(c | 0xFF000000, on) >= least ? c | 0xFF000000 : SeriesColors.reach(c, on, 0D, least) | 0xFF000000;
    }

    int fill(Palette.Role role) {
        if (role == Palette.Role.LINE) {
            int line = this.theme != null ? this.palette.get(role) : 0xFF6A58B8;
            return SeriesColors.reach(line, this.face, 0D, RULE);
        }
        return this.theme != null ? paletteColor(role) : 0x30FFFFFF;
    }

    Palette keyPalette() {
        if (this.theme != null) {
            return this.palette;
        }
        if (gameKeys == null) {
            // Through TipPalettes so a tooltip draw does not load Themes and its Gson reader (the site's TeaVM build).
            Palette base = dev.dryaides.minuit.internal.TipPalettes.gameKeysBase();
            if (base == null) {
                return this.palette;
            }
            gameKeys = Palette.builder(base)
                    .set(Palette.Role.SURFACE, GAME_FACE | 0xFF000000)
                    .set(Palette.Role.RAISED, 0xFF2C2440)
                    .set(Palette.Role.WELL_EDGE, 0xFF5A4C8C)
                    .set(Palette.Role.TEXT, 0xFFFFFFFF)
                    .set(Palette.Role.TEXT_SOFT, 0xFFAAAAAA)
                    .set(Palette.Role.DISABLED_TEXT, 0xFF555555)
                    .build();
        }
        return gameKeys;
    }

    FrameStyle keyFrame() {
        return this.theme != null ? this.theme.frame() : FrameStyles.SLATE;
    }

    int chipFill(Palette.Role role) {
        if (role == null) {
            return this.theme != null ? this.palette.section() | 0xFF000000 : 0xFF373737;
        }
        return (this.theme != null ? paletteColor(role) : gameInk(role)) | 0xFF000000;
    }

    int chipInk(int fill) {
        return Shapes.contrast(0xFFFFFFFF, fill) >= Shapes.contrast(0xFF101010, fill) ? 0xFFFFFFFF : 0xFF101010;
    }

    private static int gameInk(Palette.Role role) {
        return switch (role) {
            case TEXT_SOFT -> 0xFFAAAAAA;
            case TEXT_FAINT, DISABLED_TEXT -> 0xFF555555;
            case ACCENT, ACCENT_DEEP -> 0xFFFFAA00;
            case GOOD -> 0xFF55FF55;
            case WARN -> 0xFFFFFF55;
            case BAD, DESTRUCTIVE -> 0xFFFF5555;
            case LINK, PRIMARY -> 0xFF55FFFF;
            default -> 0xFFFFFFFF;
        };
    }

    @Override
    public int get(Palette.Role role) {
        return role(role, 0);
    }

    @Override
    public boolean themed() {
        return this.theme != null;
    }

    /** The ink of a text line's unstyled words: the theme's main ink, as the game draws them white. */
    public int nextInk() {
        line++;
        return this.ink;
    }

    /**
     * The colour a span styled {@code rgb} takes in this box, 0xAARRGGBB. In a theme the game's white takes the main
     * ink and its light grey the soft ink; pure black is drawn as it is; any other colour keeps its OKLab hue, moved in lightness only until it reads
     * 3:1 on the popup ({@link Ink#CHAT}), its chroma cut only as far as sRGB forces. The game's sixteen chat colours
     * also keep their dark and light pairs apart ({@link #chatInk}), so dark red never turns into red.
     */
    public int inkOf(int rgb) {
        int c = rgb & 0xFFFFFF;
        int fixed = themeInk(c);
        if (fixed != 0) {
            return fixed;
        }
        for (int i = 0; i < CHAT.length; i++) {
            if (CHAT[i] == c) {
                if (this.chatInks[i] == 0) {
                    this.chatInks[i] = chatInk(c);
                }
                return this.chatInks[i];
            }
        }
        return reads(c, this.face) ? c | 0xFF000000 : SeriesColors.lift(c, this.face, Ink.CHAT);
    }

    static final double CHAT_GAP = 0.07D;
    private static final double FAMILY_HUE = 40D;
    private final int[] chatInks = new int[CHAT.length];

    private int themeInk(int c) {
        if (c == 0) {
            return 0xFF000000;
        }
        if (this.theme == null) {
            return 0;
        }
        return c == 0xFFFFFF ? this.ink : c == 0xAAAAAA ? this.soft : 0;
    }

    private static double target(int d) {
        double[] lab = SeriesColors.oklab(d | 0xFF000000);
        return lab[0] < 0.5D && Math.hypot(lab[1], lab[2]) >= 0.15D ? Ink.CHAT_DEEP : Ink.CHAT;
    }

    private int chatInk(int c) {
        double[] own = SeriesColors.oklab(c | 0xFF000000);
        boolean grey = Math.hypot(own[1], own[2]) < 0.02D;
        java.util.List<Integer> family = new java.util.ArrayList<>();
        for (int d : CHAT) {
            double[] lab = SeriesColors.oklab(d | 0xFF000000);
            boolean dGrey = Math.hypot(lab[1], lab[2]) < 0.02D;
            if (dGrey != grey) {
                continue;
            }
            if (!grey) {
                double turn = Math.toDegrees(Math.atan2(lab[2], lab[1]) - Math.atan2(own[2], own[1]));
                if (Math.abs(((turn % 360D) + 540D) % 360D - 180D) > FAMILY_HUE) {
                    continue;
                }
            }
            family.add(d);
        }
        family.sort(java.util.Comparator.comparingDouble(d -> SeriesColors.oklab(d | 0xFF000000)[0]));
        int n = family.size();
        double[] source = new double[n];
        double[] out = new double[n];
        boolean[] fixed = new boolean[n];
        int[] base = new int[n];
        for (int i = 0; i < n; i++) {
            int d = family.get(i);
            source[i] = SeriesColors.oklab(d | 0xFF000000)[0];
            int theme = themeInk(d);
            fixed[i] = theme != 0;
            base[i] = fixed[i] ? theme : SeriesColors.lift(d, this.face, target(d));
            out[i] = SeriesColors.oklab(base[i])[0];
        }
        for (int i = n - 2; i >= 0; i--) {
            if (!fixed[i] && out[i] > source[i] + 1e-9) {
                double floor = SeriesColors.oklab(SeriesColors.lift(family.get(i), this.face,
                        Math.min(Ink.CHAT_FLOOR, target(family.get(i)))))[0];
                out[i] = Math.max(Math.min(out[i], out[i + 1] - CHAT_GAP), Math.max(floor, source[i]));
            }
        }
        for (int i = 1; i < n; i++) {
            boolean lifted = fixed[i - 1] || out[i - 1] > source[i - 1] + 1e-9;
            if (!fixed[i] && lifted && out[i] < out[i - 1] + CHAT_GAP) {
                out[i] = Math.min(0.99D, out[i - 1] + CHAT_GAP);
            }
        }
        int at = family.indexOf(c);
        if (fixed[at] || Math.abs(out[at] - SeriesColors.oklab(base[at])[0]) < 1e-9) {
            return base[at];
        }
        return Math.abs(out[at] - source[at]) < 1e-9 ? c | 0xFF000000 : SeriesColors.atLightness(c, out[at]);
    }

    static boolean reads(int rgb, int face) {
        return Shapes.contrast(rgb | 0xFF000000, face | 0xFF000000) >= Ink.CHAT;
    }

    public int face() {
        return this.face;
    }

    int ink() {
        return this.ink;
    }

    int soft() {
        return this.soft;
    }
}
