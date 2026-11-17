package dev.dryaides.minuit;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * A settings page: a rail of tabs on the left, the rows of the shown tab on the right, and a header with the
 * "Undo changes (n)" and "Changed (n)" chips. The mod declares its tabs and rows once; the panel turns the rows of the
 * shown tab into widgets and writes every change at once through the {@link Setting}s.
 *
 * <pre>{@code
 * SettingsModel model = new SettingsModel();
 * Setting<Boolean> sounds = model.add(Setting.of("sounds", true, cfg::sounds, cfg::sounds));
 * Setting<Integer> volume = model.add(Setting.of("volume", 80, cfg::volume, cfg::volume));
 * model.onChange(cfg::save).begin();
 * SettingsPanel page = new SettingsPanel(theme, words, SettingsPanel.left(w), SettingsPanel.top(h), model, "My mod",
 *         this::onClose, null)
 *         .railHeading("GENERAL")
 *         .tab("sound", Icon.SPEAKER, "Sound")
 *         .toggle(sounds, "Interface sounds", "A click on every button")
 *         .slider(volume, "Volume", null, 0, 100, 5, v -> v + " %").enabledWhen(sounds::get);
 * }</pre>
 *
 * <p>The host calls {@link SettingsModel#begin()} when the screen opens, not the panel: a panel rebuilt on the same
 * model (after a theme pick, a resize) keeps the snapshot, the tab and the scroll.
 *
 * <p>A row is INLINE when its control fits in 55 % of the row, STACKED otherwise. Rows of other tabs are not built
 * until their tab shows. A reset, an undo or a reset of every row rebuilds the shown rows, so each control shows the
 * restored value; a change made through a control only refreshes the counts, the badges and the greyed rows.
 */
@Incubating
public class SettingsPanel extends PanelComponent {

    public static final int WIDTH = 376;
    public static final int HEIGHT = 240;
    /** The width of the rail of tabs: a 48 px label (Advanced, Affichage) beside its icon and a one-digit badge; longer labels end in "..." with the full one as tooltip. */
    public static final int RAIL = 86;

    private static final int EDGE = 6;
    private static final int HEADER_Y = 6;
    private static final int HEADER_H = 18;
    private static final int BODY_Y = 28;
    private static final int ROW_MIN = 280;
    private static final int ROW_MAX = 340;
    private static final float INLINE_SHARE = 0.55F;
    private static final int ROW_GAP = 2;
    private static final int GROUP_GAP = 6;
    private static final int CHIP_H = 14;
    /** Vanilla's 2-row rims leave a row of face over the cap and under the shadow from 16 px; inside the 18 px header. */
    private static final int HEADER_BUTTON_H = 16;
    private static final int FIELD_H = 14;
    private static final int FOOTER_H = 12;

    private enum Kind { GROUP, ROW, BLOCK }

    /** What a row builds its control from: the box it will sit in, screen coordinates. */
    private interface Control {
        BaseComponent build(Box box);
    }

    /** One declared row; widgets are made from it each time its tab shows. */
    static final class Row {
        final Kind kind;
        final String title;
        final String description;
        final Tab tab;
        int controlW;
        int controlH;
        Control control;
        /** True for a control that draws its own title (a cycler): the row draws no text. */
        boolean bare;
        /** The settings the row edits: what its reset, its "changed" mark and the counts read. */
        final List<Setting<?>> tracked = new ArrayList<>();
        final List<String> keywords = new ArrayList<>();
        BooleanSupplier enabledWhen;
        /** A changed mark that does not come from the tracked settings (a key binding); null reads them. */
        BooleanSupplier changedWhen;
        /** A reset of its own; null resets the tracked settings. */
        Runnable resetWith;
        boolean color;
        /** Colour rows only: the "Auto" button, or null. */
        String autoLabel;
        String autoTip;
        SettingRowComponent built;

        Row(Kind kind, Tab tab, String title, String description) {
            this.kind = kind;
            this.tab = tab;
            this.title = title == null ? "" : title;
            this.description = description == null ? "" : description;
        }

        boolean changed() {
            if (this.changedWhen != null) {
                return this.changedWhen.getAsBoolean();
            }
            for (Setting<?> s : this.tracked) {
                if (!s.isDefault()) {
                    return true;
                }
            }
            return false;
        }
    }

    /** One tab of the rail and its rows. */
    static final class Tab {
        final String id;
        final String title;
        final String heading;
        final SidebarComponent.Item item;
        final List<Row> rows = new ArrayList<>();
        String badge = "";

        Tab(String id, String title, String heading, SidebarComponent.Item item) {
            this.id = id;
            this.title = title;
            this.heading = heading;
            this.item = item;
        }

        Set<Setting<?>> settings() {
            Set<Setting<?>> all = new LinkedHashSet<>();
            for (Row row : this.rows) {
                all.addAll(row.tracked);
            }
            return all;
        }
    }

    private final SettingsModel model;
    private final String title;
    private final List<Tab> tabs = new ArrayList<>();
    private final List<String> railTitles = new ArrayList<>();
    private final List<List<SidebarComponent.Item>> railItems = new ArrayList<>();
    private String heading;
    private Row last;

    private final ButtonComponent close;
    private final ButtonComponent undo;
    private final ButtonComponent changedChip;
    private final List<ButtonComponent> headerButtons = new ArrayList<>();
    private final SidebarComponent rail;
    private final ScrollComponent content;
    private TextFieldComponent search;
    private ToggleComponent masterSwitch;
    private Setting<Boolean> master;
    private String footer = "";
    /** The tab rows go to, by id; null for the last one declared. The theme page fills Display after Advanced exists. */
    String addingTo;
    /** Panel widgets that live with the shown rows (a colour row's popover) and go when they are rebuilt. */
    private final List<BaseComponent> rowExtras = new ArrayList<>();
    private boolean railStale = true;
    /** False until the first frame puts the scroll back where the model left it. */
    private boolean scrollRestored;

    /** Null for the centred panel. */
    private final FullScreen.Mode mode;
    /** The full-screen face in screen coordinates; null for the centred panel. */
    private final Box frame;
    private final HintBarComponent hints;
    private FullScreen.Look look = FullScreen.Look.NONE;
    /** The theme as the host hands it, before the look's opacity and dim; null when built already themed. */
    private Theme baseTheme;
    private final int width;
    private final int height;
    private final int railX;
    private final int bodyY;
    private final int bodyBottom;
    private final int contentX;
    private final int contentW;
    /** One cell's width; a spanning row takes {@link #lineWidth()}. */
    private final int rowW;
    private final int cols;
    private final int headerTop;
    private final int headerH;
    private final int headerRight;

    /**
     * @param model the settings; it keeps the tab, the scroll and the query across panels built on it
     * @param close the cross: closes the screen
     * @param back  the arrow: back to the page this one was opened from, or null when there is none
     */
    public SettingsPanel(Theme theme, Words words, int left, int top, SettingsModel model, String title,
                         Runnable close, Runnable back) {
        this(Layout.centred(theme, left, top), words, model, title, close, back);
    }

    /**
     * A settings page that owns the whole window: {@link FullScreen.Mode#FRAMED} keeps the rail and the rows in one
     * centred {@link #WIDTH} column, {@link FullScreen.Mode#EDGE_TO_EDGE} fills the rows into a grid of at most two
     * columns, line by line, with the rail at the group's left. The face is at the player's opacity.
     */
    @Incubating
    public static SettingsPanel fullScreen(FullScreen.Mode mode, Theme theme, Words words, int screenW, int screenH,
                                           SettingsModel model, String title, Runnable close, Runnable back) {
        SettingsPanel panel = fullScreenThemed(mode, FullScreen.theme(theme), words, screenW, screenH, model, title,
                close, back);
        panel.baseTheme = theme;
        return panel;
    }

    /**
     * This full-screen page's own defaults for face opacity, dim, blur and background; the player's settings apply
     * on top. Only for a panel made by {@link #fullScreen}.
     */
    @Incubating
    public SettingsPanel look(FullScreen.Look look) {
        if (this.mode == null) {
            throw new IllegalStateException("look: only a full-screen settings panel has a look");
        }
        this.look = Objects.requireNonNull(look, "look");
        if (this.baseTheme != null) {
            super.retheme(FullScreen.theme(this.baseTheme, look));
        }
        return this;
    }

    @Incubating
    public FullScreen.Look look() {
        return this.look;
    }

    /** {@link #fullScreen} with {@code theme} taken as it is, without the player's opacity. */
    static SettingsPanel fullScreenThemed(FullScreen.Mode mode, Theme theme, Words words, int screenW, int screenH,
                                          SettingsModel model, String title, Runnable close, Runnable back) {
        return new SettingsPanel(Layout.fullScreen(Objects.requireNonNull(mode, "mode"), theme, screenW, screenH),
                words, model, title, close, back);
    }

    private SettingsPanel(Layout l, Words words, SettingsModel model, String title, Runnable close, Runnable back) {
        super(l.theme, words, l.left, l.top);
        this.mode = l.mode;
        this.frame = l.frame;
        this.width = l.width;
        this.height = l.height;
        this.railX = l.railX;
        this.bodyY = l.bodyY;
        this.bodyBottom = l.bodyBottom;
        this.contentX = l.contentX;
        this.contentW = l.contentW;
        this.rowW = l.rowW;
        this.cols = l.cols;
        this.headerTop = l.headerTop;
        this.headerH = l.headerH;
        this.headerRight = l.headerRight;
        this.model = Objects.requireNonNull(model, "model");
        this.title = title == null ? "" : title;
        addBack(back);
        this.close = add(new ButtonComponent(at(new Box("close", this.headerRight - 19,
                this.mode == null ? 8 : this.headerTop + (this.headerH - 15) / 2, 15, 15)), "", close)
                .icon(Icon.CLOSE).style(ButtonComponent.Style.GHOST));
        this.close.tooltip(word("minuit.close", "Close"));
        this.undo = add(ButtonComponent.small(at(new Box("undo", 0, headerButtonY(), 10, HEADER_BUTTON_H)), "", this::undoChanges));
        this.undo.tooltip(word("minuit.settings.undo_tip", "Puts back every setting as it was when the page opened"));
        this.changedChip = add(ButtonComponent.small(at(new Box("changed", 0, headerButtonY(), 10, HEADER_BUTTON_H)), "", this::toggleChanged));
        this.changedChip.tooltip(word("minuit.settings.changed_tip", "Shows only the settings changed from their default"));
        this.search = add(new TextFieldComponent(at(new Box("search", this.railX, this.bodyY, RAIL, FIELD_H)), model.query,
                this::searched).onSubmit(text -> jumpFirst()).leadingIcon(Icon.SEARCH).placeholder(word("minuit.settings.search", "Search")));
        this.rail = add(new SidebarComponent(at(new Box("rail", this.railX, this.bodyY, RAIL, this.bodyBottom - this.bodyY)), this)
                .foldable(false).onSelect(this::railPicked));
        this.content = add(new ScrollComponent(at(new Box("rows", this.contentX, this.bodyY, this.contentW,
                this.bodyBottom - this.bodyY))));
        this.content.fit = false;
        this.content.bottomRoom = 4;
        this.hints = this.mode == null ? null
                : add(new HintBarComponent(FullScreen.hints(this.theme, this.mode, this.frame)));
        WeakReference<SettingsPanel> self = new WeakReference<>(this);
        model.watch(() -> {
            SettingsPanel panel = self.get();
            if (panel == null) {
                return false;
            }
            panel.modelChanged();
            return true;
        });
        placeRail();
        refresh();
    }

    public static int left(int screenWidth) {
        return (screenWidth - WIDTH) / 2;
    }

    public static int top(int screenHeight) {
        return (screenHeight - HEIGHT) / 2;
    }

    /** Where every box of the panel sits, in panel coordinates except {@code frame}. */
    private static final class Layout {
        Theme theme;
        FullScreen.Mode mode;
        Box frame;
        int left;
        int top;
        int width;
        int height;
        int railX;
        int bodyY;
        int bodyBottom;
        int contentX;
        int contentW;
        int rowW;
        int cols = 1;
        int headerTop = HEADER_Y;
        int headerH = HEADER_H;
        int headerRight;

        static Layout centred(Theme theme, int left, int top) {
            Layout l = new Layout();
            l.theme = theme;
            l.left = left;
            l.top = top;
            l.width = WIDTH;
            l.height = HEIGHT;
            l.headerRight = WIDTH - EDGE;
            l.railX = EDGE;
            l.bodyY = BODY_Y;
            l.bodyBottom = HEIGHT - EDGE;
            l.contentX = EDGE + RAIL + 4;
            l.contentW = WIDTH - EDGE - l.contentX;
            l.rowW = l.contentW - ScrollComponent.BAR - 2;
            return l;
        }

        static Layout fullScreen(FullScreen.Mode mode, Theme theme, int screenW, int screenH) {
            Layout l = new Layout();
            Box frame = FullScreen.frame(mode, screenW, screenH);
            Box body = FullScreen.body(frame, true);
            Box header = FullScreen.header(theme, mode, frame);
            l.theme = theme;
            l.mode = mode;
            l.frame = frame;
            l.left = frame.x();
            l.top = frame.y();
            l.width = frame.w();
            l.height = frame.h();
            l.headerTop = header.y() - frame.y();
            l.headerH = header.h();
            l.headerRight = header.right() - frame.x();
            l.bodyY = body.y() - frame.y() + 4;
            l.bodyBottom = body.bottom() - frame.y() - 2;
            int railBlock = EDGE + RAIL + 4;
            int barBlock = ScrollComponent.BAR + 2;
            int groupX;
            int cells;
            if (mode == FullScreen.Mode.FRAMED) {
                Box column = FullScreen.column(body, WIDTH);
                groupX = column.x() - frame.x();
                cells = column.w() - railBlock - barBlock - EDGE;
                l.rowW = cells;
            } else {
                int space = Math.max(0, body.w() - railBlock - barBlock - EDGE);
                Box[] columns = FullScreen.columns(new Box("space", 0, 0, space, body.h()), ROW_MIN, ROW_MAX, 2);
                l.cols = columns.length;
                l.rowW = columns[0].w();
                cells = l.cols * l.rowW + (l.cols - 1) * FullScreen.GAP;
                groupX = body.x() - frame.x() + (body.w() - (railBlock + cells + barBlock + EDGE)) / 2;
            }
            l.railX = groupX + EDGE;
            l.contentX = groupX + railBlock;
            l.contentW = cells + barBlock;
            return l;
        }
    }

    private int headerButtonY() {
        return this.headerTop + (this.headerH - HEADER_BUTTON_H) / 2;
    }

    /** A spanning row's width: every cell of the line and the gaps between them. */
    private int lineWidth() {
        return this.cols * this.rowW + (this.cols - 1) * FullScreen.GAP;
    }

    @Override
    public int width() {
        return this.width;
    }

    @Override
    public int height() {
        return this.height;
    }

    @Override
    public boolean fullScreen() {
        return this.mode != null;
    }

    /** A key cap and its verb in the full-screen hint bar, keys in {@link InputLine} syntax: a reminder, no action. */
    @Incubating
    public SettingsPanel hint(String keys, String verb) {
        if (this.hints == null) {
            throw new IllegalStateException("hint: only a full-screen settings panel has a hint bar");
        }
        this.hints.hint(keys, verb, null);
        return this;
    }

    @Override
    public void retheme(Theme theme) {
        if (this.mode == null) {
            super.retheme(theme);
            return;
        }
        this.baseTheme = theme;
        super.retheme(FullScreen.theme(theme, this.look));
    }

    @Override
    protected int headerOffset() {
        return this.mode == null ? 0 : FullScreen.headerOffset(this.mode);
    }

    public SettingsModel model() {
        return this.model;
    }

    // ---- shell ----

    /** A switch under the search field in the rail; while off, every row is greyed. */
    public SettingsPanel master(Setting<Boolean> enabled, String label) {
        this.master = Objects.requireNonNull(enabled, "enabled");
        if (this.masterSwitch != null) {
            this.widgets.remove(this.masterSwitch);
        }
        this.masterSwitch = add(new ToggleComponent(at(new Box("master", this.railX, this.bodyY, RAIL, 12)),
                label == null ? "" : label, Boolean.TRUE.equals(enabled.get()), on -> {
                    quietly(() -> enabled.set(on));
                    afterChange();
                }));
        placeRail();
        refresh();
        return this;
    }

    /** The search field over the rail; shown by default. */
    public SettingsPanel search(boolean shown) {
        this.search.visible = shown;
        if (!shown && !this.model.query.isEmpty()) {
            this.model.query = "";
            this.search.setText("");
        }
        placeRail();
        return this;
    }

    /** A button in the header, left of the cross: "Apply everywhere", "Demo". */
    public SettingsPanel headerButton(String label, String tooltip, Runnable run) {
        ButtonComponent button = add(ButtonComponent.small(at(new Box("header button", 0, headerButtonY(), 10, HEADER_BUTTON_H)), label, run));
        if (tooltip != null && !tooltip.isEmpty()) {
            button.tooltip(tooltip);
        }
        this.headerButtons.add(button);
        placeHeader();
        return this;
    }

    /** Faint text at the rail's foot, such as a version. */
    public SettingsPanel footer(String text) {
        this.footer = text == null ? "" : text;
        placeRail();
        return this;
    }

    // ---- structure ----

    /** A group title in the rail ("LOOK", "MORE") over the tabs declared after it. */
    public SettingsPanel railHeading(String text) {
        this.heading = text == null ? "" : text;
        this.railTitles.add(this.heading);
        this.railItems.add(new ArrayList<>());
        this.railStale = true;
        return this;
    }

    /** A rail entry with its title only; a rail with no icon at all starts its titles at the rail's left edge. */
    @Incubating
    public SettingsPanel tab(String id, String title) {
        return tab(id, SidebarComponent.Item.of(title), title);
    }

    public SettingsPanel tab(String id, Icon icon, String title) {
        return tab(id, SidebarComponent.Item.of(title).icon(icon), title);
    }

    public SettingsPanel tab(String id, IconArt icon, String title) {
        return tab(id, SidebarComponent.Item.of(title).iconArt(icon), title);
    }

    private SettingsPanel tab(String id, SidebarComponent.Item item, String title) {
        Objects.requireNonNull(id, "id");
        for (Tab tab : this.tabs) {
            if (tab.id.equals(id)) {
                throw new IllegalArgumentException("duplicate tab id " + id);
            }
        }
        if (this.railItems.isEmpty()) {
            this.railTitles.add(null);
            this.railItems.add(new ArrayList<>());
        }
        Tab tab = new Tab(id, title == null ? "" : title, this.heading, item);
        this.tabs.add(tab);
        this.railItems.get(this.railItems.size() - 1).add(item);
        this.railStale = true;
        this.last = null;
        if (this.model.tab() == null) {
            this.model.tab(id);
        }
        rebuildContent();
        return this;
    }

    /** A header row inside the tab. */
    public SettingsPanel group(String title) {
        return row(new Row(Kind.GROUP, currentTab("group"), title, null));
    }

    // ---- rows ----

    public SettingsPanel toggle(Setting<Boolean> s, String title, String desc) {
        Row row = setting(s, title, desc, ToggleComponent.SWITCH, 12);
        row.control = box -> new ToggleComponent(box, "", Boolean.TRUE.equals(s.get()), on -> write(s, on));
        return row(row);
    }

    /** @param format the value as the slider shows it, or null for the number */
    public SettingsPanel slider(Setting<Integer> s, String title, String desc, int min, int max, int step,
                                IntFunction<String> format) {
        Row row = setting(s, title, desc, 120, 12);
        row.control = box -> {
            SliderComponent slider = new SliderComponent(box, min, max, intOf(s, min), v -> write(s, v)).step(step);
            return format == null ? slider : slider.label(format);
        };
        return row(row);
    }

    /**
     * A slider over {@code min} to {@code max} in steps of {@code step}; a value off the steps snaps to the nearest.
     * @param format the value as the slider shows it, or null for the number with two decimals at most
     */
    @Incubating
    public SettingsPanel slider(Setting<Float> s, String title, String desc, float min, float max, float step,
                                Function<Float, String> format) {
        float unit = step > 0 ? step : (max - min) / 100F;
        int last = Math.max(1, Math.round((max - min) / unit));
        IntFunction<Float> at = i -> i >= last ? max : min + i * unit;
        Function<Float, String> shown = format != null ? format
                : v -> new java.math.BigDecimal(Float.toString(v)).setScale(2, java.math.RoundingMode.HALF_UP)
                        .stripTrailingZeros().toPlainString();
        Row row = setting(s, title, desc, 120, 12);
        row.control = box -> {
            Float now = s.get();
            int index = Math.max(0, Math.min(last, Math.round(((now == null ? min : now) - min) / unit)));
            return new SliderComponent(box, 0, last, index, i -> write(s, at.apply(i))).label(i -> shown.apply(at.apply(i)));
        };
        return row(row);
    }

    /** A slider with a label under each notch ("Low", "Mid", "High"). */
    public SettingsPanel steps(Setting<Integer> s, String title, String desc, int min, int max, int step,
                               IntFunction<String> notch) {
        Row row = setting(s, title, desc, 120, 20);
        row.control = box -> new SliderComponent(box, min, max, intOf(s, min), v -> write(s, v)).step(step)
                .notches(notch);
        return row(row);
    }

    /** Segmented buttons, one per label; the value is the index. */
    public SettingsPanel choice(Setting<Integer> s, String title, String desc, String... labels) {
        List<String> names = List.of(labels);
        Row row = setting(s, title, desc, segmentsWidth(names), CHIP_H);
        row.control = box -> segments(box, names, intOf(s, 0), i -> write(s, i));
        return row(row);
    }

    /**
     * Segmented buttons, one per constant, labelled by {@code label}; when they would not fit beside the title they
     * become a {@link DropdownComponent#of dropdown} instead.
     */
    public <E extends Enum<E>> SettingsPanel choice(Setting<E> s, String title, String desc, Function<E, String> label) {
        E[] values = s.defaultValue().getDeclaringClass().getEnumConstants();
        List<String> names = new ArrayList<>(values.length);
        for (E value : values) {
            names.add(label.apply(value));
        }
        int segmentsW = segmentsWidth(names);
        if (this.rowW > 0 && segmentsW > (int) (this.rowW * INLINE_SHARE)) {
            Row row = setting(s, title, desc, dropdownWidth(names), CHIP_H);
            row.control = box -> {
                E now = s.get();
                return DropdownComponent.of(box, names, now == null ? 0 : now.ordinal(), i -> write(s, values[i]))
                        .hostedBy(open -> this.overlay = open);
            };
            return row(row);
        }
        Row row = setting(s, title, desc, segmentsW, CHIP_H);
        row.control = box -> {
            E now = s.get();
            return segments(box, names, now == null ? 0 : now.ordinal(), i -> write(s, values[i]));
        };
        return row(row);
    }

    /** A full-width "Title: option" line with arrows; each option's description shows under it. */
    public SettingsPanel cycler(Setting<Integer> s, String title, List<CyclerRowComponent.Option> options) {
        List<CyclerRowComponent.Option> shown = new ArrayList<>(options.size());
        for (CyclerRowComponent.Option o : options) {
            shown.add(new CyclerRowComponent.Option(title == null || title.isEmpty() ? o.title() : title + ": " + o.title(),
                    o.description()));
        }
        Row row = new Row(Kind.ROW, currentTab("cycler"), "", "");
        row.tracked.add(s);
        row.keywords.add(title == null ? "" : title);
        row.bare = true;
        row.controlW = this.rowW;
        row.controlH = 24;
        row.control = box -> new CyclerRowComponent(box, shown, intOf(s, 0), i -> write(s, i));
        return row(row);
    }

    public SettingsPanel dropdown(Setting<Integer> s, String title, String desc, List<String> labels) {
        List<String> names = List.copyOf(labels);
        Row row = setting(s, title, desc, dropdownWidth(names), CHIP_H);
        row.control = box -> DropdownComponent.of(box, names, intOf(s, 0), i -> write(s, i))
                .hostedBy(open -> this.overlay = open);
        return row(row);
    }

    /** Swatches, the current colour and "Pick..." for any colour; {@link #autoColor} adds "Auto". */
    public SettingsPanel color(Setting<Integer> s, String title, String desc, int[] swatches) {
        int[] colours = swatches == null ? new int[0] : swatches.clone();
        Row row = setting(s, title, desc, colorWidth(colours.length, null), CHIP_H);
        row.color = true;
        row.control = box -> colorControl(box, s, colours, row);
        return row(row);
    }

    public SettingsPanel text(Setting<String> s, String title, String desc) {
        Row row = setting(s, title, desc, 120, FIELD_H);
        row.control = box -> new TextFieldComponent(box, s.get() == null ? "" : s.get(), v -> write(s, v));
        return row(row);
    }

    /**
     * A key binding field. The binding is the value and keeps its own default: the row's reset and changed mark read
     * {@link KeyBinding#isDefault()}, and every bind tells the model through {@link Setting#set}.
     */
    public SettingsPanel keybind(Setting<KeyBinding> s, String title, String desc) {
        Row row = setting(s, title, desc, 110, FIELD_H);
        row.changedWhen = () -> s.get() != null && !s.get().isDefault();
        row.resetWith = () -> {
            KeyBinding binding = s.get();
            if (binding != null) {
                binding.reset();
                s.set(binding);
            }
        };
        row.control = box -> new KeybindFieldComponent(box, this.words, s.get()).onChange(() -> write(s, s.get()));
        return row(row);
    }

    /** A button that runs {@code run}; no setting. */
    public SettingsPanel action(String title, String desc, String button, Runnable run) {
        Row row = new Row(Kind.ROW, currentTab("action"), title, desc);
        String label = button == null ? "" : button;
        row.controlW = TextMeasure.width(label) + 16;
        row.controlH = CHIP_H;
        row.control = box -> ButtonComponent.small(box, label, run);
        return row(row);
    }

    /**
     * A control of the mod's own: {@code control} gets the box it sits in, right of the text at most 55 % wide, or
     * under the text when it comes back wider. Say what it edits with {@link #tracks}.
     */
    public SettingsPanel custom(String title, String desc, int height, Function<Box, BaseComponent> control) {
        Objects.requireNonNull(control, "control");
        Row row = new Row(Kind.ROW, currentTab("custom"), title, desc);
        row.controlH = Math.max(1, height);
        row.controlW = -1;
        row.control = control::apply;
        return row(row);
    }

    /** Full width, no title: a card grid. Say what it edits with {@link #tracks}. */
    public SettingsPanel block(int height, Function<Box, BaseComponent> content) {
        Objects.requireNonNull(content, "content");
        Row row = new Row(Kind.BLOCK, currentTab("block"), "", "");
        row.bare = true;
        row.controlW = this.rowW;
        row.controlH = Math.max(1, height);
        row.control = content::apply;
        return row(row);
    }

    // ---- modifiers on the row added last ----

    /** Extra words the search finds the last row by. */
    public SettingsPanel keywords(String... words) {
        last("keywords").keywords.addAll(Arrays.asList(words));
        return this;
    }

    /** Greys the last row until {@code on} is true; checked after every change. */
    public SettingsPanel enabledWhen(BooleanSupplier on) {
        last("enabledWhen").enabledWhen = on;
        refresh();
        return this;
    }

    /** Colour rows only: an "Auto" button that puts the setting back to its default. */
    public SettingsPanel autoColor(String label, String desc) {
        Row row = last("autoColor");
        if (!row.color || row.autoLabel != null) {
            throw new IllegalStateException("autoColor follows a color row");
        }
        row.autoLabel = label == null ? "" : label;
        row.autoTip = desc;
        row.controlW += TextMeasure.width(row.autoLabel) + 12 + 3;
        rebuildContent();
        return this;
    }

    /** Custom and block rows: the settings they edit, for the counts, the reset glyph and the "Changed" filter. */
    public SettingsPanel tracks(Setting<?>... settings) {
        Row row = last("tracks");
        for (Setting<?> s : settings) {
            if (!row.tracked.contains(s)) {
                row.tracked.add(s);
            }
        }
        rebuildContent();
        return this;
    }

    // ---- search and filter (lot D) ----

    /** Rows shown by the last {@link #results()}, in order; empty when a tab shows. */
    private final List<Row> shownResults = new ArrayList<>();
    /** True while the panel itself writes to the model: it rebuilds on its own then. */
    private boolean writing;

    /**
     * The rows that replace the tab while a query is typed or the "Changed" filter is on, or null to show the tab.
     * One header per tab. A query ranks title, then keywords, then description, then tab title with
     * {@link TextMatch}; the tabs come in the order of their best match. The filter keeps declared order.
     */
    List<BaseComponent> results() {
        this.shownResults.clear();
        String wanted = TextMatch.foldQuery(this.model.query == null ? "" : this.model.query.trim());
        boolean searching = !wanted.isEmpty();
        if (!searching && !this.model.changedOnly) {
            return null;
        }
        List<Row> matches = new ArrayList<>();
        if (searching) {
            List<Row> candidates = new ArrayList<>();
            for (Tab tab : this.tabs) {
                for (Row row : tab.rows) {
                    if (row.kind == Kind.ROW && (!this.model.changedOnly || row.changed())) {
                        candidates.add(row);
                    }
                }
            }
            long[] ranks = new long[candidates.size()];
            int count = 0;
            for (int i = 0; i < candidates.size(); i++) {
                long rank = rankRow(candidates.get(i), wanted);
                if (rank != TextMatch.NONE) {
                    ranks[count++] = rank | i;
                }
            }
            Arrays.sort(ranks, 0, count);
            List<Tab> done = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Tab tab = candidates.get((int) (ranks[i] & TextMatch.INDEX_MASK)).tab;
                if (done.contains(tab)) {
                    continue;
                }
                done.add(tab);
                for (int k = i; k < count; k++) {
                    Row row = candidates.get((int) (ranks[k] & TextMatch.INDEX_MASK));
                    if (row.tab == tab) {
                        matches.add(row);
                    }
                }
            }
        } else {
            for (Tab tab : this.tabs) {
                for (Row row : tab.rows) {
                    if (row.kind == Kind.ROW && row.changed()) {
                        matches.add(row);
                    }
                }
            }
        }
        List<Row> lines = new ArrayList<>();
        Tab current = null;
        for (Row row : matches) {
            if (row.tab != current) {
                current = row.tab;
                lines.add(new Row(Kind.GROUP, current, current.title, ""));
            }
            lines.add(row);
        }
        this.shownResults.addAll(matches);
        if (matches.isEmpty()) {
            lines.add(new Row(Kind.GROUP, null, word("minuit.settings.no_match", "No setting matches"), ""));
        }
        return place(lines);
    }

    /**
     * Builds {@code rows} into the grid line by line: cells left to right, a new line when the line is full; a group
     * header, a block and a bare row span their own line. A line is as tall as its tallest row.
     */
    private List<BaseComponent> place(List<Row> rows) {
        List<BaseComponent> built = new ArrayList<>();
        int y = this.content.y + 2;
        int cell = 0;
        int lineH = 0;
        for (Row row : rows) {
            boolean span = row.kind != Kind.ROW || row.bare;
            if (cell > 0 && (span || cell == this.cols)) {
                y += lineH + ROW_GAP;
                cell = 0;
                lineH = 0;
            }
            if (row.kind == Kind.GROUP && !built.isEmpty()) {
                y += GROUP_GAP;
            }
            int x = this.content.x + 2 + cell * (this.rowW + FullScreen.GAP);
            SettingRowComponent widget = buildRow(row, x, y, span ? lineWidth() : this.rowW);
            built.add(widget);
            lineH = Math.max(lineH, widget.h);
            cell = span ? this.cols : cell + 1;
        }
        return built;
    }

    private static long rankRow(Row row, String wanted) {
        long rank = TextMatch.rank(TextMatch.fold(row.title).text, wanted);
        if (rank != TextMatch.NONE) {
            return rank;
        }
        for (String keyword : row.keywords) {
            String folded = TextMatch.fold(keyword).text;
            if (folded.contains(wanted)) {
                return TextMatch.rankOf(TextMatch.KEYWORD, folded.startsWith(wanted) ? 0 : 1);
            }
        }
        int at = TextMatch.fold(row.description).text.indexOf(wanted);
        if (at >= 0) {
            return TextMatch.rankOf(TextMatch.KEYWORD + 1, at);
        }
        at = TextMatch.fold(row.tab.title).text.indexOf(wanted);
        return at >= 0 ? TextMatch.rankOf(TextMatch.KEYWORD + 2, at) : TextMatch.NONE;
    }

    private void searched(String text) {
        this.model.query = text == null ? "" : text;
        this.content.setScroll(0);
        rebuildContent();
    }

    private void toggleChanged() {
        this.model.changedOnly = !this.model.changedOnly;
        this.content.setScroll(0);
        rebuildContent();
        refresh();
    }

    private void jumpFirst() {
        if (!this.shownResults.isEmpty()) {
            jump(this.shownResults.get(0));
        }
    }

    /** Leaves the results: opens the row's tab, scrolls the row into view and rings it. */
    private void jump(Row row) {
        this.model.query = "";
        this.search.setText("");
        this.model.changedOnly = false;
        this.model.tab(row.tab.id);
        this.content.setScroll(0);
        this.railStale = true;
        rebuildContent();
        SettingRowComponent built = row.built;
        if (built != null) {
            this.content.reveal(new Box("row", built.x, built.y, built.w, built.h));
            built.flash();
        }
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (key == InputKey.ESCAPE && this.overlay == null && !this.model.query.isEmpty()) {
            this.model.query = "";
            this.search.setText("");
            this.content.setScroll(0);
            rebuildContent();
            return true;
        }
        return super.keyPressed(key, shift) || this.hints != null && this.hints.press(key);
    }

    @Override
    public boolean charTyped(int codepoint) {
        return super.charTyped(codepoint) || this.hints != null && this.hints.typed(codepoint);
    }

    /** Full screen, the wheel anywhere over the body scrolls the rows, as over vanilla's single options list. */
    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (super.mouseScrolled(mx, my, amount)) {
            return true;
        }
        if (this.mode == null || popupOpen()) {
            return false;
        }
        Box body = FullScreen.body(this.frame, true);
        if (mx < body.x() || mx >= body.right() || my < body.y() || my >= body.bottom()) {
            return false;
        }
        double y = Math.max(this.content.y, Math.min(this.content.y + this.content.h - 1, my));
        return this.content.mouseScrolled(this.content.x + 1, y, amount);
    }

    /** A click on the text of a result jumps to it; a click on its control or its reset acts as usual. */
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && this.overlay == null && !this.shownResults.isEmpty()
                && my >= this.content.y && my < this.content.y + this.content.h) {
            for (Row row : this.shownResults) {
                SettingRowComponent built = row.built;
                if (built == null || row.bare || mx < built.x || mx >= built.x + built.w
                        || my < built.y || my >= built.y + built.h) {
                    continue;
                }
                boolean text = built.shape() == SettingRowComponent.Shape.STACKED
                        ? my < built.y + 4 + SettingRowComponent.TEXT_BLOCK
                        : mx < built.x + built.w * (1 - INLINE_SHARE);
                if (text) {
                    jump(row);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    /** An outside change (the mod, a command): the shown controls read the model again. */
    private void modelChanged() {
        if (this.writing) {
            return;
        }
        rebuildContent();
        afterChange();
    }

    private void quietly(Runnable action) {
        boolean before = this.writing;
        this.writing = true;
        try {
            action.run();
        } finally {
            this.writing = before;
        }
    }

    // ---- state ----

    private Row setting(Setting<?> s, String title, String desc, int controlW, int controlH) {
        Objects.requireNonNull(s, "setting");
        Row row = new Row(Kind.ROW, currentTab("row"), title, desc);
        row.tracked.add(s);
        row.controlW = controlW;
        row.controlH = controlH;
        return row;
    }

    private SettingsPanel row(Row row) {
        row.tab.rows.add(row);
        this.last = row;
        if (row.tab == shownTab()) {
            rebuildContent();
        }
        refresh();
        return this;
    }

    private Tab currentTab(String what) {
        if (this.tabs.isEmpty()) {
            throw new IllegalStateException(what + " needs a tab(...) first");
        }
        for (Tab tab : this.tabs) {
            if (tab.id.equals(this.addingTo)) {
                return tab;
            }
        }
        return this.tabs.get(this.tabs.size() - 1);
    }

    private Row last(String what) {
        if (this.last == null) {
            throw new IllegalStateException(what + " follows a row");
        }
        return this.last;
    }

    /** The tab the model points at, or the first one. */
    Tab shownTab() {
        for (Tab tab : this.tabs) {
            if (tab.id.equals(this.model.tab())) {
                return tab;
            }
        }
        return this.tabs.isEmpty() ? null : this.tabs.get(0);
    }

    List<Tab> tabs() {
        return this.tabs;
    }

    private <T> void write(Setting<T> s, T value) {
        quietly(() -> s.set(value));
        afterChange();
    }

    private void undoChanges() {
        quietly(this.model::undoChanges);
        rebuildContent();
        afterChange();
    }

    private void reset(Row row) {
        quietly(() -> {
            if (row.resetWith != null) {
                row.resetWith.run();
            } else {
                for (Setting<?> s : row.tracked) {
                    this.model.reset(s);
                }
            }
        });
        rebuildContent();
        afterChange();
    }

    /** After any change: what greys, the counts, the badges. */
    private void afterChange() {
        if (this.masterSwitch != null && this.master != null) {
            this.masterSwitch.value = Boolean.TRUE.equals(this.master.get());
        }
        if (this.model.changedOnly && this.model.changedFromDefault() == 0) {
            this.model.changedOnly = false;
            rebuildContent();
        }
        refresh();
    }

    private void refresh() {
        boolean on = this.master == null || Boolean.TRUE.equals(this.master.get());
        for (Tab tab : this.tabs) {
            for (Row row : tab.rows) {
                if (row.built != null) {
                    row.built.active = on && (row.enabledWhen == null || row.enabledWhen.getAsBoolean());
                    row.built.changed(row.changed());
                }
            }
        }
        int undoCount = this.model.changesSinceBegin();
        this.undo.label = word("minuit.settings.undo", "Undo changes (%s)", undoCount);
        this.undo.visible = undoCount > 0;
        int changed = this.model.changedFromDefault();
        this.changedChip.label = word("minuit.settings.changed", "Changed (%s)", changed);
        this.changedChip.visible = changed > 0;
        this.changedChip.style(this.model.changedOnly ? ButtonComponent.Style.PRIMARY : ButtonComponent.Style.RAISED);
        refreshBadges();
        placeHeader();
    }

    private void refreshBadges() {
        boolean moved = this.railStale;
        for (Tab tab : this.tabs) {
            int n = 0;
            for (Setting<?> s : tab.settings()) {
                if (!s.isDefault()) {
                    n++;
                }
            }
            String badge = n > 0 ? Integer.toString(n) : "";
            if (!badge.equals(tab.badge)) {
                tab.item.badge(badge, SidebarComponent.Tone.PRIMARY);
                tab.badge = badge;
                // the sidebar caches its rows; handing the groups again redraws the badge
                moved = true;
            }
        }
        if (moved) {
            List<SidebarComponent.Group> groups = new ArrayList<>(this.railItems.size());
            for (int i = 0; i < this.railItems.size(); i++) {
                groups.add(SidebarComponent.Group.of(this.railTitles.get(i), this.railItems.get(i)));
            }
            this.rail.groups(groups);
            Tab shown = shownTab();
            this.rail.select(shown == null ? null : shown.item);
            this.railStale = false;
        }
    }

    private void railPicked(SidebarComponent.Item item) {
        for (Tab tab : this.tabs) {
            if (tab.item == item && !tab.id.equals(this.model.tab())) {
                this.model.tab(tab.id);
                this.model.scroll = 0;
                this.content.setScroll(0);
                rebuildContent();
                refresh();
                return;
            }
        }
    }

    // ---- building ----

    /** Turns the shown tab's rows, or the search results, into the scroll's children. */
    void rebuildContent() {
        for (Tab tab : this.tabs) {
            for (Row row : tab.rows) {
                row.built = null;
            }
        }
        this.widgets.removeAll(this.rowExtras);
        this.rowExtras.clear();
        if (this.overlay != null) {
            this.overlay = null;
        }
        List<BaseComponent> shown = results();
        if (shown == null) {
            Tab tab = shownTab();
            shown = tab == null ? new ArrayList<>() : place(tab.rows);
        }
        this.content.replaceChildren(shown);
        refresh();
    }

    /** Builds the widget of one row with its top left at {@code x, y}, unscrolled screen coordinates. */
    SettingRowComponent buildRow(Row row, int x, int y) {
        return buildRow(row, x, y, this.rowW);
    }

    private SettingRowComponent buildRow(Row row, int x, int y, int width) {
        SettingRowComponent built;
        if (row.kind == Kind.GROUP) {
            built = new SettingRowComponent(new Box("group", x, y, width,
                    SettingRowComponent.heightFor(SettingRowComponent.Shape.HEADER, !row.description.isEmpty(), 0)),
                    row.title, row.description, null).shape(SettingRowComponent.Shape.HEADER);
        } else {
            boolean resettable = !row.tracked.isEmpty() || row.resetWith != null;
            int slot = resettable ? SettingRowComponent.RESET + 6 : 0;
            int cap = (int) (width * INLINE_SHARE);
            int wanted = row.controlW < 0 ? cap : row.controlW;
            SettingRowComponent.Shape shape = row.bare || wanted > cap
                    ? SettingRowComponent.Shape.STACKED : SettingRowComponent.Shape.INLINE;
            int h;
            Box box;
            if (row.bare) {
                h = SettingRowComponent.heightBare(row.controlH);
                box = new Box("control", x, y + 4, width - slot, row.controlH);
            } else if (shape == SettingRowComponent.Shape.INLINE) {
                h = SettingRowComponent.heightFor(shape, !row.description.isEmpty(), row.controlH);
                box = new Box("control", x + width - slot - wanted, y + (h - row.controlH) / 2, wanted, row.controlH);
            } else {
                h = SettingRowComponent.heightFor(shape, !row.description.isEmpty(), row.controlH);
                int textH = row.description.isEmpty() ? 8 : SettingRowComponent.TEXT_BLOCK;
                box = new Box("control", x, y + 4 + textH + 6, width, row.controlH);
            }
            BaseComponent control = row.control.build(box);
            if (row.controlW < 0 && control != null && control.w > cap) {
                shape = SettingRowComponent.Shape.STACKED;
                h = SettingRowComponent.heightFor(shape, !row.description.isEmpty(), row.controlH);
            }
            built = new SettingRowComponent(new Box("row", x, y, width, h), row.title, row.description, control)
                    .shape(shape);
            if (resettable) {
                built.onReset(() -> reset(row))
                        .resetTip(word("minuit.settings.reset", "Reset to default"));
            }
        }
        if (this.words != null) {
            built.words(this.words);
        }
        row.built = built;
        return built;
    }

    private ToggleGroupComponent segments(Box box, List<String> names, int at,
                                          java.util.function.IntConsumer pick) {
        Set<Integer> on = new LinkedHashSet<>();
        if (at >= 0 && at < names.size()) {
            on.add(at);
        }
        ToggleGroupComponent group = new ToggleGroupComponent(box, names, ToggleGroupComponent.Mode.SINGLE, on, picked -> {
            if (!picked.isEmpty()) {
                pick.accept(picked.iterator().next());
            }
        });
        group.required(true);
        return group;
    }

    private static int dropdownWidth(List<String> names) {
        return Math.min(Math.max(20, DropdownComponent.closedWidth(names)), 140);
    }

    private static int segmentsWidth(List<String> names) {
        int w = 0;
        for (String name : names) {
            w += TextMeasure.width(name) + 10;
        }
        return w;
    }

    private static int colorWidth(int swatches, String auto) {
        int w = swatches == 0 ? 0 : swatches * (SwatchPickerComponent.SIDE + 3) - 3 + 2 + 3;
        w += CHIP_H + 3 + TextMeasure.width("Pick...") + 12;
        if (auto != null) {
            w += TextMeasure.width(auto) + 12 + 3;
        }
        return w;
    }

    /** [Auto] [swatches] [current] [Pick...], the picker in a popover under "Pick...". */
    private BaseComponent colorControl(Box box, Setting<Integer> s, int[] colours, Row row) {
        Strip strip = new Strip(box);
        int now = intOf(s, 0);
        SwatchPickerComponent[] swatches = new SwatchPickerComponent[1];
        ColorPickerComponent[] picker = new ColorPickerComponent[1];
        java.util.function.IntConsumer pick = argb -> {
            write(s, argb);
            if (swatches[0] != null) {
                swatches[0].select(indexOf(colours, argb));
            }
            if (picker[0] != null && picker[0].color() != argb) {
                picker[0].setColor(argb);
            }
        };
        if (row.autoLabel != null) {
            ButtonComponent auto = ButtonComponent.small(new Box("auto", 0, 0, TextMeasure.width(row.autoLabel) + 12, CHIP_H),
                    row.autoLabel, () -> pick.accept(intOf(s.defaultValue(), 0)));
            if (row.autoTip != null && !row.autoTip.isEmpty()) {
                auto.tooltip(row.autoTip);
            }
            strip.add(auto);
        }
        if (colours.length > 0) {
            swatches[0] = strip.add(new SwatchPickerComponent(new Box("swatches", 0, 0, 0, 0), colours,
                    indexOf(colours, now), i -> pick.accept(colours[i])).columns(colours.length));
        }
        ColorPickerComponent colorPicker = new ColorPickerComponent(new Box("picker", 0, 0, 140, 0), now, pick);
        colorPicker.h = colorPicker.height();
        picker[0] = colorPicker;
        String pickLabel = word("minuit.settings.pick", "Pick...");
        PopoverComponent[] popover = new PopoverComponent[1];
        ButtonComponent pickButton = ButtonComponent.small(new Box("pick", 0, 0, TextMeasure.width(pickLabel) + 12, CHIP_H),
                pickLabel, () -> popover[0].toggle());
        popover[0] = new PopoverComponent(pickButton, this).width(154);
        popover[0].add(colorPicker, 7, 7);
        strip.add(new ButtonComponent(new Box("current", 0, 0, CHIP_H, CHIP_H), "", () -> popover[0].toggle())
                .content((d, x, y, w, h, ink) -> d.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF000000 | intOf(s, 0))));
        strip.add(pickButton);
        this.rowExtras.add(add(popover[0]));
        return strip;
    }

    private static int indexOf(int[] colours, int argb) {
        for (int i = 0; i < colours.length; i++) {
            if (colours[i] == argb) {
                return i;
            }
        }
        return -1;
    }

    private static int intOf(Setting<Integer> s, int fallback) {
        Integer v = s.get();
        return v == null ? fallback : v;
    }

    private static int intOf(Integer v, int fallback) {
        return v == null ? fallback : v;
    }

    // ---- layout ----

    /** Header, right to left: the cross, the mod's buttons, "Undo changes (n)", "Changed (n)". */
    private void placeHeader() {
        int right = this.left + this.headerRight - 19 - 4;
        List<ButtonComponent> order = new ArrayList<>();
        for (int i = this.headerButtons.size() - 1; i >= 0; i--) {
            order.add(this.headerButtons.get(i));
        }
        order.add(this.undo);
        order.add(this.changedChip);
        for (ButtonComponent button : order) {
            if (!button.visible) {
                continue;
            }
            button.w = TextMeasure.width(button.label) + 12;
            button.x = right - button.w;
            button.y = this.top + headerButtonY();
            right = button.x - 3;
        }
    }

    /** The rail from the top: the search field, the master switch, the tabs, the footer. */
    private void placeRail() {
        int y = this.top + this.bodyY;
        if (this.search.visible) {
            this.search.y = y;
            y += FIELD_H + 4;
        }
        if (this.masterSwitch != null) {
            this.masterSwitch.y = y;
            y += 12 + 4;
        }
        int bottom = this.top + this.bodyBottom - (this.footer.isEmpty() ? 0 : FOOTER_H);
        this.rail.y = y;
        this.rail.h = Math.max(FIELD_H, bottom - y);
    }

    @Override
    public void tick() {
        if (this.scrollRestored) {
            this.model.scroll = this.content.scroll();
        }
    }

    /** Rail first, then the rows in order, then the header; the panel's own reading order would mix rail and rows. */
    @Override
    public List<BaseComponent> stops() {
        List<BaseComponent> order = new ArrayList<>();
        if (this.search.visible) {
            order.add(this.search);
        }
        if (this.masterSwitch != null) {
            order.add(this.masterSwitch);
        }
        order.add(this.rail);
        order.add(this.content);
        for (BaseComponent widget : readingOrder(this.widgets)) {
            if (!order.contains(widget)) {
                order.add(widget);
            }
        }
        List<BaseComponent> stops = new ArrayList<>();
        for (BaseComponent widget : order) {
            if (widget.visible && widget.active && widget.settled()) {
                for (BaseComponent stop : widget.stops()) {
                    if (stop.visible && stop.active && stop.settled()) {
                        stops.add(stop);
                    }
                }
            }
        }
        return stops;
    }

    @Override
    public List<Box> textBoxes() {
        List<Box> boxes = new ArrayList<>(super.textBoxes());
        boxes.add(at(titleBox()));
        if (!this.footer.isEmpty()) {
            boxes.add(at(footerBox()));
        }
        return boxes;
    }

    private Box titleBox() {
        int right = this.headerRight - 19 - 4;
        for (ButtonComponent b : List.of(this.undo, this.changedChip)) {
            if (b.visible) {
                right = Math.min(right, b.x - this.left - 4);
            }
        }
        for (ButtonComponent b : this.headerButtons) {
            if (b.visible) {
                right = Math.min(right, b.x - this.left - 4);
            }
        }
        int titleY = this.mode == null ? 10 : this.headerTop + (this.headerH - 8) / 2;
        return new Box("title", titleX(), titleY, Math.max(1, right - titleX()), 10);
    }

    private Box footerBox() {
        return new Box("footer", this.railX + 2, this.bodyBottom - FOOTER_H + 2, RAIL - 4, 10);
    }

    @Override
    protected void drawBackground(Draw d, int mx, int my) {
        if (!this.scrollRestored) {
            this.content.setScroll((int) this.model.scroll);
            this.scrollRestored = true;
        }
        Palette p = this.theme.palette();
        FrameStyle frame = this.theme.frame();
        if (this.mode == null) {
            frame.panel(d, p, this.left, this.top, WIDTH, HEIGHT);
            frame.header(d, p, this.left + EDGE, this.top + HEADER_Y, WIDTH - 2 * EDGE, HEADER_H);
        } else {
            FullScreen.drawFrame(d, this.theme, this.mode, this.frame, true, this.look.isBarsOnly());
        }
        Box titleAt = at(titleBox());
        // A title that does not fit whole is dropped, not cut to "...": the rail's selected tab already names the page.
        if (TextMeasure.width(this.title) <= titleAt.w()) {
            d.textIn(this.title, titleAt, p.text());
        }
        int rule = Shapes.alpha(p.textFaint(), 0x60);
        d.fill(this.left + this.railX + RAIL + 1, this.top + this.bodyY, this.left + this.railX + RAIL + 2,
                this.top + this.bodyBottom, rule);
        if (!this.footer.isEmpty()) {
            Box foot = at(footerBox());
            d.textFit(this.footer, foot.x(), foot.y(), foot.w(), p.textFaint());
        }
    }

    // ---- words ----

    /** The lang entry, or {@code fallback} while the host's words do not know it. */
    private String word(String key, String fallback, Object... args) {
        String text = this.words == null ? key : this.words.get(key, args);
        return text == null || text.equals(key) ? String.format(java.util.Locale.ROOT, fallback, args) : text;
    }

    /** Widgets side by side, left to right, 3 px apart, centred on the strip's height: the colour row's control. */
    static final class Strip extends BaseComponent {
        private static final int GAP = 3;
        private final List<BaseComponent> parts = new ArrayList<>();

        Strip(Box box) {
            super(box);
        }

        <W extends BaseComponent> W add(W part) {
            this.parts.add(part);
            return part;
        }

        @Override
        void words(Words words) {
            super.words(words);
            this.parts.forEach(part -> part.words(words));
        }

        private void place() {
            int x = this.x;
            for (BaseComponent part : this.parts) {
                part.x = x;
                part.y = this.y + (this.h - part.h) / 2;
                part.active = this.active;
                x += part.w + GAP;
            }
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            place();
            for (BaseComponent part : this.parts) {
                part.draw(d, theme, mx, my, this.delta);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            place();
            for (BaseComponent part : this.parts) {
                if (part.visible && part.mouseClicked(mx, my, button)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean mouseReleased(double mx, double my, int button) {
            boolean any = false;
            for (BaseComponent part : this.parts) {
                any |= part.mouseReleased(mx, my, button);
            }
            return any;
        }

        @Override
        public List<String> tooltipAt(double mx, double my) {
            place();
            for (BaseComponent part : this.parts) {
                if (part.visible && part.isOver(mx, my)) {
                    return part.tooltipAt(mx, my);
                }
            }
            return null;
        }

        @Override
        public List<BaseComponent> stops() {
            place();
            List<BaseComponent> out = new ArrayList<>();
            for (BaseComponent part : this.parts) {
                out.addAll(part.stops());
            }
            return out;
        }

        @Override
        public void tick() {
            this.parts.forEach(BaseComponent::tick);
        }
    }
}
