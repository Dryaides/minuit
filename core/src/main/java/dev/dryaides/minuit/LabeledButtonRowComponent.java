package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

/**
 * A label on the left and buttons of one width filling the rest of the line: "XP boost [x2] [x5] [x10]". The
 * widths are whole pixels; what does not divide goes one pixel each to the last buttons. When a button would be
 * narrower than {@link #minButtonWidth}, the buttons wrap onto more lines beside the label, keeping one width, and the
 * row grows to hold them.
 *
 * <pre>{@code
 * LabeledButtonRowComponent row = panel.add(new LabeledButtonRowComponent(new Box("boost", 8, 40, 240, 0), "XP boost"));
 * row.add("x2", () -> boost(2));
 * row.add("x5", () -> boost(5)).role(ButtonComponent.Role.SECONDARY);
 * }</pre>
 *
 * <p>The buttons are the row's focus stops in reading order, so Tab and the arrow keys walk them as in any panel.
 */
@Incubating
public class LabeledButtonRowComponent extends BaseComponent {

    /** The buttons' height by default, in GUI px. */
    public static final int BUTTON_H = 20;
    /** The narrowest a button gets by default, in GUI px, before the buttons wrap. */
    public static final int MIN_BUTTON_W = 40;

    private final String label;
    private final List<ButtonComponent> buttons = new ArrayList<>();
    private int gap = 2;
    private int labelGap = 6;
    private int labelWidth = -1;
    private int buttonHeight = BUTTON_H;
    private int minButtonWidth = MIN_BUTTON_W;

    /** A row with {@code label} on the left and no buttons yet; the box's height is ignored, the row sets it. */
    @Incubating
    public LabeledButtonRowComponent(Box box, String label) {
        super(box);
        this.label = label == null ? "" : label;
        layout();
    }

    /** Adds a button after the others and returns it, to set a role, an icon or a tip. */
    @Incubating
    public ButtonComponent add(String label, Runnable action) {
        return add(new ButtonComponent(new Box("button" + this.buttons.size(), 0, 0, 0, this.buttonHeight), label, action));
    }

    /** Adds {@code button}; the row sets its place and size. */
    @Incubating
    public ButtonComponent add(ButtonComponent button) {
        this.buttons.add(button);
        layout();
        return button;
    }

    @Incubating
    public List<ButtonComponent> buttons() {
        return List.copyOf(this.buttons);
    }

    /** Pixels between two buttons, across and down, 2 by default. */
    @Incubating
    public LabeledButtonRowComponent gap(int gap) {
        this.gap = Math.max(0, gap);
        layout();
        return this;
    }

    /** Pixels between the label and the first button, 6 by default. */
    @Incubating
    public LabeledButtonRowComponent labelGap(int gap) {
        this.labelGap = Math.max(0, gap);
        layout();
        return this;
    }

    /** The label column's width; the label's own width when unset or negative, so rows of a page can share one column. */
    @Incubating
    public LabeledButtonRowComponent labelWidth(int width) {
        this.labelWidth = width;
        layout();
        return this;
    }

    /** Each button's height, {@link #BUTTON_H} by default. */
    @Incubating
    public LabeledButtonRowComponent buttonHeight(int height) {
        this.buttonHeight = Math.max(1, height);
        layout();
        return this;
    }

    /** The narrowest a button gets before the buttons wrap, {@link #MIN_BUTTON_W} by default. */
    @Incubating
    public LabeledButtonRowComponent minButtonWidth(int width) {
        this.minButtonWidth = Math.max(1, width);
        layout();
        return this;
    }

    /** How many buttons fit on one line of {@code room} pixels at {@code min} wide or more, {@code gap} apart; one at least. */
    static int perLine(int room, int count, int gap, int min) {
        int fit = (room + gap) / (min + gap);
        return Math.max(1, Math.min(count, fit));
    }

    /** {@code count} whole widths filling {@code room} with {@code gap} between them; the remainder goes one pixel each to the last. */
    static int[] widths(int room, int count, int gap) {
        int[] out = new int[count];
        if (count == 0) {
            return out;
        }
        int free = Math.max(0, room - gap * (count - 1));
        int base = free / count;
        int rest = free - base * count;
        for (int i = 0; i < count; i++) {
            out[i] = base + (i >= count - rest ? 1 : 0);
        }
        return out;
    }

    private int labelColumn() {
        if (this.label.isEmpty()) {
            return 0;
        }
        return (this.labelWidth >= 0 ? this.labelWidth : TextMeasure.width(this.label)) + this.labelGap;
    }

    private void layout() {
        int left = this.x + labelColumn();
        int room = Math.max(0, this.x + this.w - left);
        int n = this.buttons.size();
        int per = perLine(room, n, this.gap, this.minButtonWidth);
        int[] widths = widths(room, per, this.gap);
        int lines = n == 0 ? 1 : (n + per - 1) / per;
        for (int i = 0; i < n; i++) {
            ButtonComponent b = this.buttons.get(i);
            int col = i % per;
            int bx = left;
            for (int c = 0; c < col; c++) {
                bx += widths[c] + this.gap;
            }
            b.x = bx;
            b.y = this.y + (i / per) * (this.buttonHeight + this.gap);
            b.w = widths[col];
            b.h = this.buttonHeight;
        }
        this.h = lines * this.buttonHeight + (lines - 1) * this.gap;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        layout();
        if (!this.focused) {
            this.buttons.forEach(b -> b.focused = false);
        }
        if (!this.label.isEmpty()) {
            int column = labelColumn() - this.labelGap;
            d.textFit(this.label, this.x, this.y + (this.buttonHeight - 8) / 2, column, theme.palette().text());
        }
        for (ButtonComponent b : this.buttons) {
            boolean own = b.active;
            b.active = own && this.active;
            b.draw(d, theme, mx, my, this.delta);
            b.active = own;
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!this.active) {
            return super.tooltipAt(mx, my);
        }
        layout();
        for (ButtonComponent b : this.buttons) {
            List<String> lines = b.visible ? b.tooltipAt(mx, my) : null;
            if (lines != null) {
                return lines;
            }
        }
        return this.tooltip;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.visible || !this.active || !isOver(mx, my)) {
            return false;
        }
        layout();
        for (ButtonComponent b : List.copyOf(this.buttons)) {
            if (b.visible && b.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean any = false;
        for (ButtonComponent b : this.buttons) {
            any |= b.mouseReleased(mx, my, button);
        }
        return any;
    }

    @Override
    public List<BaseComponent> stops() {
        // the row may have moved since its last draw (a scroll box moves only the row), so its buttons are placed again
        layout();
        List<BaseComponent> stops = new ArrayList<>();
        for (ButtonComponent b : this.buttons) {
            if (b.visible && b.active) {
                stops.addAll(b.stops());
            }
        }
        return stops;
    }

    @Override
    public void tick() {
        for (ButtonComponent b : List.copyOf(this.buttons)) {
            b.tick();
        }
    }
}
