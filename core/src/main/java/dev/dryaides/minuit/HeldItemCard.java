package dev.dryaides.minuit;

import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.internal.HeldCardLines;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ItemTips;
import dev.dryaides.minuit.internal.ItemTipTable;
import dev.dryaides.minuit.internal.Redraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A small card over the hotbar for the item the player just took in hand, in place of the game's name line: the
 * name in its rarity colour, then a few of the item's tooltip lines ({@link #MAX_LINES} at most; what the item
 * does first, long lore cut). It shows when the held item changes, stays the game's 2 seconds, then fades.
 *
 * <p>Off by default, since it changes what the player sees. A mod turns it on for its players with {@link #turnOn};
 * the player's own choice ({@code MinuitClient.heldItemCard(true or false)}) wins over any mod. A mod with its own
 * held-item display turns it off for everyone with {@link #turnOff}. Off, the game draws its own name line,
 * untouched. A mod gives the card of its own items with {@link #item} or {@link #when}; else the item's declared
 * tip ({@link ItemTipRules}) is used, in its short form and capped, else the game's lines.
 *
 * <p>Three options shape every card: {@link #showDurability} (on), {@link #showIcon} (off) and {@link #showAppends}
 * (on); {@link #card} says how they share the {@link #MAX_LINES} cap.
 *
 * <pre>{@code
 * HeldItemCard.item("mymod:wand", view -> Tip.card().line("Wand").line(Span.of("Charges: 3", Palette.Role.GOOD)).build());
 * HeldItemCard.turnOff("mymod"); // the mod draws its own
 * }</pre>
 *
 * <p>The card wears the theme's tip frame when the player draws tooltips in the theme ({@link ItemTips#THEMED}),
 * else the game's tooltip box. It sits above the hotbar, the bars over it and the action bar row; the hidden HUD
 * (F1) hides it.
 */
@Incubating
public final class HeldItemCard {

    /** Lines on the card at most, the name included. */
    public static final int MAX_LINES = 6;

    /** Lines kept for appends ({@link #showAppends}) before the item's own lines take the rest. */
    public static final int APPEND_ROOM = 2;
    /** The card's text width before a line wraps. */
    public static final int WIDTH = 160;
    /** Where the game draws the action bar text, above the screen's bottom: the card stays over it. */
    static final int ACTION_BAR_TOP = 68;

    private static final ItemTipTable CARDS = new ItemTipTable(dev.dryaides.minuit.internal.GameLog::info);
    private static final Set<String> OFF_BY = ConcurrentHashMap.newKeySet();
    private static final Set<String> ON_BY = ConcurrentHashMap.newKeySet();
    private static final HeldCardClock CLOCK = new HeldCardClock();

    private static Part part;
    private static Object lastStack;
    private static ItemView pending;
    private static boolean changed;
    private static String key;
    private static volatile boolean durability = true;
    private static volatile boolean icon;
    private static volatile boolean appends = true;

    private HeldItemCard() {
    }

    /**
     * True while the card replaces the game's name line: no mod turned it off, and the player chose it, or chose
     * nothing and a mod turned it on.
     */
    public static boolean on() {
        if (!OFF_BY.isEmpty()) {
            return false;
        }
        Boolean player = MinuitClient.heldItemCard();
        return player != null ? player : !ON_BY.isEmpty();
    }

    /** Turns the card off for everyone while {@code modId} wants its own held-item display. */
    public static void turnOff(String modId) {
        OFF_BY.add(modId);
        ON_BY.remove(modId);
        CLOCK.hide();
    }

    /**
     * Turns the card on for the players of {@code modId} who have not chosen; a player's own choice wins. Also takes
     * back this mod's {@link #turnOff}, the card staying off while another mod keeps it off.
     */
    public static void turnOn(String modId) {
        OFF_BY.remove(modId);
        ON_BY.add(modId);
    }

    /** The card for the item {@code id}, over its declared tip and the game's lines; capped as the rest. */
    public static ItemTipRules.Handle item(String id, Function<ItemView, Tip> card) {
        return CARDS.add(ItemTipTable.Kind.ITEM, id, null, card, ItemTipRules.Mode.REPLACE, caller());
    }

    /** The card for every stack {@code test} accepts. */
    public static ItemTipRules.Handle when(Predicate<ItemView> test, Function<ItemView, Tip> card) {
        return CARDS.add(ItemTipTable.Kind.WHEN, null, test, card, ItemTipRules.Mode.REPLACE, caller());
    }

    /**
     * The loader side, each HUD frame before minuit's HUD draws: the stack in the main hand, null when empty.
     * {@code view} is called only when the stack is another object than last frame's.
     */
    @Internal
    public static <S> void held(S stack, Function<S, ItemView> view) {
        if (!on()) {
            return;
        }
        if (part == null) {
            part = HudLayer.main().add(new Part());
        }
        if (stack == lastStack) {
            return;
        }
        lastStack = stack;
        if (stack == null) {
            pending = null;
            changed = false;
            key = null;
            return;
        }
        pending = view.apply(stack);
        changed = true;
    }

    /**
     * {@link #held(Object, Function)} for a game stack that is never null and may be empty; returns
     * {@link #replacesGameLine()} so the loader side hides the game's name in the same statement.
     */
    @Internal
    public static <S> boolean held(S stack, Predicate<S> empty, Function<S, ItemView> view) {
        held(empty.test(stack) ? null : stack, view);
        return replacesGameLine();
    }

    /** True when the loader side should keep the game's name line from drawing on this frame. */
    @Internal
    public static boolean replacesGameLine() {
        return part != null && on();
    }

    /**
     * Whether the card adds a durability line, {@code current / max} in the theme's good, warn or bad ink by wear,
     * for an item that takes damage when its own lines show none. On by default.
     */
    public static void showDurability(boolean show) {
        durability = show;
    }

    /** Whether the card shows the item's icon beside its name. Off by default: the hotbar shows it just below. */
    public static void showIcon(boolean show) {
        icon = show;
    }

    /**
     * Whether the card shows the lines mods append to the item's tip ({@link ItemTipRules} APPEND), under its own.
     * On by default.
     */
    public static void showAppends(boolean show) {
        appends = show;
    }

    /**
     * The card's tip for {@code item}: a mod's card, else its declared tip, else the game's lines picked by
     * {@link HeldCardLines}; then the options' durability line, icon and appended lines; null when there is nothing
     * to show.
     */
    static Tip tip(Draw d, ItemView item) {
        ItemTipTable.Pick own = CARDS.pick(item);
        ItemTipTable.Pick game = ItemTipTable.GAME.pick(item);
        Tip declared = own.replace() != null ? own.replace() : game.replace();
        List<Tip> more = own.replace() != null ? List.of() : game.append();
        return card(declared, declared != null ? null : d.itemTip(item), item, ItemLookup.game().wear(item), more);
    }

    /** A declared tip as the card shows it, with the options' defaults and no stack behind it. */
    @Internal
    public static Tip compact(Tip declared) {
        return card(declared, null, null, null, List.of());
    }

    /** The card for the game's tooltip lines of {@code itemId}, picked by {@link HeldCardLines}; null for none. */
    @Internal
    public static Tip fromLines(List<List<Span>> game, String itemId) {
        return card(null, game, ItemView.of(itemId), null, List.of());
    }

    /**
     * The card, at most {@link #MAX_LINES} lines tall with its name or title. The name and the durability line
     * always stay; the item's own lines (a declared tip's short form, else the game's picked by {@link HeldCardLines})
     * take the room left after up to {@link #APPEND_ROOM} lines are kept for appends; the appends then fill what the
     * item's own lines left, cut with "..." when they do not fit. Every option on and a full tip: name, two of the
     * item's own lines, durability, two appended lines.
     *
     * @param declared null for the game's lines
     * @param game     the game's tooltip lines when {@code declared} is null
     * @param item     the stack, for the icon and the game's id; null for none
     * @param wear     the stack's wear; null when it takes no damage or none is known
     * @param more     the tips mods append to the item's tip
     */
    @Internal
    public static Tip card(Tip declared, List<List<Span>> game, ItemView item, ItemLookup.Wear wear, List<Tip> more) {
        Tip base = declared != null ? declared.form(false) : null;
        List<Tip.Part> own = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        if (base != null) {
            for (Tip.Part part : base.parts()) {
                if (!(part instanceof Tip.Hint)) {
                    own.add(part);
                    seen.add(plain(part));
                }
            }
        } else if (game != null) {
            for (List<Span> line : game) {
                seen.add(plain(new Tip.Line(line, false)));
            }
        }
        Tip.Part dura = durability ? durabilityLine(wear, seen) : null;
        List<Tip.Part> extra = new ArrayList<>();
        if (appends && more != null) {
            for (Tip tip : more) {
                if (tip.title() != null) {
                    extra.add(new Tip.Text(tip.title(), true));
                }
                for (Tip.Part part : tip.parts()) {
                    if (!(part instanceof Tip.Hint)) {
                        extra.add(part);
                    }
                }
            }
        }
        int body = Math.max(1, MAX_LINES - 1 - (dura != null ? 1 : 0) - Math.min(extra.size(), APPEND_ROOM));
        List<Tip.Part> parts = new ArrayList<>();
        int name;
        Tip head;
        if (base != null) {
            name = base.title() != null ? 1 : 0;
            parts.addAll(base.withBody(base.icon(), own).firstParts(body + 1 - name, more()).parts());
            IconArt picture = base.icon() != null || !icon || item == null ? base.icon() : item;
            head = base.withBody(picture, List.of());
        } else {
            HeldCardLines.Picked picked = HeldCardLines.pick(game, item == null ? "" : item.id(), 1 + body);
            if (picked.lines().isEmpty()) {
                return null;
            }
            for (int i = 0; i < picked.lines().size(); i++) {
                List<Span> line = picked.lines().get(i);
                if (i == 0 && icon && item != null) {
                    List<Span> named = new ArrayList<>(line.size() + 1);
                    named.add(Span.icon(item));
                    named.addAll(line);
                    line = named;
                }
                parts.add(new Tip.Line(List.copyOf(line), true));
            }
            name = 0;
            head = Tip.card().center().width(WIDTH).build();
        }
        if (dura != null) {
            parts.add(dura);
        }
        int room = MAX_LINES - name - parts.size();
        if (extra.size() > room) {
            extra = new ArrayList<>(extra.subList(0, Math.max(0, room)));
            if (!extra.isEmpty()) {
                extra.set(extra.size() - 1, more());
            }
        }
        parts.addAll(extra);
        return head.withBody(head.icon(), parts);
    }

    /** The durability line for {@code wear}; null when there is no wear or a line already reads its numbers. */
    static Tip.Part durabilityLine(ItemLookup.Wear wear, List<String> lines) {
        if (wear == null || wear.max() <= 0) {
            return null;
        }
        int left = Math.max(0, wear.max() - wear.damage());
        String numbers = left + " / " + wear.max();
        for (String line : lines) {
            if (line.contains(numbers)) {
                return null;
            }
        }
        float share = left / (float) wear.max();
        Palette.Role ink = share > 0.5F ? Palette.Role.GOOD : share > 0.2F ? Palette.Role.WARN : Palette.Role.BAD;
        String label = BaseComponent.text(null, dev.dryaides.minuit.internal.port.Platform.words(),
            "minuit.held_item_card.durability", "Durability:");
        return new Tip.Line(List.of(Span.of(label + " ", Palette.Role.TEXT_SOFT), Span.of(numbers, ink)), true);
    }

    private static String plain(Tip.Part part) {
        StringBuilder b = new StringBuilder();
        if (part instanceof Tip.Text t) {
            b.append(t.text());
        } else if (part instanceof Tip.Line l) {
            for (Span s : l.spans()) {
                if (s.text() != null) {
                    b.append(s.text());
                }
            }
        } else if (part instanceof Tip.Row r) {
            if (r.left() != null && r.left().text() != null) {
                b.append(r.left().text());
            }
            for (Span s : r.right()) {
                if (s.text() != null) {
                    b.append(s.text());
                }
            }
        }
        return b.toString();
    }

    private static Tip.Part more() {
        return new Tip.Line(List.of(Span.of("...", Palette.Role.TEXT_SOFT)), true);
    }

    private static String caller() {
        for (StackTraceElement e : new Throwable().getStackTrace()) {
            if (!e.getClassName().equals(HeldItemCard.class.getName())) {
                return e.getClassName();
            }
        }
        return "?";
    }

    /** The card on {@link HudLayer#main()}, added by the first {@link #held} call while on. */
    static final class Part extends HudPart {

        private TipLayout layout;
        private Tip tip;
        private boolean themed;

        Part() {
            super("minuit", "held_item_card", HudAnchor.BOTTOM_CENTER, 0, 0);
            at(HudAnchor.BOTTOM_CENTER, 0, -(ACTION_BAR_TOP + HudLayer.GAP - HudAnchor.MARGIN));
            showIn(HudMode.FULL, HudMode.MINIMAL, HudMode.IMMERSIVE);
            this.slides = false;
            visibleWhen(this::wanted);
        }

        private boolean wanted() {
            if (!on()) {
                return false;
            }
            if (changed) {
                return true;
            }
            long now = Redraw.quietClock();
            CLOCK.offer(HeldItemCard.key, now);
            return CLOCK.alive(now, BaseComponent.reducedMotion());
        }

        @Override
        protected void update(Draw d, float partial) {
            long now = Redraw.quietClock();
            if (changed) {
                changed = false;
                ItemView item = pending;
                this.tip = item == null ? null : tip(d, item);
                HeldItemCard.key = this.tip == null ? null : item.id() + "\n" + this.tip.hashCode();
                this.layout = null;
                CLOCK.offer(HeldItemCard.key, now);
                if (CLOCK.alive(now, BaseComponent.reducedMotion())) {
                    wake();
                }
            }
            this.themed = HostState.itemTips() == ItemTips.THEMED;
            if (this.tip != null && (this.layout == null || fontChanged())) {
                this.layout = TipLayout.of(d, this.tip, this.themed ? this.theme : null);
            }
            if (this.layout != null) {
                size(this.layout.w + 2 * ItemTipLook.PAD, this.layout.h + 2 * ItemTipLook.PAD);
            }
        }

        @Override
        protected void draw(Draw d, Theme theme, int x, int y, float partial) {
            float alpha = CLOCK.alpha(Redraw.quietClock(), BaseComponent.reducedMotion());
            if (this.tip == null || alpha <= 0F) {
                return;
            }
            Theme wear = this.themed ? theme : null;
            if (this.layout == null || !this.layout.matches(this.tip, wear, d.pixelScale())) {
                this.layout = TipLayout.of(d, this.tip, wear);
                size(this.layout.w + 2 * ItemTipLook.PAD, this.layout.h + 2 * ItemTipLook.PAD);
            }
            d.pushAlpha(alpha);
            this.layout.draw(d, x, y);
            d.popAlpha();
            Redraw.ask();
        }
    }
}
