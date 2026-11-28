package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * One 18 by 18 slot well. Over a menu slot of a container screen it draws the well and the theme's
 * hover under the game's item, and the game handles the click. In display mode ({@link #item} set, or a
 * callback) it draws the item, its count and tooltip itself, and a click only calls back: nothing moves.
 * A display slot never holds a menu {@code Slot}, so a storage terminal can show any count in it.
 */
public class SlotComponent extends BaseComponent implements ItemSource, ItemDropTarget {

    private ItemView item;
    private long count;
    private ItemView menuItem;
    /** The side of a {@link #large()} slot. */
    public static final int LARGE = 26;
    private static final int LARGE_INSET = (LARGE - 16) / 2;
    private boolean marked;
    private boolean dragged;
    private IconArt empty;
    private IntConsumer onClick;
    private IntConsumer onPress;
    private Predicate<ItemView> onDrop;
    private boolean large;
    private Rarity rarity;
    private int rarityArgb;

    public SlotComponent(Box box) {
        super(box.x(), box.y(), SlotLayout.PITCH, SlotLayout.PITCH);
    }

    public ItemView item() {
        return this.item;
    }

    /** Sets {@link #count}. */
    public SlotComponent count(long count) {
        this.count = count;
        return this;
    }

    public long count() {
        return this.count;
    }

    /** Sets {@link #marked}. */
    public SlotComponent marked(boolean marked) {
        this.marked = marked;
        return this;
    }

    public boolean marked() {
        return this.marked;
    }

    /** Sets {@link #dragged}. */
    public SlotComponent dragged(boolean dragged) {
        this.dragged = dragged;
        return this;
    }

    public boolean dragged() {
        return this.dragged;
    }

    /** Sets {@link #empty}. */
    public SlotComponent empty(IconArt empty) {
        this.empty = empty;
        return this;
    }

    public IconArt empty() {
        return this.empty;
    }

    /** Shows {@code shown}, its count from the view; null empties the slot. */
    public SlotComponent item(ItemView shown) {
        return item(shown, shown == null ? 0 : shown.count());
    }

    /** Shows {@code shown} with a count past what a stack holds. */
    public SlotComponent item(ItemView shown, long amount) {
        this.item = shown;
        this.count = amount;
        return this;
    }

    /**
     * Grows the well to {@value #LARGE} by {@value #LARGE} with the 16 px item centred in it, as the result slot of
     * a furnace or a crafting table. The box's corner stays where it is.
     */
    @Incubating
    public SlotComponent large() {
        this.large = true;
        this.w = LARGE;
        this.h = LARGE;
        return this;
    }

    /**
     * Frames the slot in {@code rarity}'s tint with its corner pips, in the theme's colour for it; null or
     * {@link Rarity#COMMON} draws the plain slot.
     */
    @Incubating
    public SlotComponent rarity(Rarity rarity) {
        return rarity(rarity, 0);
    }

    /** As {@link #rarity(Rarity)} in {@code argb}; 0 takes the theme's colour. */
    @Incubating
    public SlotComponent rarity(Rarity rarity, int argb) {
        this.rarity = rarity;
        this.rarityArgb = argb;
        return this;
    }

    @Incubating
    public Rarity rarity() {
        return this.rarity;
    }

    boolean isLarge() {
        return this.large;
    }

    /** Display mode: the mouse button of a click on the slot. */
    public SlotComponent onClick(IntConsumer button) {
        this.onClick = button;
        return this;
    }

    /** Display mode: a mouse press goes here instead of {@link #onClick}, for a host that plays the whole gesture. */
    public SlotComponent onPress(IntConsumer button) {
        this.onPress = button;
        return this;
    }

    /** Display mode: takes an item handed in from outside the kit; the test says whether it took it. */
    public SlotComponent onDrop(Predicate<ItemView> accept) {
        this.onDrop = accept;
        return this;
    }

    /** True over a menu slot: no item shown and nothing to call, so the container screen gives the click to the game. */
    public boolean holdsMenu() {
        return this.item == null && this.onClick == null && this.onPress == null && this.onDrop == null;
    }

    /** Its 18 px well while it holds the menu. */
    @Override
    protected List<SlotLayout.Well> menuWells() {
        if (!holdsMenu()) {
            return List.of();
        }
        Box well = this.large ? new Box(box().name(), this.x + 4, this.y + 4, SlotLayout.PITCH, SlotLayout.PITCH) : box();
        return List.of(new SlotLayout.Well(well, 0, 0, this.empty != null));
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (!this.large) {
            cell(d, theme, this.x, this.y, this.item, this.count, this.empty, hovered || this.dragged, this.marked,
                    this.rarity, this.rarityArgb, this.active());
            return;
        }
        boolean lit = hovered || this.dragged;
        theme.frame().well(d, theme.palette(), this.x, this.y, LARGE, LARGE, false);
        rarityFrame(d, theme, this.x, this.y, LARGE, LARGE, this.rarity, this.rarityArgb, this.active());
        if (this.marked) {
            Shapes.ring(d, this.x, this.y, LARGE, LARGE, 0, theme.palette().accent());
        }
        items(d, theme, this.x, this.y, LARGE_INSET, this.item, this.count, this.empty, lit);
    }

    static void largeCell(Draw d, Theme theme, int x, int y, ItemView item, long count, boolean lit) {
        theme.frame().well(d, theme.palette(), x, y, LARGE, LARGE, false);
        items(d, theme, x, y, LARGE_INSET, item, count, null, lit);
    }

    static void cell(Draw d, Theme theme, int x, int y, ItemView item, long count, IconArt empty,
                     boolean lit, boolean marked) {
        theme.frame().slot(d, theme.palette(), x, y, lit, marked);
        items(d, theme, x, y, 1, item, count, empty, lit);
    }

    static void cell(Draw d, Theme theme, int x, int y, ItemView item, long count, IconArt empty,
                     boolean lit, boolean marked, Rarity rarity, int rarityArgb, boolean active) {
        if (rarity == null || rarity.color(theme.palette(), rarityArgb) == 0) {
            cell(d, theme, x, y, item, count, empty, lit, marked);
            return;
        }
        theme.frame().slot(d, theme.palette(), x, y, lit, false);
        rarityFrame(d, theme, x, y, SlotLayout.PITCH, SlotLayout.PITCH, rarity, rarityArgb, active);
        if (marked) {
            Shapes.ring(d, x, y, 18, 18, 0, theme.palette().accent());
        }
        items(d, theme, x, y, 1, item, count, empty, lit);
    }

    static void rarityFrame(Draw d, Theme theme, int x, int y, int w, int h, Rarity rarity, int rarityArgb,
                            boolean active) {
        if (rarity == null) {
            return;
        }
        int color = rarity.color(theme.palette(), rarityArgb);
        if (color == 0) {
            return;
        }
        if (!active) {
            color = Shapes.alpha(color, (color >>> 24) / 2);
        }
        theme.frame().rarity(d, theme.palette(), x, y, w, h, rarity.pips(), color);
    }

    static void ghost(Draw d, Theme theme, IconArt icon, int ix, int iy) {
        icon.draw(d, ix + (16 - icon.width()) / 2, iy + (16 - icon.height()) / 2, theme.palette().text(), 0.4F);
    }

    static void items(Draw d, Theme theme, int x, int y, int off, ItemView item, long count, IconArt empty,
                      boolean lit) {
        int ix = x + off;
        int iy = y + off;
        if (item == null) {
            if (empty != null) {
                ghost(d, theme, empty, ix, iy);
            }
            if (lit) {
                d.fill(ix, iy, ix + 16, iy + 16, Shapes.SLOT_HOVER_FRONT);
            }
            return;
        }
        d.item(item, ix, iy);
        String label = count > 1 ? shortCount(count) : null;
        if (label != null) {
            // The count over the item at every size, as the game raises it: a scaled item otherwise covers it.
            // The pose is popped below so the lift does not add up cell after cell and climb over a later tooltip.
            d.push(0F, 0F, 1F);
            d.nextLayer();
        }
        // White with the game's drop shadow, as the game draws counts: readable over any item. On a light slot
        // face the grey shadow is too weak, so countText draws a dark outline instead.
        boolean light = label != null && lightFace(theme.palette());
        if (light && d.width(label) <= 16) {
            d.itemDecorations(item, ix, iy, "");
            countText(d, theme.palette(), label, ix + 17 - d.width(label), iy + 9);
        } else if (label == null || d.width(label) <= 16) {
            d.itemDecorations(item, ix, iy, label);
        } else {
            d.itemDecorations(item, ix, iy, "");
            d.push(ix + 16 - d.width(label) * 0.5F, iy + 12, 0.5F);
            d.text(label, 1, 1, 0xFF3F3F3F);
            d.text(label, 0, 0, 0xFFFFFFFF);
            d.pop();
        }
        if (lit) {
            d.fill(ix, iy, ix + 16, iy + 16, Shapes.SLOT_HOVER_FRONT);
        }
        if (label != null) {
            d.pop();
        }
    }

    private static boolean lightFace(Palette p) {
        return Shapes.luminance(p.slotFace()) > 0.5D;
    }

    /**
     * A count at x, y: white over the game's drop shadow, or over a 1 px dark outline when the slot face is light
     * (white with a grey shadow vanishes on white). Slots and footprint pieces share it.
     */
    static void countText(Draw d, Palette p, String label, int x, int y) {
        if (lightFace(p)) {
            int ink = 0xFF202020;
            d.text(label, x - 1, y, ink);
            d.text(label, x + 1, y, ink);
            d.text(label, x, y - 1, ink);
            d.text(label, x, y + 1, ink);
        } else {
            d.text(label, x + 1, y + 1, 0xFF3F3F3F);
        }
        d.text(label, x, y, 0xFFFFFFFF);
    }

    static List<String> nameTip(ItemView item) {
        return item == null ? null : ItemArt.nameTip(item);
    }

    /**
     * A count in at most four characters, as a storage terminal draws it: 999, 1.2k, 34k, 567k, 1.2M,
     * 34M. The digit after the point is cut, never rounded up, so a slot never shows more than it holds.
     */
    public static String shortCount(long n) {
        if (n < 1000) {
            return Long.toString(n);
        }
        String units = "kMGTPE";
        int unit = 0;
        long scale = 1000;
        while (unit < units.length() - 1 && n / scale >= 1000) {
            scale *= 1000;
            unit++;
        }
        long whole = n / scale;
        long tenth = n % scale * 10 / scale;
        return whole < 10 && tenth > 0 ? whole + "." + tenth + units.charAt(unit) : whole + "" + units.charAt(unit);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        if (this.tipCard != null) {
            return super.tooltipAt(mx, my);
        }
        List<String> name = nameTip(this.item);
        return name != null ? name : super.tooltipAt(mx, my);
    }

    @Override
    public ItemView itemAt(double mx, double my) {
        return isOver(mx, my) ? this.item : null;
    }

    @Override
    public List<Drop> dropTargets() {
        return this.onDrop == null || !this.active() ? List.of() : List.of(new Drop(box(), this.onDrop));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (this.onClick == null && this.onPress == null || !this.active() || !isOver(mx, my)) {
            return false;
        }
        (this.onPress != null ? this.onPress : this.onClick).accept(button);
        return true;
    }

    @Override
    protected boolean navigable() {
        return this.onClick != null;
    }

    @Override
    protected boolean activate() {
        if (this.onClick == null || !this.active()) {
            return false;
        }
        this.onClick.accept(0);
        return true;
    }

    @Override
    protected int focusCorner() {
        return 0;
    }

    /** The marked slot is the chosen one; a slot keeps no held press, so {@link On#PRESS} never holds. */
    @Override
    protected boolean effectSelected() {
        return this.marked;
    }

    public ItemView menuItem() {
        return this.menuItem;
    }

    public SlotComponent menuItem(ItemView menuItem) {
        this.menuItem = menuItem;
        return this;
    }
}
