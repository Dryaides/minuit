package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hints a player reads once: "Right click to paint, Shift to pick a colour" the first time paint mode opens, then
 * never again, in this world or any other. Each hint has a key the mod chooses, best prefixed with its id
 * ({@code "mymod:paint_intro"}). In game the seen keys are kept in {@code config/minuit-client.json}, beside the
 * theme choices; a bench keeps them in memory.
 *
 * <pre>{@code
 * if (OnceHints.showOnce("mymod:paint_intro")) {
 *     notice(AlertComponent.Variant.INFO, words.get("mymod.paint_intro"));
 * }
 * }</pre>
 *
 * <p>{@link PanelComponent#noticeOnce} does the same on a panel's notice line.
 */
public final class OnceHints {

    /** Where the seen keys live. */
    @Incubating
    public interface Store {
        /** True once {@link #markSeen} has marked {@code key}. */
        boolean seen(String key);

        /** Keeps {@code key} as seen. */
        void markSeen(String key);
    }

    private static volatile Store store = memory();

    /**
     * Sets where the seen keys live: the client host sets the file store of {@code config/minuit-client.json}, a
     * bench or a test keeps {@link #memory()}. Null puts back a fresh {@link #memory()} store.
     */
    @Incubating
    public static void store(Store store) {
        OnceHints.store = store == null ? memory() : store;
    }

    private OnceHints() {
    }

    /** A store that lives as long as the game session. */
    @Incubating
    public static Store memory() {
        Set<String> seen = java.util.Collections.newSetFromMap(new ConcurrentHashMap<>());
        return new Store() {
            @Override
            public boolean seen(String key) {
                return seen.contains(key);
            }

            @Override
            public void markSeen(String key) {
                seen.add(key);
            }
        };
    }

    /** True until {@link #markSeen} or {@link #showOnce} marks {@code key}. */
    @Incubating
    public static boolean unseen(String key) {
        return !store.seen(key);
    }

    /** Marks {@code key} as seen, for a hint the player closed or one shown by other means. */
    @Incubating
    public static void markSeen(String key) {
        store.markSeen(key);
    }

    /** True the first time it is asked for {@code key}, which it marks as seen; false ever after. */
    @Incubating
    public static boolean showOnce(String key) {
        Store now = store;
        if (now.seen(key)) {
            return false;
        }
        now.markSeen(key);
        return true;
    }
}
