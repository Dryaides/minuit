package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.AmountFormat;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a {@link HudRewardReveal} shows: a title, an optional picture of the container that opens (a chest, a crate,
 * a bag), and the lines of what came out, each with an optional icon, a label and an optional amount that counts up.
 * A mod builds it from the payload its server sent:
 *
 * <pre>{@code
 * RewardReveal r = RewardReveal.of("Gold crate").container(ItemView.of("minecraft:chest"))
 *         .line(ItemView.of("minecraft:diamond", 3), "3 Diamonds")
 *         .amount(ItemView.of("minecraft:gold_nugget"), "Coins", 1250, "$");
 * }</pre>
 *
 * <p>Immutable: every method returns a new reveal.
 */
@Incubating
public record RewardReveal(String title, IconArt container, List<Line> lines) {

    /**
     * One thing that came out.
     *
     * @param icon  null for none
     * @param label the text, already translated
     * @param count null for a line with no number; else the amount counting up from 0, as on a toast
     */
    @Incubating
    public record Line(IconArt icon, String label, ToastSpec.Count count) {
        public Line {
            label = label == null ? "" : label;
        }

        boolean sumsWith(Line other) {
            return this.count != null && other.count != null && this.label.equals(other.label)
                    && this.count.unit().equals(other.count.unit()) && sameArt(this.icon, other.icon);
        }

        /** Two items match by id alone: a game stack inside compares by identity, and its count is not the line's amount. */
        static boolean sameArt(IconArt a, IconArt b) {
            if (a instanceof ItemView x && b instanceof ItemView y) {
                return Objects.equals(x.id(), y.id());
            }
            return Objects.equals(a, b);
        }
    }

    public RewardReveal {
        title = title == null ? "" : title;
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    /** A reveal with this title on the card, no container and no lines yet. */
    @Incubating
    public static RewardReveal of(String title) {
        return new RewardReveal(title, null, List.of());
    }

    /** The picture that opens first, drawn at twice its size; an {@link ItemView} is one. Null for none: the list shows at once. */
    @Incubating
    public RewardReveal container(IconArt container) {
        return new RewardReveal(this.title, container, this.lines);
    }

    /** A line with no number: "3 Diamonds" beside the diamond. */
    @Incubating
    public RewardReveal line(IconArt icon, String label) {
        return with(new Line(icon, label, null));
    }

    /** A line whose whole {@code amount} counts up from 0 on the right, followed by {@code unit} (empty for none). */
    @Incubating
    public RewardReveal amount(IconArt icon, String label, long amount, String unit) {
        return with(new Line(icon, label, new ToastSpec.Count(amount, unit, ToastSpec.COUNT_MS)));
    }

    /** As {@link #amount(IconArt, String, long, String)} for an amount with a fraction, {@code decimals} at most. */
    @Incubating
    public RewardReveal amount(IconArt icon, String label, double amount, int decimals, String unit) {
        return with(new Line(icon, label, new ToastSpec.Count(amount, unit, ToastSpec.COUNT_MS,
                v -> AmountFormat.compact(v, decimals))));
    }

    /** A copy with {@code line} added at the end. */
    @Incubating
    public RewardReveal with(Line line) {
        List<Line> next = new ArrayList<>(this.lines);
        next.add(line);
        return new RewardReveal(this.title, this.container, next);
    }

    /**
     * This reveal with {@code other} folded in: this title and container (the other's when this has none), then
     * each of the other's lines either added to the line of this with the same icon, label and unit, or put at
     * the end.
     */
    @Incubating
    public RewardReveal merge(RewardReveal other) {
        if (other == null) {
            return this;
        }
        List<Line> next = new ArrayList<>(this.lines);
        for (Line line : other.lines) {
            int at = indexSumming(next, line);
            if (at < 0) {
                next.add(line);
            } else {
                Line old = next.get(at);
                next.set(at, new Line(old.icon, old.label, new ToastSpec.Count(old.count.amount() + line.count.amount(),
                        old.count.unit(), old.count.ms(), old.count.format())));
            }
        }
        return new RewardReveal(this.title.isEmpty() ? other.title : this.title,
                this.container != null ? this.container : other.container, next);
    }

    static int indexSumming(List<Line> lines, Line line) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).sumsWith(line)) {
                return i;
            }
        }
        return -1;
    }
}
