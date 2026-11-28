package dev.dryaides.minuit.client;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.SurfaceSink;
import dev.dryaides.minuit.internal.port.WorldView;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The {@link WorldTag}s of every mod, keyed by mod id and id as HUD parts are. minuit draws them on its HUD layer
 * after the speech bubbles (surface tags in the world, after entities) and clears them all on disconnect and level
 * change; a mod clears its own on its own
 * world events. A tag added while no level is live (the title screen) belongs to the next level entered. Tags live
 * on the client; syncing them with a server is the mod's.
 *
 * <p>Add and remove from any thread; the rest runs on the client thread.
 */
@Incubating
public final class WorldTags {

    private static volatile WorldTag[] tags = new WorldTag[0];
    private static volatile Function<String, Theme> themes = Themes::byId;
    static volatile WorldTag aimed;
    private static boolean attackHeld;
    /** Ports that report the use key through {@link #useKey} get one click per press; others click on every call. */
    private static boolean useTracked;
    private static boolean useLatched;
    private static boolean useConsumed;
    private static final double[] POINT = new double[3];
    private static final Map<String, Integer> BUDGETS = new ConcurrentHashMap<>();
    private static volatile boolean inLevel;
    static volatile boolean surfaceHost;

    private WorldTags() {
    }

    /** Adds {@code tag}, replacing one with the same mod and id. */
    @Incubating
    public static synchronized <T extends WorldTag> T add(T tag) {
        removeQuietly(tag.modId, tag.id);
        tag.pending = !inLevel;
        WorldTag[] more = Arrays.copyOf(tags, tags.length + 1);
        more[more.length - 1] = tag;
        tags = more;
        return tag;
    }

    @Incubating
    public static WorldTag get(String modId, String id) {
        for (WorldTag t : tags) {
            if (t.modId.equals(modId) && t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }

    @Incubating
    public static synchronized boolean remove(String modId, String id) {
        return removeQuietly(modId, id);
    }

    /** Removes every tag of this mod. */
    @Incubating
    public static synchronized void clear(String modId) {
        tags = Arrays.stream(tags).filter(t -> !t.modId.equals(modId)).toArray(WorldTag[]::new);
        dropAimedIfGone();
    }

    /** The tag under the crosshair on the last frame, or null. */
    @Incubating
    public static WorldTag aimed() {
        return aimed;
    }

    /**
     * At most the {@code nearest} tags of this mod nearest the camera are drawn and aimable each frame, before the
     * cap of 64 over every mod; 0 or less lifts the limit.
     */
    @Incubating
    public static void budget(String modId, int nearest) {
        if (nearest > 0) {
            BUDGETS.put(modId, nearest);
        } else {
            BUDGETS.remove(modId);
        }
    }

    /** The theme each tag wears, by mod id; {@link Themes#byId} (the player's pick) by default. */
    @Incubating
    public static void themes(Function<String, Theme> source) {
        themes = source == null ? Themes::byId : source;
        for (WorldTag t : tags) {
            t.theme = null;
        }
    }

    private static boolean removeQuietly(String modId, String id) {
        WorldTag[] now = tags;
        for (int i = 0; i < now.length; i++) {
            if (now[i].modId.equals(modId) && now[i].id.equals(id)) {
                WorldTag[] fewer = new WorldTag[now.length - 1];
                System.arraycopy(now, 0, fewer, 0, i);
                System.arraycopy(now, i + 1, fewer, i, fewer.length - i);
                tags = fewer;
                dropAimedIfGone();
                return true;
            }
        }
        return false;
    }

    private static void dropAimedIfGone() {
        WorldTag a = aimed;
        if (a != null && get(a.modId, a.id) != a) {
            aimed = null;
        }
    }

    static WorldTag[] all() {
        return tags;
    }

    static Theme themeFor(String modId) {
        return themes.apply(modId);
    }

    static int budgetOf(String modId) {
        Integer n = BUDGETS.get(modId);
        return n == null ? 0 : n;
    }


    /** True while any tag exists: the world layer must then call {@code BubbleFrame.draw} even with no bubble said. */
    @Internal
    public static boolean any() {
        return tags.length > 0;
    }

    /** Every tag goes; ports without {@link #levelChanged(boolean)} call it on disconnect and level change. */
    @Internal
    public static synchronized void levelChanged() {
        tags = new WorldTag[0];
        aimed = null;
        attackHeld = false;
        useLatched = false;
    }

    /**
     * The client enters a level ({@code Minecraft.setLevel}: join, dimension, respawn into a new level) or leaves
     * one (disconnect). The tags of the level that ends go; tags added while no level was live stay, and belong to
     * the level entered.
     */
    @Internal
    public static synchronized void levelChanged(boolean entering) {
        tags = Arrays.stream(tags).filter(t -> t.pending).toArray(WorldTag[]::new);
        if (entering) {
            for (WorldTag t : tags) {
                t.pending = false;
            }
        }
        inLevel = entering;
        aimed = null;
        attackHeld = false;
        useLatched = false;
    }

    /** Once per client tick, in a world: ages tags, drops expired ones, refreshes each tag's occlusion. */
    @Internal
    public static void tick(WorldView view) {
        if (!view.inWorld()) {
            return;
        }
        WorldTag[] now = tags;
        if (now.length == 0) {
            return;
        }
        CameraPose camera = view.camera(1F);
        for (WorldTag t : now) {
            if (t.life >= 0 && ++t.age >= t.life) {
                remove(t.modId, t.id);
                continue;
            }
            boolean depthTested = t.mode == WorldTag.Mode.SURFACE && surfaceHost;
            if (t.seeThrough || depthTested || !t.anchor.resolve(view, 1F, POINT)) {
                continue;
            }
            double dx = POINT[0] - camera.x();
            double dy = POINT[1] - camera.y();
            double dz = POINT[2] - camera.z();
            if (dx * dx + dy * dy + dz * dz > t.range * t.range) {
                continue;
            }
            t.clear = view.clear(camera.x(), camera.y(), camera.z(), POINT[0], POINT[1], POINT[2]);
        }
    }

    /** One frame, after the bubbles: places, aims and draws the tags. */
    @Internal
    public static void draw(Draw d, WorldView view, float partial) {
        if (tags.length == 0) {
            aimed = null;
            return;
        }
        if (!view.inWorld()) {
            aimed = null;
            return;
        }
        WorldTagFrame.place(view, partial);
        WorldTagFrame.draw(d, view, partial);
    }

    /**
     * True when the world pass has nothing to do this frame: no tag, and no baked texture left to free. The port's
     * world event asks it before building its view, and calls {@link #surfaces} when false. Like {@link #surfaces}, it marks the port as one that draws surface tags
     * in the world, so the first tag is depth tested from its first frame. Render thread only.
     */
    @Incubating
    public static boolean surfacesIdle() {
        surfaceHost = true;
        return tags.length == 0 && !WorldTagFrame.holdsTextures();
    }

    /**
     * One frame of the world pass, from the port's world render event (after entities): places and aims the tags
     * as the HUD pass does, then hands {@code sink} one quad per {@link WorldTag.Mode#SURFACE} tag drawn, its
     * content baked into a texture through the installed image source. Render thread only.
     */
    @Internal
    public static void surfaces(WorldView view, float partial, SurfaceSink sink) {
        surfaceHost = true;
        WorldTagFrame.surfaces(view, partial, sink);
    }

    /**
     * The attack key was pressed. True when the aimed tag consumed it: the port then cancels the game's attack and
     * keeps cancelling {@link #continueAttack} until the key is released.
     */
    @Internal
    public static boolean attack() {
        attackHeld = click(true);
        return attackHeld;
    }

    /** Each tick the attack key is held (block breaking): true while the press that started it was consumed. */
    @Internal
    public static boolean continueAttack(boolean held) {
        if (!held) {
            attackHeld = false;
        }
        return attackHeld;
    }

    /**
     * The use key was pressed, or the game repeats the use of a held key. True when the aimed tag consumed it: the
     * port cancels the game's use. Once the port reports the key through {@link #useKey}, a repeat while the key is
     * still down calls no {@link WorldTag#onClick} and answers as the press did.
     */
    @Internal
    public static boolean use() {
        if (useTracked && useLatched) {
            return useConsumed;
        }
        useConsumed = click(false);
        useLatched = useTracked;
        return useConsumed;
    }

    /** Each client tick, after the game handled its keys: whether the use key is down. */
    @Internal
    public static void useKey(boolean down) {
        useTracked = true;
        if (!down) {
            useLatched = false;
        }
    }

    /**
     * The mouse wheel turned by {@code amount} (positive away from the player). True when the aimed surface tag's
     * content took it at the hit pixel: the port then keeps the hotbar where it is.
     */
    @Internal
    public static boolean scroll(double amount) {
        WorldTag t = aimed;
        BaseComponent c = t == null || !t.flat ? null : t.content;
        return c != null && c.mouseScrolled(t.hoverX + c.x(), t.hoverY + c.y(), amount);
    }

    private static boolean click(boolean attack) {
        WorldTag t = aimed;
        if (t == null) {
            return false;
        }
        BaseComponent c = t.flat ? t.content : null;
        if (c != null) {
            double mx = t.hoverX + c.x();
            double my = t.hoverY + c.y();
            boolean took = c.mouseClicked(mx, my, 0);
            took |= c.mouseReleased(mx, my, 0);
            if (took) {
                return true;
            }
        }
        return t.onClick != null && t.onClick.test(new WorldClick(t, attack));
    }
}
