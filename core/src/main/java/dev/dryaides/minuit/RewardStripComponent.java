package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

/**
 * What a quest, a pass tier or a bundle gives, on one line in a well: a label, then texts and amounts of money
 * from the left ("+250 XP", 40 coins), then item slots from the right.
 *
 * <pre>{@code
 * RewardStripComponent reward = add(new RewardStripComponent(at(new Box("reward", 156, 212, 214, 24))))
 *         .text("+250 XP", Palette.Role.GOOD)
 *         .amount(coins, 40)
 *         .item(ItemView.of("minecraft:iron_sword"))
 *         .item(ItemView.of("minecraft:emerald", 3));
 * reward.claimed(true); // after the player took it
 * }</pre>
 *
 * <p>The label reads "Reward" from the lang file unless {@link #label} sets one; empty hides it. Slots that do not
 * fit leave a "+N" whose tip names the hidden items; a text that does not fit is cut with dots and shown whole in
 * its tip. An item shows the game's tooltip and answers the recipe keys; an amount's tip is the amount and the
 * currency's name. {@link #claimed} veils the contents and ticks the label; inactive veils them alone. It takes no
 * click: a claim button sits beside it.
 */
@Incubating
public class RewardStripComponent extends BaseComponent implements ItemSource {

    /** The height that holds a slot with 3 px above and below. */
    public static final int HEIGHT = 24;

    static final int SLOT = 18;
    static final int SLOT_GAP = 2;
    private static final int PAD = 4;
    private static final int GAP = 6;
    private static final int VEIL = 0x90;

    private sealed interface Entry permits Text, Amount {
    }

    private record Text(IconArt icon, String text, Palette.Role role) implements Entry {
    }

    private record Amount(Currency currency, long amount) implements Entry {
    }

    private final List<Entry> entries = new ArrayList<>();
    private final List<ItemView> items = new ArrayList<>();
    private String label;
    private Words words;
    private boolean claimed;

    // Where the last frame put things, for the tips and the recipe keys.
    private final List<Box> entryBoxes = new ArrayList<>();
    private final List<String> entryFull = new ArrayList<>();
    private final List<Box> slotBoxes = new ArrayList<>();
    private Box moreBox;
    private Box entriesMoreBox;
    private int entriesShown;

    @Incubating
    public RewardStripComponent(Box box) {
        super(box);
    }

    /** The word before the rewards; null takes the lang file's "Reward", empty shows none. */
    @Incubating
    public RewardStripComponent label(String label) {
        this.label = label;
        return this;
    }

    /** A text in the colour of {@code role} ("+250 XP" in GOOD); null role takes the body text. */
    @Incubating
    public RewardStripComponent text(String text, Palette.Role role) {
        return text(null, text, role);
    }

    /** A text after an icon: a glyph takes the text's colour, an item or sprite keeps its own. */
    @Incubating
    public RewardStripComponent text(IconArt icon, String text, Palette.Role role) {
        entries.add(new Text(icon, text == null ? "" : text, role));
        return this;
    }

    /** An amount of {@code currency}, drawn with its icon in the palette's value colour. */
    @Incubating
    public RewardStripComponent amount(Currency currency, long amount) {
        if (currency != null) {
            entries.add(new Amount(currency, amount));
        }
        return this;
    }

    /** An item in a slot on the right, with its count. */
    @Incubating
    public RewardStripComponent item(ItemView item) {
        if (item != null) {
            items.add(item);
        }
        return this;
    }

    /** Removes every text, amount and item; the label stays. */
    @Incubating
    public RewardStripComponent clear() {
        entries.clear();
        items.clear();
        return this;
    }

    /** Taken already: the contents are veiled and a tick follows the label. */
    @Incubating
    public RewardStripComponent claimed(boolean claimed) {
        this.claimed = claimed;
        return this;
    }

    @Incubating
    public boolean claimed() {
        return claimed;
    }

    @Incubating
    public List<ItemView> items() {
        return List.copyOf(items);
    }

    public RewardStripComponent active(boolean active) {
        this.active = active;
        return this;
    }

    @Override
    public RewardStripComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    void words(Words words) {
        this.words = words;
    }

    /**
     * How many of {@code count} slots fit in {@code room} pixels, keeping {@code moreW} pixels and a gap for the
     * "+N" when some are left out.
     */
    static int slotsShown(int room, int count, int moreW) {
        int all = count * SLOT + Math.max(0, count - 1) * SLOT_GAP;
        if (all <= room) {
            return count;
        }
        int left = room - moreW - SLOT_GAP;
        return Math.max(0, Math.min(count, (left + SLOT_GAP) / (SLOT + SLOT_GAP)));
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        FrameStyle frame = theme.frame();
        frame.well(d, p, x, y, w, h, false);
        entryBoxes.clear();
        entryFull.clear();
        slotBoxes.clear();
        moreBox = null;
        entriesMoreBox = null;
        int ink = RowLook.ink(p, 0, false, true);
        int faint = RowLook.softInk(p, ink);
        int left = x + PAD;
        int right = x + w - PAD + 1;
        int textY = y + (h - RowLook.FONT_H) / 2;

        String head = BaseComponent.text(label, words, "minuit.reward.label", "Reward");
        if (!head.isEmpty()) {
            String shown = d.ellipsize(head, Math.max(0, w / 3));
            d.text(shown, left, textY, active ? faint : p.textFaint());
            left += d.width(shown);
            if (claimed) {
                IconArt tick = theme.icon(Icon.CHECK);
                left += 2;
                tick.draw(d, left, y + (h - tick.height()) / 2, active ? p.good() : faint, 1F);
                left += tick.width();
            }
            left += GAP;
        }
        int contentFrom = left;

        // Slots first, from the right, so the texts know their room.
        String more = "";
        int shownSlots = items.size();
        if (!items.isEmpty()) {
            int room = right - left;
            String worst = "+" + items.size();
            shownSlots = slotsShown(room, items.size(), d.width(worst));
            int sy = y + (h - SLOT) / 2;
            int sx = right - SLOT;
            for (int i = shownSlots - 1; i >= 0; i--) {
                Box slot = new Box("slot", sx, sy, SLOT, SLOT);
                slotBoxes.add(0, slot);
                sx -= SLOT + SLOT_GAP;
            }
            int slotsLeft = shownSlots == 0 ? right : slotBoxes.get(0).x();
            if (shownSlots < items.size()) {
                more = "+" + (items.size() - shownSlots);
                int moreW = d.width(more);
                int moreX = slotsLeft - (shownSlots > 0 ? SLOT_GAP : 0) - moreW;
                moreBox = new Box("more", moreX, y, moreW, h);
                slotsLeft = moreX;
            }
            right = slotsLeft - GAP;
        }

        int fits = placeEntries(d, theme, left, right, textY, ink, false);
        if (fits == entries.size()) {
            placeEntries(d, theme, left, right, textY, ink, true);
        } else {
            // Room for a "+N" after the last entry shown, its tip naming the ones left out.
            int markW = d.width("+" + entries.size());
            int end = placeEntries(d, theme, left, right - markW - GAP, textY, ink, true);
            String mark = "+" + (entries.size() - entriesShown);
            entriesMoreBox = new Box("more", end, y, d.width(mark), h);
            d.text(mark, end, textY, faint);
        }

        for (int i = 0; i < slotBoxes.size(); i++) {
            Box slot = slotBoxes.get(i);
            ItemView item = items.get(i);
            boolean lit = hovered && active && slot.contains(mx, my);
            SlotComponent.cell(d, theme, slot.x(), slot.y(), item, item.count(), null, lit, false);
        }
        if (!more.isEmpty()) {
            d.text(more, moreBox.x(), textY, faint);
        }
        if (claimed || !active) {
            int from = Math.min(contentFrom - GAP / 2, x + w - 1);
            d.fill(from, y + 1, x + w - 1, y + h - 1, Shapes.alpha(p.well(), VEIL));
        }
    }

    /**
     * Lays the entries left to right until one does not fit. Without {@code draw} it only counts and returns how many
     * fit; with it, it draws them, records their boxes and {@link #entriesShown}, and returns the x after the last.
     */
    private int placeEntries(Draw d, Theme theme, int left, int right, int textY, int ink, boolean draw) {
        Palette p = theme.palette();
        int shown = 0;
        for (Entry e : entries) {
            int room = right - left;
            if (room <= 0) {
                break;
            }
            if (e instanceof Amount a) {
                int need = PriceTag.width(theme, a.currency(), a.amount());
                if (need > room) {
                    break;
                }
                int drawn = need;
                if (draw) {
                    drawn = PriceTag.draw(d, theme, a.currency(), a.amount(), left, y, h, p.valueInk());
                    entryBoxes.add(new Box("amount", left, y, drawn, h));
                    entryFull.add(fullText(a));
                }
                left += drawn + GAP;
            } else if (e instanceof Text t) {
                int at = left;
                int color = t.role() == null ? ink : p.get(t.role());
                if (t.icon() != null) {
                    int side = Math.min(t.icon().height(), h - 2);
                    if (draw) {
                        ItemArt.fit(d, p, t.icon(), at, y + (h - side) / 2, side, color, true);
                    }
                    at += side + PriceTag.GAP;
                }
                String cut = d.ellipsize(t.text(), Math.max(0, right - at));
                int end = at + d.width(cut);
                if (draw) {
                    d.text(cut, at, textY, color);
                    entryBoxes.add(new Box("text", left, y, end - left, h));
                    entryFull.add(cut.equals(t.text()) ? null : t.text());
                }
                left = end + GAP;
            }
            shown++;
        }
        if (draw) {
            entriesShown = shown;
            return left;
        }
        return shown;
    }

    private static String fullText(Entry e) {
        if (e instanceof Amount a) {
            return a.currency().text(a.amount()) + " " + a.currency().name();
        }
        return ((Text) e).text();
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!visible || !isOver(mx, my)) {
            return null;
        }
        for (int i = 0; i < slotBoxes.size(); i++) {
            if (slotBoxes.get(i).contains(mx, my)) {
                return SlotComponent.nameTip(items.get(i));
            }
        }
        if (moreBox != null && moreBox.contains(mx, my)) {
            List<String> names = new ArrayList<>();
            for (int i = slotBoxes.size(); i < items.size(); i++) {
                ItemView item = items.get(i);
                names.add((item.count() > 1 ? item.count() + " " : "") + ItemArt.name(item));
            }
            return names;
        }
        if (entriesMoreBox != null && entriesMoreBox.contains(mx, my)) {
            List<String> left = new ArrayList<>();
            for (int i = entriesShown; i < entries.size(); i++) {
                left.add(fullText(entries.get(i)));
            }
            return left;
        }
        for (int i = 0; i < entryBoxes.size(); i++) {
            if (entryBoxes.get(i).contains(mx, my) && entryFull.get(i) != null) {
                return List.of(entryFull.get(i));
            }
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    public ItemView itemAt(double mx, double my) {
        if (!visible) {
            return null;
        }
        for (int i = 0; i < slotBoxes.size(); i++) {
            if (slotBoxes.get(i).contains(mx, my)) {
                return items.get(i);
            }
        }
        return null;
    }
}
