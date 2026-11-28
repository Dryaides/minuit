package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.PressStyle;
import dev.dryaides.minuit.theme.Theme;
import java.util.List;
import java.util.function.Consumer;

/**
 * A box to tick, with a label, and a third "some of them" state that {@link ToggleComponent} has no way to
 * show: use it above a list of options to tell that only part of the list is on.
 *
 * <pre>{@code
 * CheckboxComponent all = add(new CheckboxComponent(at(new Box("all", 10, 10, 160, 12)), "Every biome", false, on -> setAll(on)));
 * all.state(CheckboxComponent.State.MIXED);
 * }</pre>
 *
 * <p>The whole box takes the click, as on a {@link ToggleComponent}: on the press, not the release. A
 * click on a mixed box turns it on, the same as a native tri-state box. In the Vanilla family it wears the
 * game's own check box for off and on. Space and Enter tick it, through the panel.
 */
public class CheckboxComponent extends BaseComponent {
    /** The three states. Only a script or your code sets {@link #MIXED}: a click never goes back to it. */
    public enum State { OFF, ON, MIXED }

    private static final int LABEL_GAP = 4;
    private static final int MIN_SIDE = 5;

    private String label;

    private final Consumer<Boolean> onChange;
    private State state;
    private boolean cut;
    private boolean chip;

    /**
     * @param box the box and label together; its height sets the box's size
     * @param label what the box stands for; may be empty
     * @param checked on or off at the start
     * @param onChange called when the player changes it, with the new value; may be null
     */
    public CheckboxComponent(Box box, String label, boolean checked, Consumer<Boolean> onChange) {
        super(box);
        this.label = label == null ? "" : label;
        this.state = checked ? State.ON : State.OFF;
        this.onChange = onChange;
    }

    public CheckboxComponent label(String label) {
        this.label = label;
        return this;
    }

    public String label() {
        return this.label;
    }

    /** The state now. */
    public State state() {
        return state;
    }

    /** Sets the state, without calling back. Null means off. */
    public CheckboxComponent state(State state) {
        this.state = state == null ? State.OFF : state;
        return this;
    }

    /** True only when fully on: a mixed box is not checked. */
    public boolean checked() {
        return state == State.ON;
    }

    /** Sets on or off, without calling back. */
    public CheckboxComponent checked(boolean checked) {
        state = checked ? State.ON : State.OFF;
        return this;
    }

    public CheckboxComponent active(boolean active) {
        super.active(active);
        return this;
    }

    @Override
    public CheckboxComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /**
     * Draws the box as a filter chip: a pill holding the label, filled in the primary colour with a check
     * before the label when on. Give it a button's height to stand in a toolbar. A mixed chip shows as off.
     */
    @Incubating
    public CheckboxComponent chip(boolean chip) {
        this.chip = chip;
        return this;
    }

    /** The width a chip needs for its label at height {@code h}, to size its box. */
    @Incubating
    public static int chipWidth(String label, int h) {
        return TextMeasure.width(label == null ? "" : label) + CHECK_W + 2 + 2 * chipPad(h);
    }

    private static int chipPad(int h) {
        return Math.max(4, h / 2);
    }

    private static final int CHECK_W = 7;
    private static final String[] CHECK = {
            "......#",
            ".....##",
            "#...##.",
            "##.##..",
            ".###...",
            "..#...."};

    private void renderChip(Draw d, Palette p, boolean lit) {
        boolean on = state == State.ON;
        int r = Math.max(0, Math.min(h / 2, 6));
        int face = !active() ? p.disabled() : on ? (lit ? p.primaryHover() : p.primary())
                : lit ? p.raisedHover() : p.raised();
        int edge = !active() ? p.disabledText() : on ? PressStyle.selectedEdge(p) : p.surfaceEdge();
        Shapes.rounded(d, x, y, w, h, r, edge);
        Shapes.rounded(d, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), face);
        int ink = !active() ? p.disabledText() : on ? p.primaryText() : p.raisedText();
        int pad = chipPad(h);
        int left = x + pad;
        if (on) {
            DataLook.art(d, CHECK, left, y + (h - CHECK.length) / 2, ink);
            left += CHECK_W + 2;
        }
        int room = x + w - pad - left;
        cut = !label.isEmpty() && TextMeasure.width(label) > room;
        if (room > 0 && !label.isEmpty()) {
            d.textFit(label, left, RowLook.textY(y, h), room, ink);
        }
    }

    private int side() {
        return Math.min(Math.min(w, h), FrameStyle.checkboxSide(h));
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        Palette p = t.palette();
        FrameStyle frame = t.frame();
        if (chip) {
            renderChip(d, p, hovered && active());
            return;
        }
        int side = side();
        if (side < MIN_SIDE) {
            cut = !label.isEmpty();
            return;
        }
        int top = y + (h - side) / 2;
        boolean lit = hovered && active();
        frame.checkbox(d, p, x, top, side, state, lit, active());
        int left = x + side + LABEL_GAP;
        int room = x + w - left;
        cut = !label.isEmpty() && TextMeasure.width(label) > room;
        if (room > 0 && !label.isEmpty() && h >= FormLook.FONT_H) {
            d.textFit(label, left, RowLook.textY(y, h), room, active() ? p.text() : p.disabledText());
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        if (tooltipLines() != null) {
            return tooltipLines();
        }
        return cut ? List.of(label) : null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return button == 0 && isOver(mx, my) && activate();
    }

    @Override
    protected boolean navigable() {
        return visible() && active() && settled();
    }

    @Override
    protected boolean activate() {
        if (!visible() || !active()) {
            return false;
        }
        BaseComponent.click();
        state = state == State.ON ? State.OFF : State.ON;
        if (onChange != null) {
            onChange.accept(state == State.ON);
        }
        return true;
    }

    @Override
    protected int focusCorner() {
        return chip ? Math.min(h / 2, 6) : 0;
    }
}
