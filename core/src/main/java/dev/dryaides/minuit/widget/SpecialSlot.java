package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A slot that takes one kind of item: the well gets a border in a palette role, and while the player carries
 * a stack it glows green if the slot takes it and red if not. An empty slot can show a dimmed
 * {@link #ghostItem} of what goes there; a filled one shows the current item, with its count, as a
 * {@link SlotComponent} does. Over a menu slot of a container screen the ghost shows while the menu slot
 * is empty, the game draws the real stack and takes the clicks.
 *
 * <pre>{@code
 * add(new SpecialSlot(at(new Box("fuel", 10, 10, 18, 18)))
 *         .role(Palette.Role.ACCENT).ghostItem(coal)
 *         .carried(() -> cursorStack).accepts(stack -> isFuel(stack)).item(current));
 * }</pre>
 */
public class SpecialSlot extends SlotComponent {

    private Palette.Role role = Palette.Role.ACCENT;
    private ItemView ghost;
    private Supplier<ItemView> carried;
    private Predicate<ItemView> accepts;

    public SpecialSlot(Box box) {
        super(box);
    }

    /** The palette role of the border; the accent by default. */
    public SpecialSlot role(Palette.Role role) {
        this.role = role == null ? Palette.Role.ACCENT : role;
        return this;
    }

    /** What goes here, drawn dimmed while the slot is empty; null for none. */
    public SpecialSlot ghostItem(ItemView ghost) {
        this.ghost = ghost;
        return this;
    }

    /** The stack the player carries now, or null; read on each frame. */
    public SpecialSlot carried(Supplier<ItemView> carried) {
        this.carried = carried;
        return this;
    }

    /** Whether the slot takes a carried stack; with none set every stack fits. */
    public SpecialSlot accepts(Predicate<ItemView> accepts) {
        this.accepts = accepts;
        return this;
    }

    /** The slot's fit for the carried stack: null when nothing is carried, else whether it fits. */
    public Boolean fits() {
        ItemView stack = this.carried == null ? null : this.carried.get();
        if (stack == null || !this.active()) {
            return null;
        }
        return this.accepts == null || this.accepts.test(stack);
    }

    @Override
    public SpecialSlot item(ItemView shown) {
        super.item(shown);
        return this;
    }

    @Override
    public SpecialSlot item(ItemView shown, long amount) {
        super.item(shown, amount);
        return this;
    }

    @Override
    @Incubating
    public SpecialSlot large() {
        super.large();
        return this;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        super.render(d, theme, mx, my, hovered);
        Palette p = theme.palette();
        int side = isLarge() ? LARGE : 18;
        int off = isLarge() ? 5 : 1;
        if (this.item() == null && this.menuItem() == null && this.ghost != null) {
            d.item(this.ghost, this.x + off, this.y + off);
            d.fill(this.x + 1, this.y + 1, this.x + side - 1, this.y + side - 1, Shapes.alpha(p.slotFace(), 0xB4));
        }
        Shapes.ring(d, this.x, this.y, side, side, 0, p.get(this.role));
        Boolean fits = fits();
        if (fits != null) {
            int color = fits ? p.good() : p.bad();
            d.fill(this.x + 1, this.y + 1, this.x + side - 1, this.y + side - 1, Shapes.alpha(color, 0x40));
            Shapes.ring(d, this.x, this.y, side, side, 0, color);
            Shapes.ring(d, this.x + 1, this.y + 1, side - 2, side - 2, 0, Shapes.alpha(color, 0x90));
        }
    }
}
