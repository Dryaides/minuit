package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.ItemView;
import java.util.AbstractList;
import java.util.List;

final class TipLines extends AbstractList<String> {

    private final List<String> lines;
    private ItemView item;
    private Tip tip;

    TipLines(Tip tip, List<String> lines) {
        this.tip = tip;
        this.lines = lines;
    }

    static TipLines item(ItemView item, String name) {
        TipLines out = new TipLines(null, name == null || name.isEmpty() ? List.of() : List.of(name));
        out.item = item;
        return out;
    }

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
