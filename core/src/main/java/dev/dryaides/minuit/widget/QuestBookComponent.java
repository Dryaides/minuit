package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.theme.Palette;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * A quest book in two panes. Left: status tabs (Active, Done, Failed), a search field and the quests folded by
 * category, each row with its {@link Quest#tag} on the right and the tracked quest marked. Right: the chosen quest,
 * its title over an ornament rule, a step pager when it has several steps, the giver, the lore, the goals of the
 * step with their counters and the current goal's hint, a track button and the reward strip.
 *
 * <pre>{@code
 * QuestBookComponent book = add(new QuestBookComponent(at(new Box("quests", 8, 8, 300, 180)), myQuests)
 *         .onTrack(q -> MyQuests.track(q)));
 * // after the quest state changed:
 * book.refresh();
 * }</pre>
 *
 * <p>The book keeps the {@link Quest} objects it was given; the mod changes them and calls {@link #refresh}. The
 * search matches the title or the category, ignoring case: a match on a category lists all its quests. The book
 * sizes its list and page on every layout before a mod's own {@link #onLayout} callback runs; a page longer
 * than the pane scrolls.
 */
@Incubating
public class QuestBookComponent extends SplitPaneComponent {

    /** Height of the tabs, the search field, the step pager and the track button. */
    public static final int BAR_H = 14;
    private static final int GAP = 3;

    private final List<Quest> quests;
    private final TreeComponent<Object> tree;
    private final ScrollComponent pageScroll = new ScrollComponent(new Box("quest page", 0, 0, 0, 0));
    private Map<String, List<Quest>> listed = Map.of();
    private Quest.Status status = Quest.Status.ACTIVE;
    private String query = "";
    private Quest shown;
    private int step;
    private int pageWidth;
    private Quest tracked;
    private Consumer<Quest> onTrack;
    private Consumer<Quest> onSelect;
    private IntFunction<String> stepLabel;
    private Words words;

    public QuestBookComponent(Box box, List<Quest> quests) {
        super(box, Orientation.HORIZONTAL, null, null);
        this.quests = Objects.requireNonNull(quests, "quests");
        tree = new TreeComponent<Object>(new Box("quests", 0, 0, 0, BAR_H), List.of(), this::childrenOf,
                n -> n instanceof Quest q ? q.title() : (String) n)
                .icon(n -> n instanceof Quest q ? icon(q) : Icon.FOLDER)
                .iconRole(n -> n instanceof Quest q ? role(q) : null)
                .tag(n -> n instanceof Quest q ? q.tag() : null)
                .marked(n -> n == tracked)
                .onSelect(n -> {
                    if (n instanceof Quest q && q != shown) {
                        show(q);
                    }
                })
                .emptyText(word("minuit.quest.empty", "No quest"));
        buildLeft();
        fraction(0.45D);
        onLayout(null);
        layoutParts();
        refresh();
    }

    @Override
    void words(Words words) {
        this.words = words;
        tree.emptyText(word("minuit.quest.empty", "No quest"));
        buildLeft();
        rebuildPage();
        super.words(words);
    }

    private String word(String key, String english, Object... args) {
        if (words != null) {
            String found = words.get(key, args);
            if (!found.equals(key)) {
                return found;
            }
        }
        return english;
    }

    private void buildLeft() {
        StackComponent left = new StackComponent(new Box("quest list", 0, 0, 0, 0)).gap(GAP);
        left.add(new ToggleGroupComponent(new Box("status", 0, 0, 0, BAR_H), List.of(word("minuit.quest.active", "Active"),
                word("minuit.quest.done", "Done"), word("minuit.quest.failed", "Failed")),
                ToggleGroupComponent.Mode.SINGLE, Set.of(status.ordinal()), on -> {
                    if (!on.isEmpty()) {
                        status = Quest.Status.values()[on.iterator().next()];
                        refresh();
                        if (shown == null || shown.status() != status) {
                            show(firstListed());
                        }
                    }
                }).required(true));
        left.add(new TextFieldComponent(new Box("search", 0, 0, 0, BAR_H), query, q -> {
            query = q;
            refresh();
        }).placeholder(word("minuit.quest.search", "Search")).leadingIcon(Icon.SEARCH));
        left.add(tree);
        setPane(Side.FIRST, left);
    }

    /** Runs after the book has placed its list and page in the panes; null for nothing more. */
    @Override
    public QuestBookComponent onLayout(Consumer<SplitPaneComponent> onLayout) {
        super.onLayout(s -> {
            layoutParts();
            if (onLayout != null) {
                onLayout.accept(s);
            }
        });
        return this;
    }

    /** Called with the quest the player chose in the list. */
    public QuestBookComponent onSelect(Consumer<Quest> onSelect) {
        this.onSelect = onSelect;
        return this;
    }

    /** Called with the quest the player tracked from its page, or null when they untracked it; null hides the button. */
    public QuestBookComponent onTrack(Consumer<Quest> onTrack) {
        this.onTrack = onTrack;
        rebuildPage();
        return this;
    }

    /** The pager's text for step index i, "Step 2/4" by default. */
    public QuestBookComponent stepLabel(IntFunction<String> stepLabel) {
        this.stepLabel = stepLabel;
        rebuildPage();
        return this;
    }

    public Quest tracked() {
        return tracked;
    }

    /** Marks a quest as tracked in the list, null for none; does not call {@link #onTrack}. */
    public QuestBookComponent tracked(Quest quest) {
        this.tracked = quest;
        rebuildPage();
        return this;
    }

    public Quest.Status status() {
        return status;
    }

    public Quest shown() {
        return shown;
    }

    /** Opens a quest's page and selects its row when the current tab and search list it. */
    public void show(Quest quest) {
        boolean changed = quest != shown;
        shown = quest;
        if (changed && quest != null) {
            step = Math.max(0, quest.currentStep());
        }
        if (quest != null && tree.selected() != quest && tree.reveal(quest)) {
            tree.select(quest);
        }
        rebuildPage();
        if (changed && quest != null && onSelect != null) {
            onSelect.accept(quest);
        }
    }

    /** Lists the quests again after the mod changed them or the list; keeps the page open. */
    public void refresh() {
        listed = listed(quests, status, query);
        List<Object> roots = new ArrayList<>();
        listed.forEach((category, list) -> {
            if (category.isEmpty()) {
                roots.addAll(list);
            } else {
                roots.add(category);
            }
        });
        tree.setRoots(roots);
        tree.expandAll();
        rebuildPage();
    }

    static Map<String, List<Quest>> listed(List<Quest> quests, Quest.Status status, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        Map<String, List<Quest>> out = new LinkedHashMap<>();
        for (Quest quest : quests) {
            if (quest.status() != status) {
                continue;
            }
            if (!q.isEmpty() && !quest.title().toLowerCase(Locale.ROOT).contains(q)
                    && !quest.category().toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            out.computeIfAbsent(quest.category(), k -> new ArrayList<>()).add(quest);
        }
        return out;
    }

    /** Fits the list to the left pane's height and the page to the right pane's width; every layout calls it. */
    public void layoutParts() {
        Box pane = paneBox(Side.FIRST);
        tree.h = Math.max(BAR_H, pane.h() - 2 * (BAR_H + GAP));
        int width = Math.max(0, paneBox(Side.SECOND).w());
        if (width != pageWidth) {
            pageWidth = width;
            rebuildPage();
        }
    }

    private Quest firstListed() {
        for (List<Quest> list : listed.values()) {
            if (!list.isEmpty()) {
                return list.get(0);
            }
        }
        return null;
    }

    private List<Object> childrenOf(Object node) {
        if (node instanceof String category && !category.isEmpty()) {
            return new ArrayList<>(listed.getOrDefault(category, List.of()));
        }
        return List.of();
    }

    private static Icon icon(Quest q) {
        return switch (q.status()) {
            case DONE -> Icon.CHECK;
            case FAILED -> Icon.CLOSE;
            default -> Icon.DOT;
        };
    }

    private static Palette.Role role(Quest q) {
        return switch (q.status()) {
            case DONE -> Palette.Role.GOOD;
            case FAILED -> Palette.Role.BAD;
            default -> null;
        };
    }

    private void rebuildPage() {
        if (tree == null) {
            return;
        }
        if (shown == null) {
            setPane(Side.SECOND, null);
            return;
        }
        Quest q = shown;
        int width = Math.max(0, pageWidth - ScrollComponent.BAR);
        StackComponent page = new StackComponent(new Box("quest", pageScroll.x, pageScroll.y, width, 0)).gap(GAP);
        page.add(new TextComponent(new Box("title", 0, 0, width, TextComponent.LINE), q.title())
                .align(TextComponent.Align.CENTER));
        page.add(new DividerComponent(new Box("rule", 0, 0, width, DividerComponent.HEIGHT)).ornament(true));
        List<Quest.Step> steps = q.steps();
        step = Math.min(step, Math.max(0, steps.size() - 1));
        if (steps.size() > 1) {
            page.add(new PagerComponent(new Box("step", 0, 0, width, BAR_H), () -> step, steps::size, i -> {
                step = i;
                rebuildPage();
            }).label(i -> stepLabel != null ? stepLabel.apply(i)
                    : word("minuit.quest.step", "Step " + (i + 1) + "/" + steps.size(), i + 1, steps.size())));
        }
        if (q.giver() != null && !q.giver().isEmpty()) {
            page.add(new TextComponent(new Box("giver", 0, 0, width, TextComponent.LINE),
                    word("minuit.quest.giver", "From: " + q.giver(), q.giver()))
                    .tint(Palette.Role.TEXT_SOFT));
        }
        if (q.lore() != null && !q.lore().isEmpty()) {
            page.add(new TextComponent(new Box("lore", 0, 0, width, TextComponent.LINE), q.lore())
                    .tint(Palette.Role.TEXT_FAINT).wrap(true));
        }
        if (!steps.isEmpty()) {
            Quest.Step s = steps.get(step);
            if (steps.size() > 1 && !s.name().isEmpty()) {
                page.add(new TextComponent(new Box("step name", 0, 0, width, TextComponent.LINE), s.name()));
            }
            page.add(goals(s, width));
        }
        if (onTrack != null && q.status() == Quest.Status.ACTIVE) {
            boolean on = q == tracked;
            page.add(new ButtonComponent(new Box("track", 0, 0, width, BAR_H),
                    on ? word("minuit.quest.untrack", "Untrack") : word("minuit.quest.track", "Track"), () -> {
                tracked = on ? null : q;
                onTrack.accept(tracked);
                rebuildPage();
            }));
        }
        if (q.hasRewards()) {
            RewardStripComponent strip = new RewardStripComponent(
                    new Box("rewards", 0, 0, width, RewardStripComponent.HEIGHT));
            q.fill(strip);
            page.add(strip);
        }
        pageScroll.replaceChildren(List.of(page));
        setPane(Side.SECOND, pageScroll);
    }

    private static ChecklistComponent goals(Quest.Step s, int width) {
        List<String> labels = new ArrayList<>();
        s.goals().forEach(g -> labels.add(g.label()));
        ChecklistComponent list = new ChecklistComponent(new Box("goals", 0, 0, width, 0), labels);
        for (int i = 0; i < s.goals().size(); i++) {
            Quest.Goal g = s.goals().get(i);
            if (g.failed()) {
                list.state(i, ChecklistComponent.State.FAILED);
            } else if (g.need() > 1) {
                list.progress(i, g.have(), g.need());
            } else {
                list.state(i, g.done() ? ChecklistComponent.State.DONE : ChecklistComponent.State.OPEN);
            }
            if (g.hint() != null) {
                list.hint(i, g.hint());
            }
        }
        return list;
    }
}
