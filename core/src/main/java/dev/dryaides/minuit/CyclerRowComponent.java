package dev.dryaides.minuit;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * A settings row that cycles through options: a "&lt;" button, the current option's title over its description,
 * and a "&gt;" button. A click on an arrow, or Enter on it from the keyboard, moves one option and
 * {@code onChange} gets the new index. With {@link #wrap} off the arrow at either end is greyed. A row
 * whose {@code active} is false (the choice depends on another setting) greys both arrows and the text.
 */
@Incubating
public class CyclerRowComponent extends BaseComponent {

    /** One choice: a title and the line under it; a null or empty description draws the title alone. */
    public record Option(String title, String description) {
    }

    /** The arrows are this wide and tall, the size of a compact button face. */
    public static final int ARROW = 16;

    private final List<Option> options;
    private final IntConsumer onChange;
    private final ButtonComponent previous;
    private final ButtonComponent next;
    private int index;
    /** Whether the arrows loop from the last option to the first and back; on by default. */
    public boolean wrap = true;

    public CyclerRowComponent(Box box, List<Option> options, int index, IntConsumer onChange) {
        super(box);
        this.options = List.copyOf(options);
        this.onChange = onChange;
        this.index = Math.floorMod(index, Math.max(1, this.options.size()));
        this.previous = ButtonComponent.small(new Box("prev", box.x(), box.y(), ARROW, ARROW), "<", () -> step(-1));
        this.next = ButtonComponent.small(new Box("next", box.x(), box.y(), ARROW, ARROW), ">", () -> step(1));
    }

    @Incubating
    public boolean wrap() {
        return this.wrap;
    }

    public CyclerRowComponent wrap(boolean value) {
        this.wrap = value;
        return this;
    }

    public int index() {
        return this.index;
    }

    /** Shows option {@code value} without telling the listener. */
    public void set(int value) {
        this.index = Math.floorMod(value, Math.max(1, this.options.size()));
    }

    private void step(int by) {
        int n = this.options.size();
        if (!this.active || n < 2) {
            return;
        }
        int to = this.index + by;
        if (this.wrap) {
            to = Math.floorMod(to, n);
        } else if (to < 0 || to >= n) {
            return;
        }
        this.index = to;
        this.onChange.accept(to);
    }

    private void place() {
        int top = this.y + (this.h - ARROW) / 2;
        this.previous.x = this.x;
        this.previous.y = top;
        this.next.x = this.x + this.w - ARROW;
        this.next.y = top;
        boolean several = this.options.size() > 1;
        this.previous.active = this.active && several && (this.wrap || this.index > 0);
        this.next.active = this.active && several && (this.wrap || this.index < this.options.size() - 1);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        place();
        this.previous.draw(d, theme, mx, my, this.delta);
        this.next.draw(d, theme, mx, my, this.delta);
        if (this.options.isEmpty()) {
            return;
        }
        Palette p = theme.palette();
        Option option = this.options.get(this.index);
        boolean described = option.description() != null && !option.description().isEmpty();
        int left = this.x + ARROW + 4;
        int room = Math.max(1, this.w - 2 * (ARROW + 4));
        int blockH = described ? 19 : 8;
        int ty = this.y + (this.h - blockH) / 2;
        int titleInk = this.active ? p.text() : p.disabledText();
        int titleW = Math.min(room, d.width(option.title()));
        d.textFit(option.title(), left + (room - titleW) / 2, ty, room, titleInk);
        if (described) {
            int descW = Math.min(room, d.width(option.description()));
            d.textFit(option.description(), left + (room - descW) / 2, ty + 11, room,
                    this.active ? p.textSoft() : p.disabledText());
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active) {
            return false;
        }
        place();
        return this.previous.mouseClicked(mx, my, button) || this.next.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        this.previous.mouseReleased(mx, my, button);
        this.next.mouseReleased(mx, my, button);
        return false;
    }

    @Override
    public List<BaseComponent> stops() {
        if (!this.active) {
            return List.of();
        }
        place();
        return List.of(this.previous, this.next).stream().filter(b -> b.active).<BaseComponent>map(b -> b).toList();
    }
}
