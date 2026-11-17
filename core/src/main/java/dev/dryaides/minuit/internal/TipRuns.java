package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.Span;
import dev.dryaides.minuit.Tip;

import java.util.ArrayList;
import java.util.List;

/**
 * A tip cut at its item parts, for the ports that hand it to the game's tooltip pipeline: the game builds each item's
 * lines and images, minuit draws each run of its own parts as one tooltip part. The header rides with the first run.
 */
@Internal
public final class TipRuns {

    /** Either a run of minuit parts as a card of its own, or one item. */
    public record Run(Tip own, ItemView item) {
    }

    private TipRuns() {
    }

    public static List<Run> split(Tip tip) {
        List<Run> runs = new ArrayList<>();
        Tip.Builder open = header(tip);
        boolean pending = tip.icon() != null || tip.title() != null || tip.badge() != null;
        for (Tip.Part part : tip.parts()) {
            if (part instanceof Tip.Item item) {
                if (pending) {
                    runs.add(new Run(open.build(), null));
                }
                runs.add(new Run(null, item.item()));
                open = Tip.card().width(tip.width());
                pending = false;
                continue;
            }
            add(open, part);
            pending = true;
        }
        if (pending) {
            runs.add(new Run(open.build(), null));
        }
        return List.copyOf(runs);
    }

    /** {@code tip} without its item parts: what a single tooltip part can draw. */
    public static Tip withoutItems(Tip tip) {
        if (!tip.hasGameContent()) {
            return tip;
        }
        Tip.Builder b = header(tip);
        for (Tip.Part part : tip.parts()) {
            if (!(part instanceof Tip.Item)) {
                add(b, part);
            }
        }
        return b.build();
    }

    private static Tip.Builder header(Tip tip) {
        Tip.Builder b = Tip.card().width(tip.width()).icon(tip.icon()).title(tip.title());
        if (tip.badge() != null) {
            b.badge(tip.badge(), tip.badgeInk());
        }
        Tip.Decor[] looks = tip.decor().toArray(new Tip.Decor[0]);
        if (tip.decorRole() != null) {
            b.decor(tip.decorRole(), looks);
        } else if (looks.length > 0) {
            b.decor(tip.decorRgb(), looks);
        }
        return b;
    }

    private static void add(Tip.Builder b, Tip.Part part) {
        if (part instanceof Tip.Text text) {
            align(b, text.centred()).line(text.text());
        } else if (part instanceof Tip.Line line) {
            align(b, line.centred()).line(line.spans().toArray(new Span[0]));
        } else if (part instanceof Tip.Row row) {
            b.row(row.left(), row.right().toArray(new Span[0]));
        } else if (part instanceof Tip.Hint hint) {
            align(b, hint.centred()).hint(hint.template(), hint.ink());
        } else if (part instanceof Tip.Rule rule) {
            b.rule(rule.style(), rule.label());
        } else if (part instanceof Tip.Gap gap) {
            b.gap(gap.px());
        } else if (part instanceof Tip.Custom custom) {
            b.part(custom.part());
        }
    }

    private static Tip.Builder align(Tip.Builder b, boolean centred) {
        return centred ? b.center() : b.left();
    }
}
