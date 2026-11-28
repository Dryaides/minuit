package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.internal.ItemTipTable;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Minuit tips on any item's tooltip, declared once on the client: by item id, by item tag (an ore dictionary name on
 * 1.12.2), or by a test on the stack. The function gets the hovered stack as an {@link ItemView} and may return null,
 * which leaves the stack to the next rule, then to the game.
 *
 * <p>When several {@link Mode#REPLACE} rules match one stack, the highest {@link Handle#priority} wins, then an item
 * rule over a tag rule over a test, then the first registered. {@link Mode#APPEND} rules all apply, in that order,
 * under the winner or under the game's lines.
 *
 * <p>The rule acts when the tooltip is drawn, never on the item's tooltip lines, so text search keeps reading the
 * game's lines. Tooltips a mod draws with its own code, and on Fabric those drawn without their stack, are not
 * reached.
 */
@Incubating
public final class ItemTipRules {

    /** What a rule's tip does to the game's tooltip. */
    public enum Mode {
        /** Minuit's tip instead of the game's. */
        REPLACE,
        /** Minuit's tip under the game's lines. */
        APPEND
    }

    /** One declared rule. */
    public interface Handle {

        /** Ranks this rule against others matching the same stack, higher first; 0 by default. */
        Handle priority(int priority);

        /** Drops the rule, for a mod that rebuilds its rules on reload. */
        void remove();
    }

    private ItemTipRules() {
    }

    /** A {@link Mode#REPLACE} tip on the item {@code id} ({@code namespace:path}). */
    public static Handle item(String id, Function<ItemView, Tip> tip) {
        return item(id, tip, Mode.REPLACE);
    }

    public static Handle item(String id, Function<ItemView, Tip> tip, Mode mode) {
        return ItemTipTable.GAME.add(ItemTipTable.Kind.ITEM, id, null, tip, mode, caller());
    }

    /** A {@link Mode#REPLACE} tip on every item in tag {@code tag} ({@code namespace:path}; 1.12.2: an ore name). */
    public static Handle tag(String tag, Function<ItemView, Tip> tip) {
        return tag(tag, tip, Mode.REPLACE);
    }

    public static Handle tag(String tag, Function<ItemView, Tip> tip, Mode mode) {
        return ItemTipTable.GAME.add(ItemTipTable.Kind.TAG, tag, null, tip, mode, caller());
    }

    /** A {@link Mode#REPLACE} tip on every stack {@code test} accepts. */
    public static Handle when(Predicate<ItemView> test, Function<ItemView, Tip> tip) {
        return when(test, tip, Mode.REPLACE);
    }

    public static Handle when(Predicate<ItemView> test, Function<ItemView, Tip> tip, Mode mode) {
        return ItemTipTable.GAME.add(ItemTipTable.Kind.WHEN, null, test, tip, mode, caller());
    }

    private static String caller() {
        StackTraceElement[] trace = new Throwable().getStackTrace();
        for (StackTraceElement e : trace) {
            if (!e.getClassName().equals(ItemTipRules.class.getName())) {
                return e.getClassName();
            }
        }
        return "?";
    }
}
