package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.internal.ItemTipTable;
import dev.dryaides.minuit.internal.ItemTipTable.Kind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemTipRulesTest {

    private static final ItemView RUBY = ItemView.of("mymod:ruby");
    private static final BiPredicate<ItemView, String> GEMS = (v, tag) -> tag.equals("c:gems")
            && v.id().equals("mymod:ruby");

    private static final Tip BY_TEST = Tip.of("test");
    private static final Tip BY_TAG = Tip.of("tag");
    private static final Tip BY_ITEM = Tip.of("item");
    private static final Tip RANKED = Tip.of("ranked");

    /** Same priority: item over tag over test, whatever the registration order; a higher priority beats the kind. */
    @Test
    void priorityThenKindThenOrder() {
        List<String> log = new ArrayList<>();
        ItemTipTable t = new ItemTipTable(log::add);
        t.add(Kind.WHEN, null, v -> v.id().startsWith("mymod:"), v -> BY_TEST, ItemTipRules.Mode.REPLACE, "a");
        t.add(Kind.TAG, "c:gems", null, v -> BY_TAG, ItemTipRules.Mode.REPLACE, "b");
        ItemTipRules.Handle item = t.add(Kind.ITEM, "mymod:ruby", null, v -> BY_ITEM, ItemTipRules.Mode.REPLACE, "c");
        assertSame(BY_ITEM, t.pick(RUBY, GEMS).replace());

        t.add(Kind.WHEN, null, v -> true, v -> RANKED, ItemTipRules.Mode.REPLACE, "d").priority(10);
        assertSame(RANKED, t.pick(RUBY, GEMS).replace());

        item.remove();
        assertSame(RANKED, t.pick(RUBY, GEMS).replace());
        assertTrue(log.isEmpty());

        // Two item rules from two mods at equal priority: the first registered wins, one warning names both.
        t.add(Kind.ITEM, "mymod:emerald", null, v -> BY_ITEM, ItemTipRules.Mode.REPLACE, "modE").priority(20);
        t.add(Kind.ITEM, "mymod:emerald", null, v -> BY_TAG, ItemTipRules.Mode.REPLACE, "modF").priority(20);
        assertSame(BY_ITEM, t.pick(ItemView.of("mymod:emerald"), GEMS).replace());
        t.pick(ItemView.of("mymod:emerald"), GEMS);
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("modE") && log.get(0).contains("modF"));
    }

    /** A rule returning null hands the stack to the next one, then to the game; APPEND rules stack under the winner. */
    @Test
    void nullFallsThroughAndAppendStacks() {
        ItemTipTable t = new ItemTipTable(s -> { });
        t.add(Kind.ITEM, "mymod:ruby", null, v -> null, ItemTipRules.Mode.REPLACE, "a");
        t.add(Kind.TAG, "c:gems", null, v -> BY_TAG, ItemTipRules.Mode.REPLACE, "b");
        t.add(Kind.ITEM, "mymod:ruby", null, v -> BY_ITEM, ItemTipRules.Mode.APPEND, "c");
        t.add(Kind.WHEN, null, v -> true, v -> BY_TEST, ItemTipRules.Mode.APPEND, "d");

        ItemTipTable.Pick ruby = t.pick(RUBY, GEMS);
        assertSame(BY_TAG, ruby.replace());
        assertEquals(List.of(BY_ITEM, BY_TEST), ruby.append());

        ItemTipTable.Pick stone = t.pick(ItemView.of("minecraft:stone"), GEMS);
        assertNull(stone.replace());
        assertEquals(List.of(BY_TEST), stone.append());
    }
}
