package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.WorldView;

import java.util.Arrays;
import java.util.function.Function;

/**
 * The {@link WorldTag}s of every mod, keyed by mod id and id as HUD parts are. minuit draws them on its HUD layer
 * after the speech bubbles and clears them all on disconnect and level change; a mod clears its own on its own
 * world events. Tags live on the client; syncing them with a server is the mod's.
 *
 * <p>Add and remove from any thread; the rest runs on the client thread.
 */
@Incubating
public final class WorldTags {

    private static volatile WorldTag[] tags = new WorldTag[0];
    private static volatile Function<String, Theme> themes = Themes::byId;
    static volatile WorldTag aimed;
    private static boolean attackHeld;
    private static final double[] POINT = new double[3];

    private WorldTags() {
    }

    /** Adds {@code tag}, replacing one with the same mod and id. */
    @Incubating
    public static synchronized <T extends WorldTag> T add(T tag) {
        removeQuietly(tag.modId, tag.id);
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

    // Port entry points. The port side calls these; see WorldView for what it supplies.

    /** True while any tag exists: the world layer must then call {@code BubbleFrame.draw} even with no bubble said. */
    @Internal
    public static boolean any() {
        return tags.length > 0;
    }

    /** Every tag goes; the port calls it on disconnect and when the client's level changes (dimension, respawn). */
    @Internal
    public static synchronized void levelChanged() {
        tags = new WorldTag[0];
        aimed = null;
        attackHeld = false;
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
            if (t.seeThrough || !t.anchor.resolve(view, 1F, POINT)) {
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
            levelChanged();
            return;
        }
        WorldTagFrame.place(view, partial);
        WorldTagFrame.draw(d, view, partial);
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

    /** The use key was pressed. True when the aimed tag consumed it: the port cancels the game's use. */
    @Internal
    public static boolean use() {
        return click(false);
    }

    private static boolean click(boolean attack) {
        WorldTag t = aimed;
        return t != null && t.onClick != null && t.onClick.test(new WorldClick(t, attack));
    }
}
