package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.ItemLookup;
import dev.dryaides.minuit.ItemTipRules;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.Tip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The rules behind {@link ItemTipRules} and the pick for one stack. A port asks {@link #pick} from its tooltip hook,
 * with its own "is this stack in tag T" test when the item id is not enough (1.12.2 ore names depend on the damage).
 */
@Internal
public final class ItemTipTable {

    /** The rules the game's ports read. */
    public static final ItemTipTable GAME = new ItemTipTable(GameLog::info, GameLog::info);

    /** Order among rules of equal priority: an item rule before a tag rule before a test. */
    public enum Kind {
        ITEM,
        TAG,
        WHEN
    }

    /** The tips for one stack: {@code replace} null leaves the game's lines; {@code append} goes under them. */
    public record Pick(Tip replace, List<Tip> append) {

        public static final Pick NONE = new Pick(null, List.of());

        public boolean none() {
            return this.replace == null && this.append.isEmpty();
        }

        /** One tip for a port that draws the whole box itself: the winner or the game's lines, the appends under. */
        public Tip whole(ItemView view) {
            return (this.replace != null ? this.replace : Tip.item(view)).under(this.append);
        }
    }

    private final List<Rule> rules = new CopyOnWriteArrayList<>();
    private final Set<String> warned = Collections.synchronizedSet(new HashSet<>());
    private final Consumer<String> log;
    private final Consumer<String> hover;
    private long next;
    private volatile String lastSeen;

    public ItemTipTable(Consumer<String> log) {
        this(log, null);
    }

    /** {@code hover}, when set, gets one line each time the stack asked about changes and a rule acts on it. */
    public ItemTipTable(Consumer<String> log, Consumer<String> hover) {
        this.log = log;
        this.hover = hover;
    }

    public ItemTipRules.Handle add(Kind kind, String key, Predicate<ItemView> test, Function<ItemView, Tip> tip,
                                   ItemTipRules.Mode mode, String owner) {
        if (tip == null || mode == null || (kind == Kind.WHEN ? test == null : key == null)) {
            throw new IllegalArgumentException("item tip rule needs its key or test, a tip function and a mode");
        }
        Rule rule;
        synchronized (this) {
            rule = new Rule(this, kind, key, test, tip, mode, owner, this.next++);
        }
        this.rules.add(rule);
        return rule;
    }

    public boolean isEmpty() {
        return this.rules.isEmpty();
    }

    /** As {@link #pick(ItemView, BiPredicate)}, tags read from the game's item registry. */
    public Pick pick(ItemView view) {
        return pick(view, (v, tag) -> ItemLookup.game().tagged(v.id(), tag));
    }

    public Pick pick(ItemView view, BiPredicate<ItemView, String> tagged) {
        if (view == null || view.id() == null || this.rules.isEmpty()) {
            return Pick.NONE;
        }
        List<Rule> replace = new ArrayList<>();
        List<Rule> append = new ArrayList<>();
        for (Rule r : this.rules) {
            if (r.matches(view, tagged)) {
                (r.mode == ItemTipRules.Mode.REPLACE ? replace : append).add(r);
            }
        }
        if (replace.isEmpty() && append.isEmpty()) {
            this.lastSeen = view.id();
            return Pick.NONE;
        }
        replace.sort(Rule::compareTo);
        append.sort(Rule::compareTo);
        Tip won = null;
        for (int i = 0; i < replace.size() && won == null; i++) {
            Rule r = replace.get(i);
            won = r.tip.apply(view);
            if (won != null && i + 1 < replace.size()) {
                warnTie(r, replace.get(i + 1), view);
            }
        }
        List<Tip> under = new ArrayList<>();
        for (Rule r : append) {
            Tip t = r.tip.apply(view);
            if (t != null) {
                under.add(t);
            }
        }
        Pick pick = new Pick(won, List.copyOf(under));
        if (this.hover != null && !view.id().equals(this.lastSeen)) {
            this.lastSeen = view.id();
            if (!pick.none()) {
                this.hover.accept("minuit: item tip " + (won != null ? "replace" : "append") + " " + view.id());
            }
        }
        return pick;
    }

    private void warnTie(Rule a, Rule b, ItemView view) {
        if (a.priority != b.priority || a.kind != b.kind || a.owner.equals(b.owner)) {
            return;
        }
        if (this.warned.add(a.order + "/" + b.order)) {
            this.log.accept("[minuit] Item tip rules of " + a.owner + " and " + b.owner + " both claim " + view.id()
                    + " at priority " + a.priority + "; the first registered, " + a.owner + ", wins.");
        }
    }

    private static final class Rule implements ItemTipRules.Handle, Comparable<Rule> {
        final ItemTipTable table;
        final Kind kind;
        final String key;
        final Predicate<ItemView> test;
        final Function<ItemView, Tip> tip;
        final ItemTipRules.Mode mode;
        final String owner;
        final long order;
        volatile int priority;

        Rule(ItemTipTable table, Kind kind, String key, Predicate<ItemView> test, Function<ItemView, Tip> tip,
             ItemTipRules.Mode mode, String owner, long order) {
            this.table = table;
            this.kind = kind;
            this.key = key;
            this.test = test;
            this.tip = tip;
            this.mode = mode;
            this.owner = owner == null ? "?" : owner;
            this.order = order;
        }

        boolean matches(ItemView view, BiPredicate<ItemView, String> tagged) {
            switch (this.kind) {
                case ITEM:
                    // 1.12.2 ids carry the damage as id@meta; a rule on the bare id takes every damage
                    return this.key.equals(view.id()) || view.id().startsWith(this.key + "@");
                case TAG:
                    return tagged != null && tagged.test(view, this.key);
                default:
                    return this.test.test(view);
            }
        }

        @Override
        public int compareTo(Rule o) {
            if (this.priority != o.priority) {
                return Integer.compare(o.priority, this.priority);
            }
            if (this.kind != o.kind) {
                return this.kind.compareTo(o.kind);
            }
            return Long.compare(this.order, o.order);
        }

        @Override
        public ItemTipRules.Handle priority(int priority) {
            this.priority = priority;
            return this;
        }

        @Override
        public void remove() {
            this.table.rules.remove(this);
        }
    }
}
