package dev.dryaides.minuit.client;

import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Theme;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

/**
 * A minuit component pinned to a place in the world, facing the camera, drawn on minuit's HUD layer at the
 * projected point of its {@link WorldAnchor}: the player's theme, the GUI font, a constant size on screen by
 * default. The tag under the crosshair is {@link WorldTags#aimed() aimed}: its content gets the crosshair as its
 * mouse point (hover frames and tooltips work), its {@link #hint} shows, and the attack and use keys go to
 * {@link #onClick} before the game.
 *
 * <pre>{@code
 * WorldTags.add(new WorldTag("mymod", "door", WorldAnchor.face(x, y, z, WorldAnchor.Face.NORTH), badge)
 *     .range(6).hint("Open").onClick(click -> click.use() && Doors.open(x, y, z)));
 * }</pre>
 *
 * Setters return this. Hidden behind blocks unless {@link #seeThrough}.
 *
 * <p>{@link Mode#SURFACE} lays the tag flat on its anchor's block face instead, sized in blocks and depth tested
 * like the face: content drawn into a texture on the face, text only in the {@link #hint} label of the aimed tag.
 */
@Incubating
public class WorldTag {

    /**
     * How the tag is drawn. {@code FACING}: a billboard on minuit's HUD layer, a constant size on screen.
     * {@code SURFACE}: flat on a block face ({@link WorldAnchor#face} anchors only), {@link #worldWidth} blocks
     * wide, hidden by what stands in front of it; on ports without a world pass (1.12.2, 1.16.5 to 1.19.2) it
     * is drawn as {@code FACING}.
     */
    @Incubating
    public enum Mode { FACING, SURFACE }

    private static final AtomicInteger SERIALS = new AtomicInteger();

    /** Free content in a {@code w} x {@code h} box at (0, 0). */
    @Incubating
    @FunctionalInterface
    public interface Painter {
        void paint(Draw d, Theme theme, Box box, boolean aimed);
    }

    public final String modId;
    public final String id;

    volatile WorldAnchor anchor;
    volatile BaseComponent content;
    final Painter painter;
    final Box painterBox;
    double range = 8;
    double fade = 1;
    double horizontalRange;
    boolean seeThrough;
    boolean backFace;
    float size = 1F;
    double worldWidth;
    int life = -1;
    Predicate<WorldClick> onClick;
    String hint;
    volatile Mode mode = Mode.FACING;
    boolean backing = true;
    boolean hideWhileSneaking;
    final int serial = SERIALS.incrementAndGet();

    int age;
    volatile boolean clear = true;
    Theme theme;
    double distance;
    float screenX;
    float screenY;
    float scale;
    float alpha;
    /** Added while no level was live: kept by the next level entered. */
    volatile boolean pending;
    /** Drawn flat on its face this frame. */
    boolean flat;
    int hoverX;
    int hoverY;
    int[] tile;
    String tileTexture;

    @Incubating
    public WorldTag(String modId, String id, WorldAnchor anchor, BaseComponent content) {
        this.modId = modId;
        this.id = id;
        this.anchor = anchor;
        this.content = content;
        this.painter = null;
        this.painterBox = null;
    }

    @Incubating
    public WorldTag(String modId, String id, WorldAnchor anchor, int w, int h, Painter painter) {
        this.modId = modId;
        this.id = id;
        this.anchor = anchor;
        this.content = null;
        this.painter = painter;
        this.painterBox = new Box(id, 0, 0, w, h);
    }

    /** Moves the tag; a {@link Mode#SURFACE} tag takes face anchors only. */
    @Incubating
    public WorldTag anchor(WorldAnchor anchor) {
        if (this.mode == Mode.SURFACE) {
            requireFace(anchor);
        }
        this.anchor = anchor;
        return this;
    }

    @Incubating
    public WorldAnchor anchor() {
        return this.anchor;
    }

    /** Swaps the component; component tags only. */
    @Incubating
    public WorldTag content(BaseComponent content) {
        if (this.painter != null) {
            throw new IllegalStateException("painter tag");
        }
        this.content = content;
        return this;
    }

    /** Null for a painter tag. */
    @Incubating
    public BaseComponent content() {
        return this.content;
    }

    /** Hidden past this many blocks from the camera; 8 by default. */
    @Incubating
    public WorldTag range(double blocks) {
        this.range = blocks;
        return this;
    }

    /**
     * Also hidden past this many blocks from the camera across the ground (x and z only), whatever the height
     * difference; 0, the default, for no such test. Tests the same anchor point as {@link #range}, with no fade.
     */
    @Incubating
    public WorldTag horizontalRange(double blocks) {
        this.horizontalRange = Math.max(0, blocks);
        return this;
    }

    /** Fades out over the last {@code blocks} of the range; 1 by default, 0 for a hard edge. */
    @Incubating
    public WorldTag fade(double blocks) {
        this.fade = Math.max(0, blocks);
        return this;
    }

    /** Drawn through blocks too; off by default. */
    @Incubating
    public WorldTag seeThrough(boolean on) {
        this.seeThrough = on;
        return this;
    }

    /** A face tag stays drawn when the eye is behind its face; off by default. */
    @Incubating
    public WorldTag backFace(boolean on) {
        this.backFace = on;
        return this;
    }

    /** A constant size on screen, as a multiple of the GUI scale; 1 by default. Clears {@link #worldWidth}. */
    @Incubating
    public WorldTag size(float guiScale) {
        this.size = guiScale;
        this.worldWidth = 0;
        return this;
    }

    /**
     * As wide as {@code blocks} in the world, so it shrinks with distance like an object, never under half the GUI
     * size. A {@link Mode#SURFACE} tag is this wide on its face; with none set it takes one tag pixel per block
     * texel (16 per block). The height follows the content's aspect.
     */
    @Incubating
    public WorldTag worldWidth(double blocks) {
        this.worldWidth = blocks;
        return this;
    }

    /** Removed after this many client ticks; forever by default. */
    @Incubating
    public WorldTag life(int ticks) {
        this.life = ticks;
        this.age = 0;
        return this;
    }

    /** Gets the attack and use keys while aimed; returning true consumes the key, so the game does not act on it. */
    @Incubating
    public WorldTag onClick(Predicate<WorldClick> handler) {
        this.onClick = handler;
        return this;
    }

    /**
     * One line under the tag while it is aimed; null for none. On a {@link Mode#SURFACE} tag it is the tag's only
     * text, on a theme plate under the tile, one line per {@code \n}.
     */
    @Incubating
    public WorldTag hint(String line) {
        this.hint = line;
        return this;
    }

    /** {@link Mode#FACING} by default; {@link Mode#SURFACE} needs a face anchor. */
    @Incubating
    public WorldTag mode(Mode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("null mode");
        }
        if (mode == Mode.SURFACE) {
            requireFace(this.anchor);
        }
        this.mode = mode;
        return this;
    }

    @Incubating
    public Mode mode() {
        return this.mode;
    }

    /**
     * A {@link Mode#SURFACE} tag draws the theme's raised face (its button look) under its content, lit while
     * aimed; on by default, off for content that draws its own tile.
     */
    @Incubating
    public WorldTag backing(boolean on) {
        this.backing = on;
        return this;
    }

    /** Neither drawn nor aimed while the player sneaks; off by default. */
    @Incubating
    public WorldTag hideWhileSneaking(boolean on) {
        this.hideWhileSneaking = on;
        return this;
    }

    private static void requireFace(WorldAnchor anchor) {
        if (anchor == null || anchor.kind != WorldAnchor.Kind.FACE) {
            throw new IllegalArgumentException("a SURFACE tag needs a face anchor");
        }
    }

    int width() {
        return this.painter != null ? this.painterBox.w() : this.content.w;
    }

    int height() {
        return this.painter != null ? this.painterBox.h() : this.content.h;
    }
}
