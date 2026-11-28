package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.ItemView;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One quest as a {@link QuestBookComponent} shows it: a title in a category, a tag on its row (a level, a zone),
 * who gave it, a lore line, steps of goals, and the rewards. The mod keeps it in step with its own quest state and
 * calls {@link QuestBookComponent#refresh} after a change.
 *
 * <pre>{@code
 * Quest smith = new Quest("Iron for the smith").category("Village").tag("Lv 5").giver("Armorer")
 *         .lore("The forge has gone cold since the mine flooded.")
 *         .step("Find the ore").goal("Talk to the armorer", 1, 1).goal("Mine iron ore", 5, 12).hint("Below y 64")
 *         .step("Forge the blade").goal("Smelt iron ingots", 0, 12)
 *         .reward(Currency.of("Emeralds", ItemView.of("minecraft:emerald")), 8).reward(ItemView.of("minecraft:iron_sword"));
 * }</pre>
 */
@Incubating
public final class Quest {

    /** Which tab of the book lists the quest. */
    public enum Status { ACTIVE, DONE, FAILED }

    /** One objective: done when its count reaches what it needs, or when marked done. */
    public static final class Goal {
        private final String label;
        private long have;
        private long need;
        private String hint;
        private boolean failed;

        Goal(String label, long have, long need) {
            this.label = Objects.requireNonNull(label, "label");
            this.have = have;
            this.need = need;
        }

        public String label() {
            return label;
        }

        public long have() {
            return have;
        }

        public Goal have(long have) {
            this.have = have;
            return this;
        }

        public long need() {
            return need;
        }

        public String hint() {
            return hint;
        }

        public boolean failed() {
            return failed;
        }

        public Goal failed(boolean failed) {
            this.failed = failed;
            return this;
        }

        public boolean done() {
            return !failed && have >= need;
        }
    }

    /** A named stage of the quest, with its goals. */
    public static final class Step {
        private final String name;
        private final List<Goal> goals = new ArrayList<>();

        Step(String name) {
            this.name = Objects.requireNonNull(name, "name");
        }

        public String name() {
            return name;
        }

        public List<Goal> goals() {
            return goals;
        }

        /** True when every goal is done; a step with no goal is done. */
        public boolean done() {
            return goals.stream().allMatch(Goal::done);
        }
    }

    private final String title;
    private String category = "";
    private String tag;
    private String giver;
    private String lore;
    private Status status = Status.ACTIVE;
    private final List<Step> steps = new ArrayList<>();
    private final RewardList rewards = new RewardList();

    public Quest(String title) {
        this.title = Objects.requireNonNull(title, "title");
    }

    public String title() {
        return title;
    }

    public String category() {
        return category;
    }

    /** The folding group the quest sits in; empty puts it at the top level. */
    public Quest category(String category) {
        this.category = category == null ? "" : category;
        return this;
    }

    public String tag() {
        return tag;
    }

    /** A short text right-aligned on the quest's row, such as "Lv 14"; null for none. */
    public Quest tag(String tag) {
        this.tag = tag;
        return this;
    }

    public String giver() {
        return giver;
    }

    public Quest giver(String giver) {
        this.giver = giver;
        return this;
    }

    public String lore() {
        return lore;
    }

    public Quest lore(String lore) {
        this.lore = lore;
        return this;
    }

    public Status status() {
        return status;
    }

    public Quest status(Status status) {
        this.status = Objects.requireNonNull(status, "status");
        return this;
    }

    public List<Step> steps() {
        return steps;
    }

    /** Starts a new step; the goals and hints that follow go into it. */
    public Quest step(String name) {
        steps.add(new Step(name));
        return this;
    }

    /** Adds a goal to the last step (a first unnamed step when none was started); need 1 for a plain tick. */
    public Quest goal(String label, long have, long need) {
        if (steps.isEmpty()) {
            steps.add(new Step(""));
        }
        steps.get(steps.size() - 1).goals.add(new Goal(label, have, need));
        return this;
    }

    /** A hint shown under the last goal added while it is the current one. */
    public Quest hint(String hint) {
        Goal last = lastGoal();
        if (last != null) {
            last.hint = hint;
        }
        return this;
    }

    private Goal lastGoal() {
        for (int i = steps.size() - 1; i >= 0; i--) {
            List<Goal> goals = steps.get(i).goals;
            if (!goals.isEmpty()) {
                return goals.get(goals.size() - 1);
            }
        }
        return null;
    }

    /** The step the player is on: the first one not done, else the last; -1 when the quest has no step. */
    public int currentStep() {
        for (int i = 0; i < steps.size(); i++) {
            if (!steps.get(i).done()) {
                return i;
            }
        }
        return steps.size() - 1;
    }

    public Quest reward(Currency currency, long amount) {
        rewards.amounts.add(new Amount(currency, amount));
        return this;
    }

    public Quest reward(ItemView item) {
        rewards.items.add(item);
        return this;
    }

    public boolean hasRewards() {
        return !rewards.amounts.isEmpty() || !rewards.items.isEmpty();
    }

    void fill(RewardStripComponent strip) {
        strip.clear();
        for (Amount a : rewards.amounts) {
            strip.amount(a.currency(), a.amount());
        }
        rewards.items.forEach(strip::item);
        strip.claimed(status == Status.DONE);
    }

    private record Amount(Currency currency, long amount) { }

    private static final class RewardList {
        final List<Amount> amounts = new ArrayList<>();
        final List<ItemView> items = new ArrayList<>();
    }
}
