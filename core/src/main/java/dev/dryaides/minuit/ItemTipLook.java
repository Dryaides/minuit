package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.ThemeGeneration;
import dev.dryaides.minuit.internal.TipPalettes;
import dev.dryaides.minuit.internal.ContainerTab;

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
    static final ItemTipLook GAME = new ItemTipLook();
    private static Palette gameKeys;

    private final Theme theme;
    private final Palette palette;
    private final int face;
    private final int ink;
    private final int soft;

    ItemTipLook(Theme theme) {
        this.theme = theme;
        Palette p = TipPalettes.of(theme);
        this.palette = p;
        // the popup lays a solid backing under a see-through surface, so its words sit on the solid colour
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

    /** The look of {@code theme}'s popup, or the game's box for null; one kept per theme and generation. */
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
            game = new ItemTipLook(Themes.byId(ContainerTab.THEME_ID));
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

    /** The theme this look draws in, null for the game's box. */
    @Internal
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

    /** The box recorded by {@link #box} when it holds the point {@code x, y}, as {x, y, w, h}; null otherwise. */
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

    /**
     * The card's decorations over the frame drawn by {@link #frame} with the same box: border, glow and corner marks
     * in the family's shape ({@link FrameStyle#panelEdge}, {@link FrameStyle#ringAround}, {@link FrameStyle#plate}),
     * and the header band down to {@code bandEnd} below the content's top (0: none).
     */
    void decor(Draw d, Tip tip, int x, int y, int w, int h, int bandEnd) {
        decor(d, tip, x, y, w, h, 2 - PAD, bandEnd);
    }

    /** As {@link #decor(Draw, Tip, int, int, int, int, int)}, band and bar from {@code bandTop} below the content's top. */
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
            // a cap on the corner's curve: where a rounded corner's arc crosses the diagonal, about 0.29 r in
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

    /**
     * {@code tip}'s corner mark ({@link Tip.Builder#cornerMark}) over the bottom right corner of the frame round
     * {@code x, y, w, h}: a {@link #CORNER_SQUARE} px {@link FrameStyle#plate} centred on the frame's border line at
     * that corner, in the decor colour (the accent without one), its letter or 8 px picture in an ink that reads on
     * it. The game's own box draws none.
     */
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

    /** How far {@code tip}'s corner mark reaches past the frame's outer right and bottom edges; 0 when none draws. */
    int markReach(Tip tip) {
        return this.theme == null || !hasMark(tip) ? 0 : CORNER_SQUARE / 2 - 2;
    }

    /** How far {@code tip}'s corner mark reaches into the content's bottom right corner; 0 when none draws. */
    int markRoom(Tip tip) {
        return this.theme == null || !hasMark(tip) ? 0 : CORNER_SQUARE / 2 + 2 - PAD;
    }

    /**
     * The colour {@code role} takes in the theme's palette, its fallback when the chroma leaves it unset (0): link
     * and mark take the accent, slot the well, value good.
     */
    private int paletteColor(Palette.Role role) {
        return switch (role) {
            case LINK -> this.palette.linkInk();
            case MARK -> this.palette.markInk();
            case SLOT -> this.palette.slotFace();
            case VALUE -> this.palette.valueInk();
            default -> this.palette.get(role);
        };
    }

    /**
     * The square a header picture sits in, {@code size} on a side: the family's {@link FrameStyle#iconFrame}, or a
     * 1 px {@code ring} in the game's box.
     */
    void iconFrame(Draw d, int x, int y, int size, int ring) {
        if (this.theme != null) {
            this.theme.frame().iconFrame(d, this.palette, x, y, size);
        } else {
            Shapes.ring(d, x, y, size, size, 0, ring);
        }
    }

    /** The colour {@code tip}'s decorations take, moved until it reads 3:1 on the face; 0 when it wears none. */
    int decorColor(Tip tip) {
        if (tip.decor().isEmpty()) {
            return 0;
        }
        Palette.Role role = tip.decorRole();
        int c = role == null ? tip.decorRgb() : this.theme != null ? paletteColor(role) : gameInk(role);
        return SeriesColors.reach(c | 0xFF000000, this.face, 0D, RULE) | 0xFF000000;
    }

    /** The header band's face: the popup's face tinted with the decor colour. */
    int bandFace(int decor) {
        return Shapes.mix(this.face, decor, BAND_MIX) | 0xFF000000;
    }

    /** The mark of an ornament rule: the card's decor colour, or the accent, at 3:1 on the face. */
    int mark(Tip tip) {
        int c = decorColor(tip);
        if (c != 0) {
            return c;
        }
        int accent = this.theme != null ? this.palette.accent() : gameInk(Palette.Role.ACCENT);
        return SeriesColors.reach(accent | 0xFF000000, this.face, 0D, RULE) | 0xFF000000;
    }

    /** {@code ink} kept when it reads 4.5:1 on {@code under}, else moved in lightness until it does. */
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

    /**
     * The ink of {@code role} on {@code under} (0: the popup's face): the theme's colour, moved until it reads
     * 4.5:1; in the game's box, the game's own format colours.
     */
    int role(Palette.Role role, int under) {
        int ua = under >>> 24;
        // A translucent fill (the game box's pill) shows the face through it: measure what the eye gets.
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

    /** A fill colour of the box: the theme's, or a shade that sits on the game's box; a rule reaches 3:1 on the face. */
    int fill(Palette.Role role) {
        if (role == Palette.Role.LINE) {
            int line = this.theme != null ? this.palette.get(role) : 0xFF6A58B8;
            return SeriesColors.reach(line, this.face, 0D, RULE);
        }
        return this.theme != null ? paletteColor(role) : 0x30FFFFFF;
    }

    /** The palette key caps take in this box: the theme's tip palette, or dark caps that sit on the game's box. */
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

    /** The frame style key caps take in this box. */
    FrameStyle keyFrame() {
        return this.theme != null ? this.theme.frame() : FrameStyles.SLATE;
    }

    /** The fill of a chip in {@code role}'s colour, opaque; a neutral grey for null (a dimmed chip). */
    int chipFill(Palette.Role role) {
        if (role == null) {
            return this.theme != null ? this.palette.section() | 0xFF000000 : 0xFF373737;
        }
        return (this.theme != null ? paletteColor(role) : gameInk(role)) | 0xFF000000;
    }

    /** Text on a chip filled with {@code fill}: white or near-black, whichever contrasts more. */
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
     * The colour a span styled {@code rgb} takes in this box, 0xAARRGGBB. The game's white takes the main ink and its
     * two greys the soft ink; any other colour keeps its hue and chroma, moved in lightness only until it reads 4.5:1
     * on the popup, so a rarity or an attribute line still says what it says in the game's box.
     */
    public int inkOf(int rgb) {
        int c = rgb & 0xFFFFFF;
        if (this.theme == null) {
            return Shapes.contrast(c | 0xFF000000, this.face) >= Ink.TEXT ? c | 0xFF000000
                    : SeriesColors.reach(c, this.face, 0D, Ink.TEXT) | 0xFF000000;
        }
        if (c == 0xFFFFFF) {
            return this.ink;
        }
        if (c == 0xAAAAAA || c == 0x555555) {
            return this.soft;
        }
        return reads(c, this.face) ? c | 0xFF000000 : SeriesColors.reach(c, this.face, 0D, Ink.TEXT) | 0xFF000000;
    }

    static boolean reads(int rgb, int face) {
        return Shapes.contrast(rgb | 0xFF000000, face | 0xFF000000) >= Ink.TEXT;
    }

    int face() {
        return this.face;
    }

    int ink() {
        return this.ink;
    }

    int soft() {
        return this.soft;
    }
}
