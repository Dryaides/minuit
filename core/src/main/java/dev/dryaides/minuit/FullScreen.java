package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.ClientConfigFile;
import dev.dryaides.minuit.internal.HostState;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * The boxes of a screen that owns the whole window, in two modes: {@link Mode#FRAMED}, a face inside the window
 * with a margin, and {@link Mode#EDGE_TO_EDGE}, a face whose border lies past the window edges. Both put a header on
 * top and a hint bar at the bottom; everything here is in screen coordinates.
 */
@Incubating
public final class FullScreen {

    public enum Mode { FRAMED, EDGE_TO_EDGE }

    /** The framed mode's margins; the top one leaves the theme tab its place on the top edge. */
    public static final int MARGIN = 5;
    public static final int MARGIN_TOP = ThemeTab.OUT - ThemeTab.FOOT;
    public static final int HEADER = 24;
    /** {@link KbdComponent#HEIGHT} and 2 px above and below. */
    public static final int HINTS = KbdComponent.HEIGHT + 4;
    /** Between the boxes of {@link #columns}. */
    public static final int GAP = 12;

    private FullScreen() {
    }

    /** The face's box: the window less the margins when framed, the whole window edge to edge. */
    public static Box frame(Mode mode, int screenW, int screenH) {
        if (mode == Mode.EDGE_TO_EDGE) {
            return new Box("frame", 0, 0, screenW, screenH);
        }
        return new Box("frame", MARGIN, MARGIN_TOP, screenW - 2 * MARGIN, screenH - MARGIN_TOP - MARGIN);
    }

    /** Between the header and the hint bar, or down to the frame's bottom without a hint bar. */
    public static Box body(Box frame, boolean hints) {
        int top = frame.y() + HEADER;
        int bottom = frame.bottom() - (hints ? HINTS : 0);
        return new Box("body", frame.x(), top, frame.w(), Math.max(0, bottom - top));
    }

    /** {@code width} centred in {@code body}, never wider than it. */
    public static Box column(Box body, int width) {
        int w = Math.min(width, body.w());
        return new Box("column", body.x() + (body.w() - w) / 2, body.y(), w, body.h());
    }

    /**
     * As many columns as {@code body} holds at {@code min} wide and {@link #GAP} apart, from 1 to {@code most}, each as
     * wide as the space allows up to {@code max}, centred as a group. Under {@code min} one column takes the body.
     */
    public static Box[] columns(Box body, int min, int max, int most) {
        int count = 1;
        while (count < most && (count + 1) * min + count * GAP <= body.w()) {
            count++;
        }
        int width = Math.min(max, (body.w() - (count - 1) * GAP) / count);
        int total = count * width + (count - 1) * GAP;
        int left = body.x() + (body.w() - total) / 2;
        Box[] out = new Box[count];
        for (int i = 0; i < count; i++) {
            out[i] = new Box("column[" + i + "]", left + i * (width + GAP), body.y(), width, body.h());
        }
        return out;
    }

    /** minuit's default face opacity, the player's setting until they move it. */
    public static final int FACE_OPACITY_DEFAULT = ClientConfigFile.Settings.FACE_OPACITY_DEFAULT;
    /** minuit's default backdrop dimming, the player's setting until they move it. */
    public static final int DIM_DEFAULT = ClientConfigFile.Settings.FULL_SCREEN_DIM_DEFAULT;

    /** {@code theme} with its face at the player's opacity and dim, the same in both modes. */
    public static Theme theme(Theme theme) {
        return theme(theme, Look.NONE);
    }

    /** {@code theme} with its face at the opacity and dim {@code look} resolves to against the player's settings. */
    @Incubating
    public static Theme theme(Theme theme, Look look) {
        Look.Resolved r = look.resolve();
        return theme.withFace(r.faceOpacity() / 100F, r.dim());
    }

    /** One of the values a {@link Look} sets. */
    @Incubating
    public enum Part { FACE_OPACITY, DIM, BLUR, BACKGROUND }

    /**
     * A screen's own defaults, set by the mod: face opacity, backdrop dimming, blur and background, each unset
     * until the mod sets it. The player's setting wins over a mod default once the player has moved it off
     * minuit's default; a part the mod marks {@link #fixed} wins over the player. {@link #barsOnly} drops the
     * body's face and keeps the header and the hint bar, so the game shows between them under the widgets' plates.
     */
    @Incubating
    public static final class Look {

        /** Nothing set: the player's settings as they are. */
        public static final Look NONE = new Look(null, null, null, null, null, false, EnumSet.noneOf(Part.class));

        private final Integer faceOpacity;
        private final Integer dim;
        private final Boolean blur;
        private final String background;
        private final ScreenBackground own;
        private final boolean barsOnly;
        private final Set<Part> fixed;

        private Look(Integer faceOpacity, Integer dim, Boolean blur, String background, ScreenBackground own,
                     boolean barsOnly, Set<Part> fixed) {
            this.faceOpacity = faceOpacity;
            this.dim = dim;
            this.blur = blur;
            this.background = background;
            this.own = own;
            this.barsOnly = barsOnly;
            this.fixed = fixed;
        }

        /** The face's opacity, 0 to 100. */
        public Look faceOpacity(int percent) {
            return new Look(clamp(percent), this.dim, this.blur, this.background, this.own, this.barsOnly, this.fixed);
        }

        /** How dark the backdrop under the face goes, 0 to 100. */
        public Look dim(int percent) {
            return new Look(this.faceOpacity, clamp(percent), this.blur, this.background, this.own, this.barsOnly,
                    this.fixed);
        }

        public Look blur(boolean on) {
            return new Look(this.faceOpacity, this.dim, on, this.background, this.own, this.barsOnly, this.fixed);
        }

        /** A {@link ScreenBackground} id: a pattern, a pack's tile or image, or {@link ScreenBackground#NONE}. */
        public Look background(String id) {
            return new Look(this.faceOpacity, this.dim, this.blur, Objects.requireNonNull(id, "id"), null,
                    this.barsOnly, this.fixed);
        }

        /**
         * The mod's own picture, {@code width} by {@code height} pixels, covering the screen as
         * {@link ScreenBackground#image} does.
         */
        public Look image(String texture, int width, int height) {
            ScreenBackground own = new ScreenBackground("image:" + Objects.requireNonNull(texture, "texture"), "",
                    Integer.MAX_VALUE, ScreenBackground.image(texture, width, height));
            return new Look(this.faceOpacity, this.dim, this.blur, own.id(), own, this.barsOnly, this.fixed);
        }

        /**
         * Header and hint bar keep their face at the resolved opacity, the body has none, so the world shows sharp
         * between them: unless this look sets {@link #dim} or {@link #blur} itself, it takes dimming 0 and blur off
         * as the screen's defaults, which the player's moved settings still override.
         */
        public Look barsOnly() {
            return new Look(this.faceOpacity, this.dim == null ? 0 : this.dim, this.blur == null ? false : this.blur,
                    this.background, this.own, true, this.fixed);
        }

        /** The mod's values for {@code parts} win over the player's on this screen. */
        public Look fixed(Part... parts) {
            Set<Part> set = EnumSet.noneOf(Part.class);
            set.addAll(this.fixed);
            for (Part part : parts) {
                set.add(Objects.requireNonNull(part, "part"));
            }
            return new Look(this.faceOpacity, this.dim, this.blur, this.background, this.own, this.barsOnly, set);
        }

        public boolean isBarsOnly() {
            return this.barsOnly;
        }

        /** This look against the player's current settings. */
        public Resolved resolve() {
            HostState.FullScreenLook player = HostState.fullScreen();
            return resolve(player.faceOpacity(), player.dim(), player.blur(),
                    ScreenBackground.byId(player.background()).id());
        }

        /**
         * This look against the player's values. A player value counts as the player's choice when it differs from
         * minuit's default ({@link #FACE_OPACITY_DEFAULT}, {@link #DIM_DEFAULT}, blur on, background
         * {@link ScreenBackground#NONE}); a mod value fills in where the player made no choice.
         */
        public Resolved resolve(int playerFace, int playerDim, boolean playerBlur, String playerBackground) {
            String bg = playerBackground == null ? ScreenBackground.NONE : playerBackground;
            return new Resolved(
                    pick(Part.FACE_OPACITY, this.faceOpacity, playerFace, playerFace != FACE_OPACITY_DEFAULT),
                    pick(Part.DIM, this.dim, playerDim, playerDim != DIM_DEFAULT),
                    pick(Part.BLUR, this.blur, playerBlur, !playerBlur),
                    pick(Part.BACKGROUND, this.background, bg, !bg.equals(ScreenBackground.NONE)),
                    this.barsOnly);
        }

        private <T> T pick(Part part, T mod, T player, boolean playerChose) {
            if (mod == null) {
                return player;
            }
            return this.fixed.contains(part) || !playerChose ? mod : player;
        }

        private static int clamp(int percent) {
            return Math.max(0, Math.min(100, percent));
        }

        /** The background {@code id} names: the mod's own picture, else {@link ScreenBackground#byId}. */
        public ScreenBackground backgroundOf(String id) {
            return this.own != null && this.own.id().equals(id) ? this.own : ScreenBackground.byId(id);
        }

        /** The values a {@link Look} resolves to, which a full-screen screen draws with; {@code background} is an id. */
        public record Resolved(int faceOpacity, int dim, boolean blur, String background, boolean barsOnly) {
        }
    }

    /** How far the back arrow and the title move right: past the theme tab that sits at the header's left edge to edge. */
    static int headerOffset(Mode mode) {
        return mode == Mode.EDGE_TO_EDGE ? ThemeTab.ACROSS + 4 : 0;
    }

    /** The header band: inside the frame's border when framed, the full width from the window top edge to edge. */
    static Box header(Theme theme, Mode mode, Box frame) {
        if (mode == Mode.EDGE_TO_EDGE) {
            return new Box("header", frame.x(), frame.y(), frame.w(), HEADER);
        }
        Insets in = theme.frame().panelInsets();
        return new Box("header", frame.x() + in.left(), frame.y() + in.top(), frame.w() - in.left() - in.right(),
                HEADER - in.top());
    }

    /** Where the hint bar sits: the bottom {@link #HINTS} rows, inside the frame's sides when framed. */
    static Box hints(Theme theme, Mode mode, Box frame) {
        if (mode == Mode.EDGE_TO_EDGE) {
            return new Box("hints", frame.x(), frame.bottom() - HINTS, frame.w(), HINTS);
        }
        Insets in = theme.frame().panelInsets();
        return new Box("hints", frame.x() + in.left(), frame.bottom() - in.bottom() - HINTS + 2,
                frame.w() - in.left() - in.right(), HINTS - 2);
    }

    /**
     * The face, the header and the rule over the hint bar. Edge to edge, the family's panel is grown by its
     * {@link FrameStyle#panelInsets} on every side, so its border falls past the window and its inside covers it.
     */
    static void drawFrame(Draw d, Theme theme, Mode mode, Box frame, boolean hints) {
        drawFrame(d, theme, mode, frame, hints, false);
    }

    /** {@code barsOnly} paints the face on the header and the hint bar alone; edge to edge their outer borders fall past the window. */
    static void drawFrame(Draw d, Theme theme, Mode mode, Box frame, boolean hints, boolean barsOnly) {
        Palette p = theme.palette();
        FrameStyle style = theme.frame();
        if (barsOnly) {
            Insets in = style.panelInsets();
            int grow = mode == Mode.EDGE_TO_EDGE ? 1 : 0;
            int x = frame.x() - grow * in.left();
            int w = frame.w() + grow * (in.left() + in.right());
            style.panel(d, p, x, frame.y() - grow * in.top(), w, HEADER + grow * in.top());
            if (hints) {
                int top = frame.bottom() - HINTS - (mode == Mode.FRAMED ? in.bottom() : 0);
                style.panel(d, p, x, top, w, frame.bottom() - top + grow * in.bottom());
            }
        } else if (mode == Mode.EDGE_TO_EDGE) {
            Insets in = style.panelInsets();
            style.panel(d, p, frame.x() - in.left(), frame.y() - in.top(), frame.w() + in.left() + in.right(),
                    frame.h() + in.top() + in.bottom());
        } else {
            style.panel(d, p, frame.x(), frame.y(), frame.w(), frame.h());
        }
        Box header = header(theme, mode, frame);
        style.header(d, p, header.x(), header.y(), header.w(), header.h());
        if (hints) {
            Box bar = hints(theme, mode, frame);
            d.fill(bar.x(), bar.y() - 1, bar.right(), bar.y(), p.surfaceEdge());
        }
    }
}
