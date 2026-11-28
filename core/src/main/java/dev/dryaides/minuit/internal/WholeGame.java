package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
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

public final class WholeGame {

    public static final ClientKey<Boolean> KEY = ClientKey.flag("wholeGame", false, true)
            .askedAs(dev.dryaides.minuit.Feature.WHOLE_GAME, true);

    public static final String PACK_ID = "minuit_whole_game";
    /** Bumped when the drawing changes, so packs drawn by an older minuit are drawn again. */
    private static final int GENERATOR = 15;
    private static final String KEY_FILE = "minuit-key.txt";
    private static final String LIST_FILE = "minuit-files.txt";
    private static final int LABEL_GREY = 0x404040;
    /** The player list's box colour, Integer.MIN_VALUE in PlayerTabOverlay's render on 1.21.1 and 26.x. */
    private static final int TAB_GROUND = 0x80000000;

    public interface Port {
        Object resources();

        ImageSource.Pixels below(Object resources, String path);

        void reload();
    }

    private static volatile Port port;
    private static volatile Object source;
    private static volatile String offered;
    private static volatile Palette[] loaded = new Palette[GameArea.values().length];

    private static volatile boolean smoothContainers;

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

    public static Object source() {
        return source;
    }

    public static boolean supported() {
        return port != null;
    }

    public static String offer() {
        offered = null;
        return MinuitClient.wholeGame() && anyDrawn() ? writtenKey(dir()) : null;
    }

    public static void offered(String key) {
        offered = key;
    }

    // Called on the render thread; reloads only when the loaded pack differs from the one wanted.
    public static void refresh() {
        Port p = port;
        if (p == null) {
            return;
        }
        String want = MinuitClient.wholeGame() && anyDrawn() ? drawn(p, p.resources()) : null;
        if (!Objects.equals(want, offered)) {
            p.reload();
        }
    }

    public static void reloaded(Object resources) {
        Port p = port;
        Palette[] now = new Palette[GameArea.values().length];
        if (p == null || !MinuitClient.wholeGame() || !anyDrawn()) {
            loaded = now;
            smoothContainers = false;
            return;
        }
        boolean smooth = false;
        if (offered != null) {
            for (GameArea area : GameArea.values()) {
                Theme t = drawing(area);
                now[area.ordinal()] = t == null ? null : t.palette();
                smooth |= area == GameArea.INVENTORIES && t != null && t.frame().smooth();
            }
        }
        loaded = now;
        smoothContainers = smooth;
        String want = drawn(p, resources);
        if (want != null && !want.equals(offered)) {
            p.reload();
        }
    }

    private static Theme drawing(GameArea area) {
        if (!area.drawsSprites()) {
            return null;
        }
        Theme t = area.theme();
        return WholeGameArt.paints(t) ? t : null;
    }

    private static boolean anyDrawn() {
        return drawing(GameArea.MENUS) != null || drawing(GameArea.INVENTORIES) != null
                || drawing(GameArea.HUD) != null;
    }

    private enum Kind { CONTAINER, ON_PANEL, GROUND, OVERLAY, BAR, LEGACY }

    private record Part(String path, Theme theme, Kind kind, String colour) {
    }

    private static void take(List<Part> parts, List<String> paths, Theme theme, Kind kind) {
        for (String path : paths) {
            parts.add(new Part(path, theme, kind, null));
        }
    }

    private static String drawn(Port p, Object resources) {
        Theme menus = drawing(GameArea.MENUS);
        Theme inv = drawing(GameArea.INVENTORIES);
        Theme hud = drawing(GameArea.HUD);
        List<WholeGameArt.Sprite> art = new ArrayList<>();
        List<Part> parts = new ArrayList<>();
        if (menus != null) {
            art.addAll(WholeGameArt.widgets(menus));
            take(parts, WholeGameArt.MENU_GROUNDS, menus, Kind.GROUND);
        }
        if (inv != null) {
            take(parts, WholeGameArt.CONTAINERS, inv, Kind.CONTAINER);
            take(parts, List.of(WholeGameArt.ADVANCEMENT_WINDOW, WholeGameArt.RECIPE_BOOK), inv, Kind.CONTAINER);
            take(parts, WholeGameArt.PANEL_SPRITES, inv, Kind.ON_PANEL);
            take(parts, WholeGameArt.ADVANCEMENT_SPRITES, inv, Kind.ON_PANEL);
            take(parts, WholeGameArt.BOOK_SPRITES, inv, Kind.ON_PANEL);
            take(parts, WholeGameArt.RECIPE_OVERLAYS, inv, Kind.OVERLAY);
        }
        if (hud != null) {
            art.addAll(WholeGameArt.hud(hud));
            for (String colour : WholeGameArt.BOSS_BAR_COLOURS) {
                parts.add(new Part(WholeGameArt.bossBarPath(colour, "progress"), hud, Kind.BAR, colour));
            }
        }
        if (menus != null || hud != null) {
            parts.add(new Part(WholeGameArt.LEGACY_WIDGETS, menus, Kind.LEGACY, null));
        }
        List<ImageSource.Pixels> below = new ArrayList<>();
        for (Part part : parts) {
            below.add(p.below(resources, part.path()));
        }
        StringBuilder looks = new StringBuilder();
        for (GameArea area : GameArea.values()) {
            Theme t = drawing(area);
            if (t != null) {
                GameArea.Pick pick = MinuitClient.areaPick(area);
                ThemeChoice choice = pick != null && pick.choice() != null ? pick.choice()
                        : Themes.choices().forMod(ContainerTab.THEME_ID);
                looks.append(area).append('|').append(choice).append('|').append(t.frame().getClass().getName())
                        .append('|').append(t.palette()).append('|');
            }
        }
        String key = key(looks.toString(), sourceHash(below));
        Path dir = dir();
        if (key.equals(writtenKey(dir))) {
            return key;
        }
        for (int i = 0; i < parts.size(); i++) {
            ImageSource.Pixels src = below.get(i);
            if (src == null) {
                continue;
            }
            Part part = parts.get(i);
            Theme theme = part.theme();
            String path = part.path();
            if (part.kind() == Kind.BAR) {
                int[][] bar = WholeGameArt.bossBar(theme, src.w(), src.h(), src.argb());
                if (bar != null) {
                    art.add(new WholeGameArt.Sprite(WholeGameArt.bossBarPath(part.colour(), "background"), src.w(),
                            src.h(), bar[0], null));
                    art.add(new WholeGameArt.Sprite(path, src.w(), src.h(), bar[1], null));
                }
                continue;
            }
            if (part.kind() == Kind.LEGACY) {
                int[] atlas = WholeGameArt.legacyWidgets(menus, hud, src.w(), src.h(), src.argb());
                if (atlas != null) {
                    art.add(new WholeGameArt.Sprite(path, src.w(), src.h(), atlas, null));
                }
                continue;
            }
            if (part.kind() == Kind.CONTAINER) {
                WholeGameArt.Sprite bg = WholeGameArt.containerSprite(theme, path, src.w(), src.h(), src.argb());
                if (bg != null) {
                    art.add(bg);
                }
                continue;
            }
            int[] out = switch (part.kind()) {
                case GROUND -> WholeGameArt.menuGround(theme, path, src.w(), src.h(), src.argb());
                case OVERLAY -> WholeGameArt.overlay(theme, path, src.w(), src.h(), src.argb());
                default -> WholeGameArt.onPanel(theme, path, src.w(), src.h(), src.argb());
            };
            if (out != null) {
                art.add(new WholeGameArt.Sprite(path, src.w(), src.h(), out,
                        WholeGameArt.overlayBorder(path, src.w(), src.h())));
            }
        }
        try {
            write(dir, key, art);
            return key;
        } catch (IOException e) {
            return null;
        }
    }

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

    public static String key(ThemeChoice choice, Theme theme, long sourceHash) {
        return key(choice + "|" + theme.frame().getClass().getName() + "|" + theme.palette(), sourceHash);
    }

    static String key(String looks, long sourceHash) {
        String all = GENERATOR + "|" + looks + "|" + Long.toHexString(sourceHash);
        return Integer.toHexString(all.hashCode()) + Integer.toHexString(all.length());
    }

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
            files.put(path, PngWriter.encode(s.texW(), s.texH(), s.argb()));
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

    public static Palette palette(GameArea area) {
        return area.drawsSprites() ? loaded[area.ordinal()] : area.palette();
    }

    public static boolean blendsContainer(String texture) {
        return smoothContainers && texture.startsWith("minecraft:textures/gui/container/")
                && WholeGameArt.CONTAINERS.contains(texture.substring("minecraft:textures/".length()));
    }

    public static boolean on(GameArea area) {
        return palette(area) != null;
    }

    /**
     * The colour of a label the game writes on a container's panel, {@code original} in its own ink: the game's
     * label grey (#404040) becomes the Inventories theme's text colour, {@code original}'s alpha byte kept. Every
     * other colour (stack counts, enchanting and anvil costs, villager prices) keeps its meaning and stays. Unchanged
     * while the pack draws no Inventories.
     */
    public static int panelText(int original) {
        Palette p = palette(GameArea.INVENTORIES);
        return p == null || (original & 0xFFFFFF) != LABEL_GREY ? original : original & 0xFF000000 | p.text() & 0xFFFFFF;
    }

    public static int tabFill(int original) {
        Palette p = palette(GameArea.PLAYER_LIST);
        if (p == null) {
            return original;
        }
        return original == TAB_GROUND ? 0xE0000000 | p.surface() & 0xFFFFFF : 0xFF000000 | p.well() & 0xFFFFFF;
    }

    public static int tabText(int original, boolean onCell) {
        Palette p = palette(GameArea.PLAYER_LIST);
        if (p == null || (original & 0xFFFFFF) != 0xFFFFFF) {
            return original;
        }
        int ink = onCell ? Shapes.textFor(p, p.text(), p.well()) : Shapes.textFor(p, p.text(), p.surface());
        return original & 0xFF000000 | ink & 0xFFFFFF;
    }

    public static int chatFill(int original, boolean field) {
        Palette p = palette(GameArea.CHAT);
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
            fill = field ? fieldGround(c, alpha) : underWhite(c, alpha);
            slot[0] = key << 32 | fill & 0xFFFFFFFFL;
        }
        return original & 0xFF000000 | fill & 0xFFFFFF;
    }

    static int fieldGround(int well, int alpha) {
        return Shapes.mix(underWhite(well, alpha), 0xFF000000, 0.35F);
    }

    private static final long[] LINE_FILL = {-1};
    private static final long[] FIELD_FILL = {-1};

    static final int LIGHT_WORLD = 0xFFA0A0A0;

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

    public static int buttonText(int original, boolean active) {
        Palette p = palette(GameArea.MENUS);
        if (p == null) {
            return original;
        }
        int ink = active ? Shapes.textFor(p, p.raisedText(), p.raised()) : p.disabledText();
        return original & 0xFF000000 | ink & 0xFFFFFF;
    }

    public static boolean labelShadow(int ink, boolean shadow) {
        if (!shadow) {
            return false;
        }
        Palette p = palette(GameArea.MENUS);
        if (p == null) {
            return Shapes.luminance(ink) > DARK_INK_LUMINANCE;
        }
        int face = (ink & 0xFFFFFF) == (p.disabledText() & 0xFFFFFF) ? p.disabled() : p.raised();
        return Shapes.luminance(ink) > Shapes.luminance(face);
    }

    /** The luminance where a colour contrasts as much with black as with white (WCAG contrast 4.58 each way). */
    private static final double DARK_INK_LUMINANCE = 0.179;
}
