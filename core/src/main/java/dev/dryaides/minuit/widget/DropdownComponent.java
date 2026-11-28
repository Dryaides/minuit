package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * A closed button with an arrow; a click lays its list over the panel through {@link PanelComponent#overlay}.
 * The list has group headers and entries, each with its own state and action. The list may be wider
 * than the button: it takes {@code listX} and {@code listW} from the panel.
 *
 * <p>For a plain select of a few options, {@link #of(Box, List, int, IntConsumer)} builds the entries and opens
 * the list in the {@link OverlayLayer} itself, with no panel to hand it to:
 * <pre>{@code
 * add(DropdownComponent.of(new Box("mode", 10, 30, 90, 20), List.of("Easy", "Normal", "Hard"), 1, i -> mode = i));
 * }</pre>
 */
public final class DropdownComponent extends BaseComponent {

    public enum State {
        /** In effect now: a filled mark, not clickable. */
        SELECTED,
        /** Ready: a click makes it the selection. */
        SELECTABLE,
        /** Not there yet: a click fetches it, never selects it. */
        GET,
        /** On its way: a bar, and a click calls it off. */
        DOWNLOADING,
        /** The fetch failed: a red line, a click tries again. */
        FAILED,
        /** Not available on this machine: faint, not clickable. */
        DISABLED
    }

    public sealed interface Line permits Header, Entry {
    }

    public record Header(String text) implements Line {
    }

    /**
     * @param detail   the short line after the name: a tag, a failure, a percentage
     * @param fraction how far a download got, negative when unknown
     */
    public record Entry(String name, String detail, String size, String ram, State state, float fraction,
                        List<String> tooltip, Runnable action) implements Line {
        public Entry {
            tooltip = tooltip == null ? List.of() : tooltip;
        }
    }

    public static final int LINE = 12;
    public static final int HEADER = 11;

    private String label;
    private boolean primary;
    private List<Line> lines = List.of();
    private final int listX;
    private final int listW;
    private Consumer<BaseComponent> show;
    private BaseComponent openList;
    private List<String> choices = List.of();
    private int selected = -1;
    private IntConsumer onSelect;
    private IconArt[] icons = new IconArt[0];
    private int iconSize = ItemArt.MARK;
    private IntSupplier marked;

    /**
     * @param show the panel's overlay setter: the list to open it, null to close it; null for none, and the
     *             dropdown then opens its list in the {@link OverlayLayer} itself
     */
    public DropdownComponent(Box box, String label, int listX, int listW, Consumer<BaseComponent> show) {
        super(box);
        this.label = label;
        this.listX = listX;
        this.listW = listW;
        this.show = show != null ? show : open -> this.openList = open;
    }

    public DropdownComponent label(String label) {
        this.label = label;
        return this;
    }

    public String label() {
        return this.label;
    }

    public DropdownComponent primary(boolean primary) {
        this.primary = primary;
        return this;
    }

    public boolean primary() {
        return this.primary;
    }

    public DropdownComponent lines(List<Line> lines) {
        this.lines = lines;
        return this;
    }

    public List<Line> lines() {
        return this.lines;
    }

    /**
     * A plain select: one entry per label, the one at {@code selected} marked and shown on the button (none when
     * out of range). A pick shows the new label, then calls {@code onSelect} with its index. A box of width 0
     * takes {@link #closedWidth}, so no label is cut; a set width is the cap. The list is as wide as the box,
     * 80 px at least, and opens under the box.
     */
    @Incubating
    public static DropdownComponent of(Box box, List<String> labels, int selected, IntConsumer onSelect) {
        if (box.w() <= 0) {
            box = new Box(box.name(), box.x(), box.y(), closedWidth(labels), box.h());
        }
        DropdownComponent dropdown = new DropdownComponent(box, "", box.x(), Math.max(box.w(), 80), null);
        dropdown.choices = List.copyOf(labels);
        dropdown.onSelect = onSelect;
        dropdown.fill(selected);
        return dropdown;
    }

    /**
     * A 1 px line in the theme's accent under the name on line {@code index} of the open list, read on every
     * frame; -1 for none. For the value an automatic choice resolves to, beside the one chosen.
     */
    @Incubating
    public DropdownComponent marked(IntSupplier index) {
        this.marked = index;
        return this;
    }

    /** As {@link #of(Box, List, int, IntConsumer)} over values, each shown by {@code label}. */
    @Incubating
    public static <T> DropdownComponent of(Box box, List<T> values, Function<T, String> label, T selected,
                                           Consumer<T> onSelect) {
        List<T> copy = List.copyOf(values);
        List<String> labels = new ArrayList<>(copy.size());
        for (T value : copy) {
            labels.add(label.apply(value));
        }
        return of(box, labels, copy.indexOf(selected), onSelect == null ? null : i -> onSelect.accept(copy.get(i)));
    }

    /** The index picked in a dropdown built by {@code of}, -1 for none. */
    @Incubating
    public int selected() {
        return this.selected;
    }

    /** Marks the entry at {@code index} of a dropdown built by {@code of}, without calling back. */
    @Incubating
    public DropdownComponent selected(int index) {
        fill(index);
        return this;
    }

    /**
     * An icon before the name of line {@code index} of {@link #lines} (the entry's index in a dropdown built by
     * {@code of}): an item, a texture or a 16x16 glyph; null removes it, fitted into a 9 px column (or {@link #iconSize})
     * before the names. Rows stay 12 px whatever the art; only an {@link #iconSize} over 10 makes them taller.
     */
    @Incubating
    public DropdownComponent icon(int index, IconArt art) {
        if (index < 0) {
            return this;
        }
        if (this.icons.length <= index) {
            this.icons = java.util.Arrays.copyOf(this.icons, index + 1);
        }
        this.icons[index] = art;
        return this;
    }

    /** The icon column in GUI px, a layout choice (default 9); larger art shrinks to it on whole screen pixels. */
    @Incubating
    public DropdownComponent iconSize(int size) {
        this.iconSize = Math.max(1, size);
        return this;
    }

    private IconArt iconOf(int line) {
        return line < this.icons.length ? this.icons[line] : null;
    }

    private int iconColumn() {
        for (int i = 0; i < this.icons.length && i < this.lines.size(); i++) {
            if (this.icons[i] != null && this.lines.get(i) instanceof Entry) {
                return this.iconSize;
            }
        }
        return 0;
    }

    private int entryHeight() {
        int column = iconColumn();
        return column == 0 ? LINE : Math.max(LINE, column + 2);
    }

    /** This dropdown's open list height in the vanilla family, icon rows included. */
    @Incubating
    public int popupHeight() {
        return popupHeight(FrameStyles.VANILLA);
    }

    /** This dropdown's open list height in {@code frame}, icon rows included: the room to reserve for it. */
    @Incubating
    public int popupHeight(FrameStyle frame) {
        int entry = entryHeight();
        if (entry == LINE) {
            return listHeight(frame, this.lines);
        }
        Insets in = PopupList.inset(frame);
        int h = in.top() + in.bottom();
        for (Line line : this.lines) {
            h += line instanceof Header ? HEADER : entry;
        }
        return h;
    }

    DropdownComponent hostedBy(Consumer<BaseComponent> show) {
        this.show = show;
        return this;
    }

    private void fill(int at) {
        this.selected = at >= 0 && at < this.choices.size() ? at : -1;
        this.label = this.selected >= 0 ? this.choices.get(this.selected) : "";
        List<Line> entries = new ArrayList<>(this.choices.size());
        for (int i = 0; i < this.choices.size(); i++) {
            int index = i;
            entries.add(new Entry(this.choices.get(i), "", "", "", i == this.selected ? State.SELECTED : State.SELECTABLE,
                    -1F, null, () -> {
                        fill(index);
                        if (this.onSelect != null) {
                            this.onSelect.accept(index);
                        }
                    }));
        }
        this.lines = entries;
    }

    /**
     * The list's height for these lines, frame included, in the vanilla family, with {@link #LINE} rows: a dropdown
     * with icons can be taller, see {@link #popupHeight()}.
     */
    public static int listHeight(List<Line> lines) {
        return listHeight(FrameStyles.VANILLA, lines);
    }

    /**
     * The list's height for these lines in {@code frame}: the rows keep {@link PopupList#inset} on every side. Rows
     * are {@link #LINE} high; with icons use {@link #popupHeight(FrameStyle)}.
     */
    public static int listHeight(FrameStyle frame, List<Line> lines) {
        Insets in = PopupList.inset(frame);
        int h = in.top() + in.bottom();
        for (Line line : lines) {
            h += line instanceof Header ? HEADER : LINE;
        }
        return h;
    }

    @Override
    protected Box focusBox(FrameStyle frame) {
        return FrameStyle.withBleed(frame, focusBox());
    }

    @Override
    protected int focusCorner(FrameStyle frame) {
        return frame.buttonCorner();
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        int textColor;
        if (!this.active() && (theme.frame().buttonLip(this.h) > 0 || !FrameStyle.bleedOf(theme.frame()).equals(Insets.NONE))) {
            theme.frame().button(d, p, this.x, this.y, this.w, this.h, null, p.disabled(), Shapes.Relief.RAISED);
            textColor = p.disabledText();
        } else if (!this.active()) {
            Shapes.rounded(d, this.x, this.y, this.w, this.h, 3, p.wellEdge());
            Shapes.rounded(d, this.x + 1, this.y + 1, this.w - 2, this.h - 2, 2, p.disabled());
            textColor = p.disabledText();
        } else {
            int base = this.primary ? p.primary() : p.raised();
            int hover = this.primary ? p.primaryHover() : p.raisedHover();
            theme.frame().button(d, p, this.x, this.y, this.w, this.h, null, Shapes.mix(base, hover, this.hoverAnim),
                    Shapes.Relief.RAISED);
            textColor = this.primary ? p.primaryText() : Shapes.textFor(p, p.raisedText(), base);
        }
        IconArt caret = theme.mark(Icon.CARET);
        d.textIn(this.label, new Box("", this.x + TEXT_LEFT, this.y, this.w - CHROME + CARET_W - caret.width(), this.h),
                textColor);
        caret.draw(d, this.x + this.w - 5 - caret.width(), Draw.iconTop(this.y + (this.h - 8) / 2, caret.height()),
                textColor, this.active() ? 1F : 0.55F);
        BaseComponent open = this.openList;
        if (open != null) {
            open.placeOverlay(theme, FREE);
            d.overlay(open, mx, my, (on, px, py) -> open.draw(on, theme, px, py, this.delta)).keys().anchor(this)
                    .openWhile(() -> this.openList == open)
                    .onClose(() -> {
                        if (this.openList == open) {
                            this.openList = null;
                        }
                    });
        }
    }

    private static final int TEXT_LEFT = 5;
    private static final int CARET_W = Icon.CARET.glyph().width();
    private static final int CHROME = 14 + CARET_W;

    /** The closed width that shows the widest of {@code labels} whole beside the default caret. */
    @Incubating
    public static int closedWidth(List<String> labels) {
        int widest = 0;
        for (String label : labels) {
            widest = Math.max(widest, TextMeasure.width(label));
        }
        return widest + CHROME;
    }

    private static final Box FREE = new Box("", -100_000, -100_000, 200_000, 200_000);

    BaseComponent openList() {
        return this.openList;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active() || !isOver(mx, my) || button != 0) {
            return false;
        }
        return activate();
    }

    @Override
    protected boolean navigable() {
        return true;
    }

    @Override
    protected boolean activate() {
        if (!this.active()) {
            return false;
        }
        click();
        open();
        return true;
    }

    /** Opens the list with no click sound, for a demo that shows it open. */
    public void open() {
        this.show.accept(new Popup());
    }

    private static boolean clickable(Entry entry) {
        return entry.state() != State.SELECTED && entry.state() != State.DISABLED;
    }

    private final class Popup extends BaseComponent {

        private int keyed = -1;
        private Insets in = PopupList.inset(FrameStyles.VANILLA);

        @Override
        BaseComponent overlayOpener() {
            return DropdownComponent.this;
        }

        Popup() {
            super(DropdownComponent.this.listX, DropdownComponent.this.y + DropdownComponent.this.h + 1, DropdownComponent.this.listW,
                    DropdownComponent.this.popupHeight(FrameStyles.VANILLA));
        }

        /** Under the dropdown, above it when the area holds more there, and kept inside the area. */
        @Override
        protected void placeOverlay(Theme theme, Box area) {
            DropdownComponent o = DropdownComponent.this;
            Insets bleed = FrameStyle.bleedOf(theme.frame());
            this.h = o.popupHeight(theme.frame());
            int below = o.y + o.h + 1 + bleed.bottom();
            int above = o.y - 1 - bleed.top() - this.h;
            boolean up = below + this.h > area.bottom() && o.y - area.y() > area.bottom() - (o.y + o.h);
            this.y = up ? above : below;
            this.y = Math.max(area.y(), Math.min(this.y, area.bottom() - this.h));
            this.w = Math.min(o.listW, area.w());
            this.x = Math.max(area.x(), Math.min(o.listX, area.right() - this.w));
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            Palette p = theme.palette();
            this.in = PopupList.inset(theme.frame());
            this.tooltip((List<String>) null);
            theme.frame().popup(d, p, this.x, this.y, this.w, this.h);
            int y = this.y + this.in.top();
            int rh = DropdownComponent.this.entryHeight();
            int column = DropdownComponent.this.iconColumn();
            List<Line> all = DropdownComponent.this.lines;
            for (int index = 0; index < all.size(); index++) {
                Line line = all.get(index);
                if (line instanceof Header header) {
                    d.textIn(header.text(), new Box("", this.x + 8, y + 1, this.w - 12, HEADER - 1), p.textSoft());
                    y += HEADER;
                    continue;
                }
                Entry entry = (Entry) line;
                boolean over = mx >= this.x && mx < this.x + this.w && my >= y && my < y + rh;
                boolean clickable = clickable(entry);
                if (over && clickable) {
                    theme.frame().row(d, p, this.x + in.left(), y, this.w - in.left() - in.right(), rh, p.raisedHover());
                    this.tooltip(entry.tooltip().isEmpty() ? null : entry.tooltip());
                } else if (over && !entry.tooltip().isEmpty()) {
                    this.tooltip(entry.tooltip());
                }
                drawEntry(d, theme, p, entry, y, rh, column, DropdownComponent.this.iconOf(index), over && clickable);
                IntSupplier mark = DropdownComponent.this.marked;
                if (mark != null && mark.getAsInt() == index) {
                    int nameX = this.x + 20 + (column > 0 ? column + 3 : 0);
                    int under = y + (rh - LINE) / 2 + 1 + (LINE - 10) / 2 + 8;
                    int nameW = Math.min(d.width(entry.name()), this.x + 112 - nameX - 4);
                    d.fill(nameX, under, nameX + Math.max(0, nameW), under + 1, p.accent());
                }
                if (DropdownComponent.this.lines.indexOf(line) == this.keyed) {
                    theme.frame().plate(d, p, this.x + in.left() - 1, y - 1, this.w - in.left() - in.right() + 2, rh + 2, 0, p.text());
                }
                y += rh;
            }
        }

        private void drawEntry(Draw d, Theme theme, Palette p, Entry entry, int top, int rh, int column, IconArt art,
                               boolean lit) {
            int y = top + (rh - LINE) / 2;
            boolean faint = entry.state() == State.DISABLED;
            int litInk = Shapes.textFor(p, p.raisedText(), p.raisedHover());
            int text = faint ? p.textFaint() : lit ? litInk : p.text();
            int quiet = lit ? Shapes.alpha(litInk, 0xB0) : p.textFaint();
            int mark = this.x + 10;
            int my = y + LINE / 2;
            switch (entry.state()) {
                case SELECTED -> {
                    ring(d, mark, my, p.accent());
                    d.fill(mark - 1, my - 1, mark + 2, my + 2, p.accent());
                }
                case SELECTABLE -> ring(d, mark, my, lit ? litInk : p.textSoft());
                case GET -> icon(d, theme, Icon.DOWNLOAD, mark, my, p.accent());
                case DOWNLOADING -> icon(d, theme, Icon.CLOSE, mark, my, p.textSoft());
                case FAILED -> icon(d, theme, Icon.REFRESH, mark, my, p.bad());
                default -> {
                }
            }
            int nameX = this.x + 20;
            if (column > 0) {
                ItemArt.inRow(d, p, art, nameX, top, rh, column, text, !faint);
                nameX += column + 3;
            }
            int detailX = this.x + 112;
            int sizeRight = this.x + this.w - 92;
            d.textIn(entry.name(), new Box("", nameX, y + 1, detailX - nameX - 4, LINE - 2), text);
            int detailW = sizeRight - 52 - detailX;
            if (entry.state() == State.DOWNLOADING) {
                int barW = Math.min(110, detailW - 36);
                theme.frame().bar(d, p, detailX, y + 4, barW, 4, Math.max(0F, entry.fraction()), p.accent());
                d.textIn(entry.detail(), new Box("", detailX + barW + 4, y + 1, detailW - barW - 4, LINE - 2),
                        lit ? quiet : p.textSoft());
            } else {
                d.textIn(entry.detail(), new Box("", detailX, y + 1, detailW, LINE - 2),
                        entry.state() == State.FAILED ? p.bad() : quiet);
            }
            d.textFitRight(entry.size(), sizeRight, y + 3, 48, quiet);
            d.textFitRight(entry.ram(), this.x + this.w - 6, y + 3, 80, quiet);
        }

        private void ring(Draw d, int cx, int cy, int color) {
            d.fill(cx - 2, cy - 3, cx + 3, cy - 2, color);
            d.fill(cx - 2, cy + 3, cx + 3, cy + 4, color);
            d.fill(cx - 3, cy - 2, cx - 2, cy + 3, color);
            d.fill(cx + 3, cy - 2, cx + 4, cy + 3, color);
        }

        private void icon(Draw d, Theme theme, Icon icon, int cx, int cy, int color) {
            IconArt drawn = theme.mark(icon);
            drawn.draw(d, cx - drawn.width() / 2, cy - drawn.height() / 2, color, 1F);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            int y = this.y + this.in.top();
            int rh = DropdownComponent.this.entryHeight();
            for (Line line : DropdownComponent.this.lines) {
                int h = line instanceof Header ? HEADER : rh;
                if (line instanceof Entry entry && my >= y && my < y + h) {
                    pick(entry);
                    return true;
                }
                y += h;
            }
            return true;
        }

        private void pick(Entry entry) {
            switch (entry.state()) {
                case SELECTABLE -> {
                    click();
                    DropdownComponent.this.show.accept(null);
                    entry.action().run();
                }
                case GET, DOWNLOADING, FAILED -> {
                    click();
                    entry.action().run();
                }
                default -> {
                }
            }
        }

        @Override
        public boolean keyPressed(InputKey key, boolean shift) {
            int dir = key == InputKey.UP ? -1 : key == InputKey.DOWN ? 1 : 0;
            List<Line> lines = DropdownComponent.this.lines;
            if (dir == 0 || lines.isEmpty()) {
                return false;
            }
            int at = this.keyed;
            for (int i = 0; i < lines.size(); i++) {
                at = Math.floorMod(at < 0 && dir < 0 ? -1 : at + dir, lines.size());
                if (lines.get(at) instanceof Entry entry && clickable(entry)) {
                    this.keyed = at;
                    return true;
                }
            }
            return true;
        }

        @Override
        protected boolean activate() {
            List<Line> lines = DropdownComponent.this.lines;
            if (this.keyed >= 0 && this.keyed < lines.size() && lines.get(this.keyed) instanceof Entry entry) {
                pick(entry);
                return true;
            }
            return false;
        }
    }
}
