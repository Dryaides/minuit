package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Shapes;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.ThemeChoice;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.internal.port.Platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The whole-game theme: with the player's opt-in ({@code MinuitClient.wholeGame}), the game's own screens wear the
 * theme the player picked for minuit's page ({@link ContainerTab#THEME_ID}) through a resource pack that minuit
 * draws on the player's machine ({@link WholeGameArt}) and the game loads over every other pack. Off, nothing is
 * drawn, offered or changed.
 *
 * <p>The pack sits in {@code <game dir>/minuit/whole-game}; {@code minuit-key.txt} names the look it was drawn in,
 * so a start with the same look loads it as it is. A version port ({@link Port}) offers the folder to the game's pack
 * list, required and on top, reads the game's textures for the container backgrounds and reloads the game's
 * resources; the rest is here. Not API.
 */
public final class WholeGame {

    /** The pack's id in the game's pack list. */
    public static final String PACK_ID = "minuit_whole_game";
    /** Bumped when the drawing changes, so packs drawn by an older minuit are drawn again. */
    private static final int GENERATOR = 10;
    private static final String KEY_FILE = "minuit-key.txt";
    private static final String LIST_FILE = "minuit-files.txt";
    private static final int LABEL_GREY = 0x404040;
    /** The player list's box colour, Integer.MIN_VALUE in PlayerTabOverlay's render on 1.21.1 and 26.x. */
    private static final int TAB_GROUND = 0x80000000;

    /** What a version port does for the pack; the flow around it lives here. */
    public interface Port {
        /** The game's resource manager now. */
        Object resources();

        /** Texture {@code path} under {@code assets/minecraft/textures/} as the packs under minuit's give it, or null. */
        ImageSource.Pixels below(Object resources, String path);

        /** Reloads the game's resources, at once on the render thread or after the reload under way. */
        void reload();
    }

    private static volatile Port port;
    private static volatile Object source;
    /** The look of the pack the last scan of the game's pack list offered, null when it offered none. */
    private static volatile String offered;
    private static volatile Palette loaded;

    private WholeGame() {
    }

    /**
     * Called by a port that builds the pack, at client start; {@code packSource} is the game's
     * {@code RepositorySource} that offers the folder through {@link #offer}.
     */
    public static void install(Port versionPort, Object packSource) {
        source = packSource;
        port = versionPort;
    }

    /** The port's pack source, or null before the client starts or on versions with no pack. */
    public static Object source() {
        return source;
    }

    /** True on the game versions whose port builds the pack; the theme page offers the switch only there. */
    public static boolean supported() {
        return port != null;
    }

    /**
     * The look of the pack in {@link #dir} for the pack list's scan to offer, or null to offer none: the switch is
     * off or nothing was drawn yet. The port reports what it offered with {@link #offered}.
     */
    public static String offer() {
        offered = null;
        return MinuitClient.wholeGame() ? writtenKey(dir()) : null;
    }

    /** The scan offered the pack drawn in look {@code key}. */
    public static void offered(String key) {
        offered = key;
    }

    /**
     * Brings the game's screens to the player's switch and look; the theme page calls it as it closes, on the render
     * thread. Draws the pack if the look moved, and reloads only when the loaded pack differs from the one wanted.
     */
    public static void refresh() {
        Port p = port;
        if (p == null) {
            return;
        }
        String want = MinuitClient.wholeGame() ? drawn(p, p.resources()) : null;
        if (!Objects.equals(want, offered)) {
            p.reload();
        }
    }

    /**
     * Called by the theme reload listener with the game's fresh resource manager, after the families were read again.
     * The labels follow the loaded pack; a pack drawn in an older look (the families changed under it, or a first
     * start with the switch on) is drawn again and loaded by one more reload.
     */
    public static void reloaded(Object resources) {
        Port p = port;
        if (p == null || !MinuitClient.wholeGame()) {
            loaded = null;
            return;
        }
        Theme theme = theme();
        loaded = offered == null || WholeGameArt.sprites(theme).isEmpty() ? null : theme.palette();
        String want = drawn(p, resources);
        if (want != null && !want.equals(offered)) {
            p.reload();
        }
    }

    /** The look the game's own screens wear: the one picked on minuit's page, which the theme tab on them opens. */
    private static Theme theme() {
        return Themes.byId(ContainerTab.THEME_ID);
    }

    /**
     * The key of the pack on disk once it is drawn in the current look, or null when it could not be written. The
     * textures read from below are part of the key, so a pack added or removed under minuit draws the pack again.
     */
    private static String drawn(Port p, Object resources) {
        Theme theme = theme();
        List<WholeGameArt.Sprite> art = new ArrayList<>(WholeGameArt.sprites(theme));
        List<String> paths = new ArrayList<>();
        int panels = 0;
        int bars = 0;
        if (!art.isEmpty()) {
            paths.addAll(WholeGameArt.CONTAINERS);
            paths.add(WholeGameArt.ADVANCEMENT_WINDOW);
            paths.add(WholeGameArt.RECIPE_BOOK);
            panels = paths.size();
            paths.addAll(WholeGameArt.PANEL_SPRITES);
            paths.addAll(WholeGameArt.ADVANCEMENT_SPRITES);
            paths.addAll(WholeGameArt.BOOK_SPRITES);
            paths.addAll(WholeGameArt.MENU_GROUNDS);
            paths.addAll(WholeGameArt.RECIPE_OVERLAYS);
            bars = paths.size();
            for (String colour : WholeGameArt.BOSS_BAR_COLOURS) {
                paths.add(WholeGameArt.bossBarPath(colour, "progress"));
            }
        }
        List<ImageSource.Pixels> below = new ArrayList<>();
        for (String path : paths) {
            below.add(p.below(resources, path));
        }
        String key = key(Themes.choices().forMod(ContainerTab.THEME_ID), theme, sourceHash(below));
        Path dir = dir();
        if (key.equals(writtenKey(dir))) {
            return key;
        }
        for (int i = 0; i < below.size(); i++) {
            ImageSource.Pixels src = below.get(i);
            if (src != null && i >= bars) {
                int[][] bar = WholeGameArt.bossBar(theme, src.w(), src.h(), src.argb());
                if (bar != null) {
                    String colour = WholeGameArt.BOSS_BAR_COLOURS.get(i - bars);
                    art.add(new WholeGameArt.Sprite(WholeGameArt.bossBarPath(colour, "background"), src.w(), src.h(),
                            bar[0], null));
                    art.add(new WholeGameArt.Sprite(paths.get(i), src.w(), src.h(), bar[1], null));
                }
                continue;
            }
            int[] out = src == null ? null : i < panels ? WholeGameArt.container(theme, src.w(), src.h(), src.argb())
                    : WholeGameArt.MENU_GROUNDS.contains(paths.get(i))
                    ? WholeGameArt.menuGround(theme, paths.get(i), src.w(), src.h(), src.argb())
                    : WholeGameArt.RECIPE_OVERLAYS.contains(paths.get(i))
                    ? WholeGameArt.overlay(theme, paths.get(i), src.w(), src.h(), src.argb())
                    : WholeGameArt.onPanel(theme, paths.get(i), src.w(), src.h(), src.argb());
            if (out != null) {
                art.add(new WholeGameArt.Sprite(paths.get(i), src.w(), src.h(), out,
                        WholeGameArt.overlayBorder(paths.get(i), src.w(), src.h())));
            }
        }
        try {
            write(dir, key, art);
            return key;
        } catch (IOException e) {
            return null;
        }
    }

    /** A hash of the textures read from below, a missing one counted apart from an empty one. */
    static long sourceHash(List<ImageSource.Pixels> below) {
        long h = 1;
        for (ImageSource.Pixels src : below) {
            h = 31 * h + (src == null ? -1 : 31L * (31L * src.w() + src.h()) + Arrays.hashCode(src.argb()));
        }
        return h;
    }

    public static Path dir() {
        return Platform.gameDir().resolve("minuit").resolve("whole-game");
    }

    /**
     * A name for the look {@code theme} draws over the textures {@code sourceHash} sums up, {@code choice} being what
     * the player picked for it.
     */
    public static String key(ThemeChoice choice, Theme theme, long sourceHash) {
        String all = GENERATOR + "|" + choice + "|" + theme.frame().getClass().getName() + "|" + theme.palette()
                + "|" + Long.toHexString(sourceHash);
        return Integer.toHexString(all.hashCode()) + Integer.toHexString(all.length());
    }

    /** The look the pack in {@code dir} was drawn in, or null when there is none. */
    public static String writtenKey(Path dir) {
        try {
            Path key = dir.resolve(KEY_FILE);
            return Files.isRegularFile(key) && Files.isRegularFile(dir.resolve("pack.mcmeta"))
                    ? Files.readString(key, StandardCharsets.UTF_8).trim() : null;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Writes the pack: {@code art} under {@code assets/minecraft/textures/}, each file through a temporary so a
     * reload reading the folder meanwhile never meets half a PNG, then drops the files an earlier look wrote that
     * this one leaves to the game, and names the look last.
     */
    public static void write(Path dir, String key, List<WholeGameArt.Sprite> art) throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("pack.mcmeta", ThemePackExport.mcmeta("minuit: the game in your theme", 15)
                .getBytes(StandardCharsets.UTF_8));
        for (WholeGameArt.Sprite s : art) {
            String path = "assets/minecraft/textures/" + s.path();
            files.put(path, PngWriter.encode(s.w(), s.h(), s.argb()));
            String meta = s.mcmeta();
            if (meta != null) {
                files.put(path + ".mcmeta", meta.getBytes(StandardCharsets.UTF_8));
            }
        }
        Files.createDirectories(dir);
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            put(dir.resolve(f.getKey()), f.getValue());
        }
        Path list = dir.resolve(LIST_FILE);
        if (Files.isRegularFile(list)) {
            for (String old : Files.readAllLines(list, StandardCharsets.UTF_8)) {
                if (!old.isBlank() && !files.containsKey(old) && !old.contains("..")) {
                    Files.deleteIfExists(dir.resolve(old));
                }
            }
        }
        put(list, String.join("\n", new ArrayList<>(files.keySet())).getBytes(StandardCharsets.UTF_8));
        put(dir.resolve(KEY_FILE), key.getBytes(StandardCharsets.UTF_8));
    }

    private static void put(Path file, byte[] bytes) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, bytes);
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** The palette of the pack the game loaded at its last reload, or null while it loads none. */
    public static void loaded(Palette palette) {
        loaded = palette;
    }

    /** True while the game has the pack loaded: the text hooks recolour nothing otherwise. */
    public static boolean packLoaded() {
        return loaded != null;
    }

    /**
     * The colour of a label the game writes on a container's panel, {@code original} in its own ink: the game's
     * label grey (#404040) becomes the loaded pack's text colour, {@code original}'s alpha byte kept. Every other
     * colour (stack counts, enchanting and anvil costs, villager prices) keeps its meaning and stays. Unchanged while
     * no pack is loaded.
     */
    public static int panelText(int original) {
        Palette p = loaded;
        return p == null || (original & 0xFFFFFF) != LABEL_GREY ? original : original & 0xFF000000 | p.text() & 0xFFFFFF;
    }

    /**
     * A fill of the player list (Tab), {@code original} as the game gives it: its half-black box behind the
     * header, the rows and the footer becomes the theme's panel, nearly opaque; any other fill is a row's cell
     * and becomes the theme's well. Unchanged while no pack is loaded.
     */
    public static int tabFill(int original) {
        Palette p = loaded;
        if (p == null) {
            return original;
        }
        return original == TAB_GROUND ? 0xE0000000 | p.surface() & 0xFFFFFF : 0xFF000000 | p.well() & 0xFFFFFF;
    }

    /**
     * The colour of the player list's white text: the theme's ink on its well for the player names
     * ({@code onCell}), on its panel for the header and footer, {@code original}'s alpha kept (a spectator's
     * name is fainter). Coloured text and styled components keep their colours.
     */
    public static int tabText(int original, boolean onCell) {
        Palette p = loaded;
        if (p == null || (original & 0xFFFFFF) != 0xFFFFFF) {
            return original;
        }
        int ink = onCell ? Shapes.textFor(p, p.text(), p.well()) : Shapes.textFor(p, p.text(), p.surface());
        return original & 0xFF000000 | ink & 0xFFFFFF;
    }

    /**
     * A fill of the chat, {@code original} as the game gives it: the black under the messages becomes the theme's
     * panel, the black under the input line ({@code field}) its well, each darkened until the game's white text
     * reads on it over a bright world, {@code original}'s alpha kept (the player's chat opacity). The scroll bar and the message tag
     * marks keep their colours. Unchanged while no pack is loaded.
     */
    public static int chatFill(int original, boolean field) {
        Palette p = loaded;
        if (p == null || (original & 0xFFFFFF) != 0) {
            return original;
        }
        int c = field ? p.well() : p.surface();
        int alpha = original >>> 24;
        long key = (long) (c & 0xFFFFFF) << 8 | alpha;
        long[] slot = field ? FIELD_FILL : LINE_FILL;
        long hit = slot[0];
        int fill;
        if (hit != -1 && hit >>> 32 == key) {
            fill = (int) hit;
        } else {
            fill = underWhite(c, alpha);
            slot[0] = key << 32 | fill & 0xFFFFFFFFL;
        }
        return original & 0xFF000000 | fill & 0xFFFFFF;
    }

    /** The last darkened fill of the chat lines and of the input line, keyed by colour and opacity in the high bits. */
    private static final long[] LINE_FILL = {-1};
    private static final long[] FIELD_FILL = {-1};

    /** The bright world the chat is checked over: stone in daylight, lighter than most of what sits behind it. */
    static final int LIGHT_WORLD = 0xFFA0A0A0;

    /**
     * {@code c} darkened in steps until white text on it, laid at {@code alpha} over {@link #LIGHT_WORLD}, has a
     * contrast of 4.5 to 1; black when no darkening of {@code c} reaches it, as the game's own chat is.
     */
    static int underWhite(int c, int alpha) {
        int out = 0xFF000000 | c;
        for (int i = 0; i < 30; i++) {
            if (Shapes.contrast(0xFFFFFFFF, Shapes.mix(LIGHT_WORLD, out, alpha / 255F)) >= 4.5) {
                return out;
            }
            out = Shapes.mix(out, 0xFF000000, 0.15F);
        }
        return 0xFF000000;
    }

    /** The colour of a button or slider label, as {@link #panelText}: the theme's button ink, or its disabled ink. */
    public static int buttonText(int original, boolean active) {
        Palette p = loaded;
        if (p == null) {
            return original;
        }
        int ink = active ? Shapes.textFor(p, p.raisedText(), p.raised()) : p.disabledText();
        return original & 0xFF000000 | ink & 0xFFFFFF;
    }

    /**
     * Whether a label in {@code ink} keeps the game's text shadow, {@code shadow} being what the game asked for. The
     * game's shadow is the ink at a quarter brightness: under a light ink it lifts the text, under a dark ink (a light
     * theme's buttons) it doubles the strokes into a smear. With the pack loaded, the shadow stays only under an ink
     * lighter than the face it sits on: the disabled face under the disabled ink (a light theme's mid grey on a
     * pale face smears too), the raised face otherwise. Without a palette, a dark ink, nearer black than white by
     * WCAG luminance, drops it.
     */
    public static boolean labelShadow(int ink, boolean shadow) {
        if (!shadow) {
            return false;
        }
        Palette p = loaded;
        if (p == null) {
            return Shapes.luminance(ink) > DARK_INK_LUMINANCE;
        }
        int face = (ink & 0xFFFFFF) == (p.disabledText() & 0xFFFFFF) ? p.disabled() : p.raised();
        return Shapes.luminance(ink) > Shapes.luminance(face);
    }

    /** The luminance where a colour contrasts as much with black as with white (WCAG contrast 4.58 each way). */
    private static final double DARK_INK_LUMINANCE = 0.179;
}
