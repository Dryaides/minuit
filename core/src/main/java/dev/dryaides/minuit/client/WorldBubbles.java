package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Bubble;
import dev.dryaides.minuit.BubbleStyle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Speech bubbles over entities, drawn by minuit's own HUD layer at the point of the screen where
 * the speaker's head is: a mod says something over an entity and never wires a layer.
 *
 * <pre>
 *   WorldBubbles.say(entity.getId(), "Sit!");
 * </pre>
 *
 * A new phrase over the same entity replaces its bubbles, whichever mod said it; {@link #stack} instead adds it
 * under the ones already there, as chat lines do. Client only, any thread.
 */
public final class WorldBubbles {

    /** What an entity says: from {@code startMillis}, for {@code lifeTicks}, fading in and out. */
    public record Said(int entityId, String text, int lifeTicks, long startMillis, BubbleStyle style) {
    }

    /** Per entity, oldest first: the last is the bubble by the head, the others stand above it. */
    private static final Map<Integer, List<Said>> SAID = new ConcurrentHashMap<>();
    private static final Map<Integer, List<Said>> STACKS = Collections.unmodifiableMap(SAID);

    private WorldBubbles() {
    }

    /** Over the entity with this network id, as long as it takes to read. */
    public static void say(int entityId, String text) {
        say(entityId, text, Bubble.lifeTicks(text.length(), 0));
    }

    public static void say(int entityId, String text, int lifeTicks) {
        say(entityId, text, lifeTicks, BubbleStyle.CLASSIC);
    }

    public static void say(int entityId, String text, int lifeTicks, BubbleStyle style) {
        SAID.put(entityId, List.of(said(entityId, text, lifeTicks, style)));
    }

    /**
     * A new bubble by the entity's head, the ones it already has moving up over it; each keeps its own life. Past
     * {@code max} bubbles the oldest goes.
     */
    public static void stack(int entityId, String text, int lifeTicks, BubbleStyle style, int max) {
        Said said = said(entityId, text, lifeTicks, style);
        SAID.compute(entityId, (id, old) -> pushed(old == null ? List.of() : old, said, max));
    }

    /** {@code stack} with {@code said} added last and the oldest dropped past {@code max} (at least one stays). */
    static List<Said> pushed(List<Said> stack, Said said, int max) {
        List<Said> next = new ArrayList<>(stack);
        next.add(said);
        int keep = Math.max(1, max);
        return List.copyOf(next.subList(Math.max(0, next.size() - keep), next.size()));
    }

    private static Said said(int entityId, String text, int lifeTicks, BubbleStyle style) {
        return new Said(entityId, text, Math.max(1, lifeTicks), System.currentTimeMillis(), style);
    }

    public static void clear(int entityId) {
        SAID.remove(entityId);
    }

    public static void clearAll() {
        SAID.clear();
    }

    /** Every bubble said and not yet dropped, for the layer that draws them. */
    public static Collection<Said> said() {
        List<Said> all = new ArrayList<>();
        SAID.values().forEach(all::addAll);
        return Collections.unmodifiableList(all);
    }

    /**
     * Every entity's bubbles by network id, oldest first, live: a stack is replaced whenever it changes, never
     * changed in place, so a caller may cache per stack by identity.
     */
    public static Map<Integer, List<Said>> stacks() {
        return STACKS;
    }

    /** The entity's bubbles, oldest first; empty when it says nothing. */
    public static List<Said> stackOf(int entityId) {
        return SAID.getOrDefault(entityId, List.of());
    }

    /** True when no entity says anything. */
    public static boolean quiet() {
        return SAID.isEmpty();
    }

    /** Drops this one bubble, the others over the same entity staying as they are. */
    public static void drop(Said said) {
        SAID.computeIfPresent(said.entityId(), (id, stack) -> {
            List<Said> rest = new ArrayList<>(stack);
            rest.remove(said);
            return rest.isEmpty() ? null : List.copyOf(rest);
        });
    }
}
