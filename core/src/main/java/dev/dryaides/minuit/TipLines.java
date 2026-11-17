package dev.dryaides.minuit;

import java.util.AbstractList;
import java.util.List;

/**
 * A {@link Tip} carried through {@link BaseComponent#tooltipAt}: the widgets that hold others pass their children's
 * lines up unchanged, so a card or an item tip deep inside a dialog, a scroll or a popup reaches
 * {@link BaseComponent#tipAt} intact. Hosts that still read {@code tooltipAt} see the plain {@code lines}.
 */
final class TipLines extends AbstractList<String> {

    private final List<String> lines;
    private ItemView item;
    private Tip tip;

    TipLines(Tip tip, List<String> lines) {
        this.tip = tip;
        this.lines = lines;
    }

    /** The game's tooltip for {@code item}, its name for readers of plain lines; the tip is made when asked. */
    static TipLines item(ItemView item, String name) {
        TipLines out = new TipLines(null, name == null || name.isEmpty() ? List.of() : List.of(name));
        out.item = item;
        return out;
    }

    /** {@code tip}'s title and text lines, for readers of plain lines. */
    static TipLines of(Tip tip) {
        List<String> plain = new java.util.ArrayList<>();
        if (tip.title() != null) {
            plain.add(tip.title());
        }
        for (Tip.Part part : tip.parts()) {
            if (part instanceof Tip.Text t) {
                plain.add(t.text());
            } else if (part instanceof Tip.Item i && plain.isEmpty()) {
                plain.add(ItemArt.name(i.item()));
            }
        }
        return new TipLines(tip, List.copyOf(plain));
    }

    Tip tip() {
        if (this.tip == null) {
            this.tip = Tip.item(this.item);
        }
        return this.tip;
    }

    @Override
    public String get(int index) {
        return this.lines.get(index);
    }

    @Override
    public int size() {
        return this.lines.size();
    }
}
