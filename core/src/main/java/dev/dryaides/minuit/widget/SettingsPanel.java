package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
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
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A settings page: a rail of tabs on the left, the rows of the shown tab on the right, a "Modified only" filter
 * under the rail's search and an "Undo changes (n)" button under the rows. The mod declares its tabs and rows once; the panel turns the rows of the
 * shown tab into widgets and writes every change at once through the {@link Setting}s.
 *
 * <pre>{@code
 * SettingsModel model = new SettingsModel();
 * Setting<Boolean> sounds = model.add(Setting.of("sounds", true, cfg::sounds, cfg::sounds));
 * Setting<Integer> volume = model.add(Setting.of("volume", 80, cfg::volume, cfg::volume));
 * model.onChange(cfg::save).begin();
 * SettingsPanel page = new SettingsPanel(theme, words, 0, 0, model, "My mod", this::onClose, null)
 *         .railHeading("GENERAL")
 *         .tab("sound", Icon.SPEAKER, "Sound")
 *         .toggle(sounds, "Interface sounds", "A click on every button")
 *         .slider(volume, "Volume", null, 0, 100, 5, v -> v + " %").enabledWhen(sounds::get)
 *         .centredIn(w, h);
 * }</pre>
 *
 * <p>The host calls {@link SettingsModel#begin()} when the screen opens, not the panel: a panel rebuilt on the same
 * model (after a theme pick, a resize) keeps the snapshot, the tab and the scroll.
 *
 * <p>A row is INLINE when its control fits in 55 % of the row, STACKED otherwise. Rows of other tabs are not built
 * until their tab shows. A reset, an undo or a reset of every row rebuilds the shown rows, so each control shows the
 * restored value; a change made through a control only refreshes the counts and the greyed rows.
 */
public class SettingsPanel extends PanelComponent {

    public static final int WIDTH = 376;
    public static final int HEIGHT = 240;
    /** The width of the rail of tabs: a 48 px label (Advanced, Affichage) beside its icon; longer labels end in "..." with the full one as tooltip. */
    public static final int RAIL = 86;
    private static final int RAIL_MAX = 128;
    static final int BADGE_H = 28;

    private static final int EDGE = 6;
    private static final int HEADER_Y = 6;
    private static final int HEADER_H = 18;
    private static final int BODY_Y = 28;
    private static final int ROW_MIN = 280;
    private static final int ROW_MAX = 340;
    private static final float INLINE_SHARE = 0.55F;
    private static final int ONE_LINE_TEXT = 80;
    private static final int ROW_GAP = 2;
    private static final int GROUP_GAP = 6;
    private static final int CHIP_H = 14;
    /** Vanilla's 2-row rims leave a row of face over the cap and under the shadow from 16 px; inside the 18 px header. */
    private static final int HEADER_BUTTON_H = 16;
    private static final int FIELD_H = 14;
    private static final int HEADER_GAP = 4;
    private static final int FOOTER_H = 12;
    private static final int BOTTOM_H = 24;
    private static final int BOTTOM_BUTTON_MIN = 56;
    private static final int BAR_H = HEADER_BUTTON_H + 4;
    static final int ROOMY_W = 640;
    static final int ROOMY_H = 384;
    private static final int ROOMY_MARGIN = 12;
    private static final int ROOMY_MARGIN_NARROW = 6;
    private static final int NARROW_SCREEN = 480;
    static final int SMALL_ROWS = (HEIGHT - BODY_Y - EDGE + ROW_GAP) / (24 + ROW_GAP);
    private static final int MIN_WIDTH = 200;

    /** How much a row shows. */
    public enum Density {
        /** The title over its description, the description wrapped to two lines. */
        COMFORTABLE,
        /** The title alone on one line, the control beside it; the description shows as the row's tooltip. */
        COMPACT
    }

    private enum Kind { GROUP, ROW, BLOCK }

    private interface Control {
        BaseComponent build(Box box);
    }

    static final class Row {
        final Kind kind;
        final String title;
        final String description;
        final Tab tab;
        int controlW;
        java.util.function.IntSupplier fitW;
        int controlH;
        Control control;
        boolean bare;
        final List<Setting<?>> tracked = new ArrayList<>();
        final List<String> keywords = new ArrayList<>();
        String details = "";
        Supplier<String> detailsFrom;
        String section;
        SidebarComponent.Item sectionItem;
        boolean choice;
        List<String> choiceNames;
        IntSupplier choiceNow;
        java.util.function.IntConsumer choicePick;
        IntSupplier mark;
        boolean choiceAuto;
        SettingRowComponent.Shape shapeWanted;
        boolean spans;
        ToggleGroupComponent.MarkStyle markStyle = ToggleGroupComponent.MarkStyle.UNDERLINE;
        boolean ownsResetColumn;
        Supplier<String> titleFrom;
        Supplier<String> descriptionFrom;
        java.util.function.IntUnaryOperator heightAt;
        BooleanSupplier enabledWhen;
        BooleanSupplier changedWhen;
        Runnable resetWith;
        boolean color;
        String autoLabel;
        String autoTip;
        Supplier<AsyncImage> picture;
        String pictureLetter;
        SettingRowComponent built;
        String builtDescription;

        Row(Kind kind, Tab tab, String title, String description) {
            this.kind = kind;
            this.tab = tab;
            this.title = title == null ? "" : title;
            this.description = description == null ? "" : description;
        }

        String titleNow() {
            String t = this.titleFrom == null ? null : this.titleFrom.get();
            return t == null ? this.title : t;
        }

        String descriptionNow() {
            String t = this.descriptionFrom == null ? null : this.descriptionFrom.get();
            return t == null ? this.description : t;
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

    static final class Tab {
        final String id;
        final String title;
        final String heading;
        final SidebarComponent.Item item;
        final List<Row> rows = new ArrayList<>();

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
    private final List<ButtonComponent> bottomButtons = new ArrayList<>();
    private ButtonComponent resetAllButton;
    private int bottomH;
    private final java.util.Map<SidebarComponent.Item, Runnable> railLinks = new java.util.IdentityHashMap<>();
    private final SidebarComponent rail;
    private final ScrollComponent content;
    private TextFieldComponent search;
    private ToggleComponent masterSwitch;
    private Setting<Boolean> master;
    private String footer = "";
    String addingTo;
    private final List<BaseComponent> rowExtras = new ArrayList<>();
    private boolean railStale = true;
    private boolean scrollRestored;

    private final FullScreen.Mode mode;
    private final Box frame;
    private final HintBarComponent hints;
    private FullScreen.Look look = FullScreen.Look.NONE;
    private Theme baseTheme;
    private int width;
    private int height;
    private int areaW;
    private int areaH;
    private Boolean railWanted;
    private Boolean searchWanted;
    private Density densityWanted;
    private int fixedW;
    private int fixedH;
    private boolean railOn = true;
    private boolean compact;
    private boolean fitting;
    private final Layouts layoutFor;
    private int mostCols = 2;
    private int rowMax = ROW_MAX;
    private BaseComponent above;
    private Function<Box, BaseComponent> aboveMaker;
    private int aboveH;
    private Row aboveRow;
    private int railW = RAIL;
    private static boolean groupPictured(List<Row> rows, int at) {
        int from = at;
        while (from > 0 && rows.get(from).kind != Kind.GROUP) {
            from--;
        }
        for (int i = from; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (i > from && r.kind == Kind.GROUP) {
                break;
            }
            if (r.kind != Kind.GROUP && r.picture != null) {
                return true;
            }
        }
        return false;
    }

    private java.util.function.IntFunction<IconArt> badge;
    private int badgeY;
    private int railX;
    private final int bodyY;
    private int bodyBottom;
    private int contentX;
    private int contentW;
    private int rowW;
    private int cols;
    private boolean railSections;
    private Row litSection;
    private Row pinned;
    private int pinnedScroll;
    private final int headerTop;
    private final int headerH;
    private int headerRight;

    /**
     * @param model the settings; it keeps the tab, the scroll and the query across panels built on it
     * @param close the cross: closes the screen
     * @param back  the arrow: back to the page this one was opened from, or null when there is none
     */
    public SettingsPanel(Theme theme, Words words, int left, int top, SettingsModel model, String title,
                         Runnable close, Runnable back) {
        this((rail, most, rowMax) -> Layout.centred(theme, left, top, rail, WIDTH, HEIGHT), words, model, title, close, back);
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

    static SettingsPanel fullScreenThemed(FullScreen.Mode mode, Theme theme, Words words, int screenW, int screenH,
                                          SettingsModel model, String title, Runnable close, Runnable back) {
        Objects.requireNonNull(mode, "mode");
        return new SettingsPanel((rail, most, rowMax) -> Layout.fullScreen(mode, theme, screenW, screenH, rail, most, rowMax),
                words, model, title, close, back);
    }

    private SettingsPanel(Layouts layoutFor, Words words, SettingsModel model, String title,
                          Runnable close, Runnable back) {
        this(layoutFor, layoutFor.at(RAIL, 2, ROW_MAX), words, model, title, close, back);
    }

    private SettingsPanel(Layouts layoutFor, Layout l, Words words, SettingsModel model, String title,
                          Runnable close, Runnable back) {
        super(l.theme, words, l.left, l.top);
        // A settings page is where a player drags a slider to judge a look against the world.
        peekOnDrag(true);
        this.layoutFor = layoutFor;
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
        this.undo = add(ButtonComponent.small(at(new Box("undo", 0, this.bodyBottom - HEADER_BUTTON_H, 10, HEADER_BUTTON_H)), "", this::undoChanges));
        this.undo.tooltip(word("minuit.settings.undo_tip", "Puts back every setting as it was when the page opened"));
        this.undo.shown(false);
        this.changedChip = add(ButtonComponent.small(at(new Box("changed", this.railX, this.bodyY, 10, HEADER_BUTTON_H)), "", this::toggleChanged));
        this.changedChip.tooltip(word("minuit.settings.changed_tip", "Shows only the settings changed from their default"));
        this.changedChip.shown(false);
        this.search = add(new TextFieldComponent(at(new Box("search", this.railX, this.bodyY, this.railW, FIELD_H)), model.query,
                this::searched).onSubmit(text -> jumpFirst()).leadingIcon(Icon.SEARCH).placeholder(word("minuit.settings.search", "Search")));
        this.rail = add(new SidebarComponent(at(new Box("rail", this.railX, this.bodyY, this.railW, this.bodyBottom - this.bodyY)), this)
                .foldable(false).onSelect(this::railPicked));
        this.content = add(new ScrollComponent(at(new Box("rows", this.contentX, this.bodyY, this.contentW,
                this.bodyBottom - this.bodyY))));
        this.content.bottomRoom(4);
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

    private interface Layouts {
        Layout at(int rail, int most, int rowMax);
    }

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

        static Layout centred(Theme theme, int left, int top, int rail, int width, int height) {
            Layout l = new Layout();
            l.theme = theme;
            l.left = left;
            l.top = top;
            l.width = width;
            l.height = height;
            l.headerRight = width - EDGE;
            l.railX = EDGE;
            l.bodyY = BODY_Y;
            l.bodyBottom = height - EDGE;
            l.contentX = rail > 0 ? EDGE + rail + 4 : EDGE;
            l.contentW = width - EDGE - l.contentX;
            l.rowW = l.contentW - ScrollComponent.BAR - 2;
            return l;
        }

        static Layout fullScreen(FullScreen.Mode mode, Theme theme, int screenW, int screenH, int rail, int most,
                                 int rowMax) {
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
            int railBlock = rail > 0 ? EDGE + rail + 4 : EDGE;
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
                Box[] columns = FullScreen.columns(new Box("space", 0, 0, space, body.h()), ROW_MIN, rowMax, most);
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


    /** A switch under the search field in the rail; while off, every row is greyed. */
    public SettingsPanel master(Setting<Boolean> enabled, String label) {
        this.master = Objects.requireNonNull(enabled, "enabled");
        if (this.masterSwitch != null) {
            this.widgets.remove(this.masterSwitch);
        }
        this.masterSwitch = add(new ToggleComponent(at(new Box("master", this.railX, this.bodyY, this.railW, 12)),
                label == null ? "" : label, Boolean.TRUE.equals(enabled.get()), on -> {
                    quietly(() -> enabled.set(on));
                    afterChange();
                }));
        placeRail();
        refresh();
        rebuildContent();
        return this;
    }

    /** The search field over the rail; shown by default whenever the rail is. True also asks for the rail. */
    public SettingsPanel search(boolean shown) {
        this.searchWanted = shown;
        showSearch(shown);
        placeRail();
        rebuildContent();
        return this;
    }

    private void showSearch(boolean shown) {
        this.search.shown(shown);
        if (!shown && !this.model.query.isEmpty()) {
            this.model.query = "";
            this.search.setText("");
        }
    }

    /**
     * Draws the rail of tabs, or not. By default it shows when the page has two tabs or more, rail sections, a
     * master switch, a footer or a search field asked for; a one-tab page lays its rows across the whole width.
     */
    @Incubating
    public SettingsPanel rail(boolean shown) {
        this.railWanted = shown;
        rebuildContent();
        return this;
    }

    /**
     * How much each row shows. By default {@link Density#COMPACT} for a small page (one tab, no rail sections, at
     * most {@link #SMALL_ROWS} rows), else {@link Density#COMFORTABLE}.
     */
    @Incubating
    public SettingsPanel density(Density density) {
        this.densityWanted = Objects.requireNonNull(density, "density");
        rebuildContent();
        return this;
    }

    /**
     * Fixes the size of a centred panel. By default a panel with the rail is {@link #WIDTH} x {@link #HEIGHT}, and
     * one without hugs its rows up to that; it keeps the corner it was given unless {@link #centredIn} is called.
     */
    @Incubating
    public SettingsPanel size(int width, int height) {
        if (this.mode != null) {
            throw new IllegalStateException("size: a full-screen settings panel takes the window's frame");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("size: " + width + " x " + height);
        }
        this.fixedW = width;
        this.fixedH = height;
        rebuildContent();
        return this;
    }

    /**
     * Keeps the panel centred on a screen {@code screenW} x {@code screenH}, now and whenever its size follows its
     * rows; a screen calls it, a host that places the panel itself (a window) does not.
     */
    @Incubating
    public SettingsPanel centredIn(int screenW, int screenH) {
        if (this.mode != null) {
            return this;
        }
        this.areaW = screenW;
        this.areaH = screenH;
        moveTo((screenW - this.width) / 2, (screenH - this.height) / 2, this.width, this.height);
        relayout(this.railW);
        fitShape();
        return this;
    }

    /** The density the rows are built in now, after the rule. */
    @Incubating
    public Density density() {
        return this.compact ? Density.COMPACT : Density.COMFORTABLE;
    }

    /** True while the rail of tabs is drawn. */
    @Incubating
    public boolean railShown() {
        return this.railOn;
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

    /**
     * A button in the bar under the rows, at its right, after the ones declared before it; the first one declared is
     * the primary one, as the game puts "Done" before "Cancel". The bar takes {@value #BOTTOM_H} px off the rows.
     */
    @Incubating
    public SettingsPanel bottomButton(String label, String tooltip, Runnable run) {
        ButtonComponent button = add(new ButtonComponent(at(new Box("bottom button", 0, 0, 10, 20)), label, run));
        if (tooltip != null && !tooltip.isEmpty()) {
            button.tooltip(tooltip);
        }
        button.style(this.bottomButtons.isEmpty() ? ButtonComponent.Style.PRIMARY : ButtonComponent.Style.RAISED);
        this.bottomButtons.add(button);
        openBottom();
        return this;
    }

    /** "Reset all" at the left of the bar under the rows: a second click within 3 s puts every setting to its default. */
    @Incubating
    public SettingsPanel resetAllButton() {
        if (this.resetAllButton == null) {
            this.resetAllButton = add(new ButtonComponent(at(new Box("reset all", 0, 0, 10, 20)),
                    word("minuit.settings.reset_all", "Reset all"), this::resetAll)
                    .clickToConfirm(word("minuit.settings.reset_all_confirm", "Reset all?"), 3000));
            this.resetAllButton.tooltip(word("minuit.settings.reset_all_tip", "Puts every setting back to its default"));
            openBottom();
            refresh();
        }
        return this;
    }

    private void openBottom() {
        if (this.bottomH == 0) {
            this.bottomH = BOTTOM_H;
            this.bodyBottom -= BOTTOM_H;
            placeRail();
            placeAbove();
        }
        placeBottom();
        rebuildContent();
    }

    private void placeBottom() {
        if (this.bottomH == 0) {
            return;
        }
        int y = this.top + this.bodyBottom + 4;
        int right = this.left + this.contentX + this.contentW;
        for (int i = this.bottomButtons.size() - 1; i >= 0; i--) {
            ButtonComponent b = this.bottomButtons.get(i);
            b.w = bottomButtonW(b.label());
            b.x = right - b.w;
            b.y = y;
            right = b.x - 4;
        }
        if (this.undo.visible()) {
            this.undo.w = TextMeasure.width(this.undo.label()) + 12;
            this.undo.x = right - this.undo.w;
            this.undo.y = y + (20 - HEADER_BUTTON_H) / 2;
        }
        if (this.resetAllButton != null) {
            ButtonComponent b = this.resetAllButton;
            b.w = bottomButtonW(word("minuit.settings.reset_all", "Reset all"));
            b.x = this.left + (this.railOn ? this.railX : this.contentX);
            b.y = y;
        }
    }

    private static int bottomButtonW(String label) {
        return Math.max(BOTTOM_BUTTON_MIN, TextMeasure.width(label) + 16);
    }

    private int bottomNeed() {
        int w = 0;
        for (ButtonComponent b : this.bottomButtons) {
            w += bottomButtonW(b.label()) + 4;
        }
        if (this.resetAllButton != null) {
            w += bottomButtonW(word("minuit.settings.reset_all", "Reset all")) + 12;
        }
        if (w > 0) {
            w += TextMeasure.width(word("minuit.settings.undo", "Undo changes (%s)", 9)) + 12 + 4;
        }
        return w == 0 ? 0 : w - 4 + 2 * EDGE;
    }

    void resetAll() {
        quietly(this.model::resetAll);
        rebuildContent();
        afterChange();
    }

    void railLink(String title, Runnable run) {
        SidebarComponent.Item item = SidebarComponent.Item.of(title);
        if (this.railItems.isEmpty()) {
            this.railTitles.add(null);
            this.railItems.add(new ArrayList<>());
        }
        this.railItems.get(this.railItems.size() - 1).add(item);
        this.railLinks.put(item, Objects.requireNonNull(run, "run"));
        this.railStale = true;
    }

    /** Faint text at the rail's foot, such as a version. */
    public SettingsPanel footer(String text) {
        this.footer = text == null ? "" : text;
        placeRail();
        rebuildContent();
        return this;
    }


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
        return tab(id, SidebarComponent.Item.of(title).icon(icon), title);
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

    /**
     * A header row, as {@link #group}, that {@link #scrollTo} can reach by {@code id}; with {@link #railSections} on,
     * it is also an entry of the rail.
     */
    @Incubating
    public SettingsPanel section(String id, String title) {
        Objects.requireNonNull(id, "id");
        if (findSection(id) != null) {
            throw new IllegalArgumentException("duplicate section id " + id);
        }
        Row row = new Row(Kind.GROUP, currentTab("section"), title, null);
        row.section = id;
        row.sectionItem = SidebarComponent.Item.of(row.title);
        this.railStale = true;
        return row(row);
    }

    /**
     * On: the rail lists the {@link #section sections} instead of the tabs, every row of every tab shows in one
     * list, a rail entry scrolls that list to its section and the rail lights the section at the top of the list.
     * Off (the default): the rail lists the tabs and each one replaces the rows.
     */
    @Incubating
    public SettingsPanel railSections(boolean on) {
        this.railSections = on;
        this.railStale = true;
        this.litSection = null;
        this.pinned = null;
        this.content.setScroll(0);
        rebuildContent();
        return this;
    }

    /**
     * Scrolls the rows so section {@code id} heads the list, as far as the list goes; in tab mode its tab opens
     * first. A typed search or the "Changed" filter is cleared.
     */
    @Incubating
    public SettingsPanel scrollTo(String id) {
        Row target = findSection(Objects.requireNonNull(id, "id"));
        if (target == null) {
            throw new IllegalArgumentException("no section " + id);
        }
        boolean rebuild = !this.model.query.isEmpty() || this.model.changedOnly;
        if (rebuild) {
            this.model.query = "";
            this.search.setText("");
            this.model.changedOnly = false;
        }
        if (!this.railSections && !target.tab.id.equals(this.model.tab())) {
            this.model.tab(target.tab.id);
            this.railStale = true;
            rebuild = true;
        }
        if (rebuild || target.built == null) {
            this.content.setScroll(0);
            rebuildContent();
        }
        SettingRowComponent built = target.built;
        if (built != null) {
            this.content.setScroll(built.y + this.content.scroll() - this.content.y - 2);
            this.pinned = target;
            this.pinnedScroll = this.content.scroll();
            this.model.scroll = this.pinnedScroll;
        }
        followScroll();
        return this;
    }

    /** The id of the section the rail lights in section mode, or null. */
    @Incubating
    public String shownSection() {
        return this.litSection == null ? null : this.litSection.section;
    }

    private Row findSection(String id) {
        for (Tab tab : this.tabs) {
            for (Row row : tab.rows) {
                if (id.equals(row.section)) {
                    return row;
                }
            }
        }
        return null;
    }

    private void followScroll() {
        if (!this.railSections) {
            return;
        }
        int scroll = this.content.scroll();
        Row lit = null;
        if (this.pinned != null && this.pinned.built != null && scroll == this.pinnedScroll) {
            lit = this.pinned;
        } else {
            this.pinned = null;
            for (Tab tab : this.tabs) {
                for (Row row : tab.rows) {
                    if (row.section != null && row.built != null
                            && (lit == null || row.built.y + scroll - this.content.y - 2 <= scroll)) {
                        lit = row;
                    }
                }
            }
        }
        if (lit != this.litSection) {
            this.litSection = lit;
            this.rail.select(lit == null ? null : lit.sectionItem);
        }
    }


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

    /**
     * The {@code Setting<Double>} twin of the float slider row, on {@link SliderComponent#decimal}.
     * @param format the value as the slider shows it, or null for the number with two decimals at most
     */
    @Incubating
    public SettingsPanel slider(Setting<Double> s, String title, String desc, double min, double max, double step,
                                java.util.function.DoubleFunction<String> format) {
        Row row = setting(s, title, desc, 120, 12);
        row.control = box -> {
            Double now = s.get();
            return SliderComponent.decimal(box, min, max, step, now == null ? min : now, v -> write(s, v), format);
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
        choiceOf(row, names, () -> intOf(s, 0), i -> write(s, i));
        row.control = box -> segments(box, names, intOf(s, 0), i -> write(s, i));
        return row(row);
    }

    /**
     * Segmented buttons, one per constant, labelled by {@code label}; when they would not fit beside the title they
     * become a {@link DropdownComponent#of dropdown} instead.
     */
    public <E extends Enum<E>> SettingsPanel choice(Setting<E> s, String title, String desc, Function<E, String> label) {
        return row(choiceRow(setting(s, title, desc, 0, CHIP_H), s, label, this.rowW));
    }

    private <E extends Enum<E>> Row choiceRow(Row row, Setting<E> s, Function<E, String> label, int width) {
        E[] values = s.defaultValue().getDeclaringClass().getEnumConstants();
        List<String> names = new ArrayList<>(values.length);
        for (E value : values) {
            names.add(label.apply(value));
        }
        choiceOf(row, names, () -> ordinal(s.get()), i -> write(s, values[i]));
        row.choiceAuto = true;
        fitChoice(row, width > 0 && segmentsWidth(names) > (int) (width * INLINE_SHARE));
        return row;
    }

    private void fitChoice(Row row, boolean dropdown) {
        List<String> names = row.choiceNames;
        IntSupplier now = row.choiceNow;
        java.util.function.IntConsumer pick = row.choicePick;
        if (dropdown) {
            row.controlW = dropdownWidth(names);
            row.control = box -> DropdownComponent.of(box, names, now.getAsInt(), pick).hostedBy(open -> this.overlay = open);
        } else {
            row.controlW = segmentsWidth(names);
            row.control = box -> segments(box, names, now.getAsInt(), pick);
        }
    }

    private static void choiceOf(Row row, List<String> names, IntSupplier now, java.util.function.IntConsumer pick) {
        row.choice = true;
        row.choiceNames = names;
        row.choiceNow = now;
        row.choicePick = pick;
    }

    private static int ordinal(Enum<?> value) {
        return value == null ? 0 : value.ordinal();
    }

    /** A full-width "Title: option" line with arrows; each option's description shows under it. */
    @Incubating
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
        choiceOf(row, names, () -> intOf(s, 0), i -> write(s, i));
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

    SettingsPanel block(java.util.function.IntUnaryOperator height, Function<Box, BaseComponent> content) {
        Objects.requireNonNull(content, "content");
        Row row = new Row(Kind.BLOCK, currentTab("block"), "", "");
        row.bare = true;
        row.controlW = this.rowW;
        row.controlH = Math.max(1, height.applyAsInt(this.rowW));
        row.heightAt = height;
        row.control = content::apply;
        return row(row);
    }

    /**
     * A read-only line: the title and, where a control would sit, {@code value}'s text, read again on every frame so
     * the mod changes it by changing what the supplier returns. No setting, no reset.
     */
    @Incubating
    public SettingsPanel status(String title, String desc, Supplier<String> value) {
        Objects.requireNonNull(value, "value");
        Row row = new Row(Kind.ROW, currentTab("status"), title, desc);
        row.controlW = -1;
        row.fitW = () -> {
            String now = value.get();
            return TextMeasure.width(now == null ? "" : now) + StatusText.RESET_COLUMN + 2;
        };
        row.controlH = 10;
        row.ownsResetColumn = true;
        row.control = box -> new StatusText(box, value);
        return row(row);
    }

    /**
     * One control, or a strip of them, above the rows of every tab and of the search results, which scroll under it:
     * a switch for the whole mod, a profile picker. {@code content} gets the box across the rows' width,
     * {@code height} tall; calling it again replaces the control.
     */
    @Incubating
    public SettingsPanel aboveRows(int height, Function<Box, BaseComponent> content) {
        this.aboveMaker = Objects.requireNonNull(content, "content");
        if (this.last == this.aboveRow) {
            this.last = null;
        }
        this.aboveRow = null;
        this.aboveH = Math.max(1, height);
        placeAbove();
        rebuildContent();
        return this;
    }

    /**
     * A choice row in the slot above the rows, as {@link #choice(Setting, String, String, Function)} lays one out:
     * the title on the left, the segments on the right, a dropdown when they would not fit. It stays above every tab
     * and the search results, and replaces any earlier {@link #aboveRows} content. The segments are measured against
     * the slot's whole width. It becomes the row the per-row methods ({@link #details}, {@link #asSegments}...) act on.
     */
    @Incubating
    public <E extends Enum<E>> SettingsPanel aboveRowsChoice(Setting<E> s, String title, Function<E, String> label) {
        return aboveRow(choiceRow(detached(s, title, 0, CHIP_H), s, label, lineWidth()));
    }

    /** A toggle row in the slot above the rows, as {@link #toggle} lays one out; see {@link #aboveRowsChoice}. */
    @Incubating
    public SettingsPanel aboveRowsToggle(Setting<Boolean> s, String title) {
        Row row = detached(s, title, ToggleComponent.SWITCH, 12);
        row.control = box -> new ToggleComponent(box, "", Boolean.TRUE.equals(s.get()), on -> write(s, on));
        return aboveRow(row);
    }

    private Row detached(Setting<?> s, String title, int controlW, int controlH) {
        Objects.requireNonNull(s, "setting");
        Row row = new Row(Kind.ROW, null, title, "");
        row.tracked.add(s);
        row.controlW = controlW;
        row.controlH = controlH;
        return row;
    }

    private SettingsPanel aboveRow(Row row) {
        int inlineH = SettingRowComponent.heightFor(SettingRowComponent.Shape.INLINE, false, row.controlH);
        this.aboveMaker = box -> {
            SettingRowComponent built = buildRow(row, box.x(), box.y(), box.w(), false);
            this.aboveH = Math.max(inlineH, built.h);
            return built;
        };
        this.aboveRow = row;
        this.last = row;
        this.aboveH = inlineH;
        placeAbove();
        rebuildContent();
        return this;
    }

    /**
     * Full-screen edge-to-edge pages: up to {@code most} columns of rows, each at most {@code rowMax} px wide, for
     * windows wider than two 340 px columns; 2 and 340 by default. Call it before the rows: an enum choice picks
     * segments or a dropdown from the width a row has when it is declared. The centred and framed pages keep one
     * column.
     */
    @Incubating
    public SettingsPanel columns(int most, int rowMax) {
        this.mostCols = Math.max(1, most);
        this.rowMax = Math.max(ROW_MIN, rowMax);
        relayout(this.railW);
        return this;
    }


    /**
     * The last row's title, read on every frame: the mod changes it by changing what {@code title} returns, with no
     * rebuild, so the scroll, the focus and an open popup stay. Null from the supplier shows the declared title. The
     * search keeps matching the declared one.
     */
    @Incubating
    public SettingsPanel titleFrom(Supplier<String> title) {
        last("titleFrom").titleFrom = Objects.requireNonNull(title, "title");
        rebuildContent();
        return this;
    }

    /**
     * The last row's description, read on every frame as {@link #titleFrom} reads the title. A text that wraps to
     * another line count rebuilds the rows on the next tick, so the row grows or shrinks to it; past
     * {@link SettingRowComponent#DESCRIPTION_LINES} lines it is cut with "..." and shows whole in the tooltip.
     */
    @Incubating
    public SettingsPanel descriptionFrom(Supplier<String> description) {
        last("descriptionFrom").descriptionFrom = Objects.requireNonNull(description, "description");
        rebuildContent();
        return this;
    }

    /** Choice and dropdown rows: always a dropdown, whatever the width of its labels. */
    @Incubating
    public SettingsPanel asDropdown() {
        Row row = last("asDropdown");
        if (row.choiceNames == null) {
            throw new IllegalStateException("asDropdown follows a choice or dropdown row");
        }
        row.choiceAuto = false;
        fitChoice(row, true);
        rebuildContent();
        return this;
    }

    /**
     * Choice and dropdown rows: always segments, under the title when they are wider than the room beside it. A
     * label too long for its segment is cut and shows whole in its tooltip.
     */
    @Incubating
    public SettingsPanel asSegments() {
        Row row = last("asSegments");
        if (row.choiceNames == null) {
            throw new IllegalStateException("asSegments follows a choice or dropdown row");
        }
        row.choiceAuto = false;
        fitChoice(row, false);
        rebuildContent();
        return this;
    }

    /**
     * Choice and dropdown rows: a small mark in the theme's accent on the option {@code index} names, read on every
     * frame; -1 for none. For the option an automatic choice resolves to ("Auto" chosen, "Dark" marked).
     */
    @Incubating
    public SettingsPanel marked(IntSupplier index) {
        Row row = last("marked");
        if (!row.choice) {
            throw new IllegalStateException("marked follows a choice or dropdown row");
        }
        row.mark = Objects.requireNonNull(index, "index");
        rebuildContent();
        return this;
    }

    /**
     * As {@link #marked(IntSupplier)}, the mark shown as {@code style} on segments; a dropdown keeps its
     * underline.
     */
    @Incubating
    public SettingsPanel marked(IntSupplier index, ToggleGroupComponent.MarkStyle style) {
        Row row = last("marked");
        if (!row.choice) {
            throw new IllegalStateException("marked follows a choice or dropdown row");
        }
        row.mark = Objects.requireNonNull(index, "index");
        row.markStyle = style == null ? ToggleGroupComponent.MarkStyle.UNDERLINE : style;
        rebuildContent();
        return this;
    }

    /**
     * The last row keeps its control beside the title on one line, even when the control is wider than the 55 % of
     * the row that decides it otherwise. The text gets what the control leaves, at least 80 px: segments wider are
     * cut and show their whole label in a tooltip.
     */
    @Incubating
    public SettingsPanel oneLine() {
        return shaped("oneLine", SettingRowComponent.Shape.INLINE);
    }

    /** The last row puts its control under the title, however narrow the control is. */
    @Incubating
    public SettingsPanel stacked() {
        return shaped("stacked", SettingRowComponent.Shape.STACKED);
    }

    private SettingsPanel shaped(String what, SettingRowComponent.Shape shape) {
        Row row = last(what);
        if (row.kind != Kind.ROW || row.bare) {
            throw new IllegalStateException(what + " follows a setting row");
        }
        row.shapeWanted = shape;
        rebuildContent();
        return this;
    }

    /**
     * The last row takes a line of its own across every column, its title, search match and live texts kept. A
     * choice not fixed by {@link #asSegments} or {@link #asDropdown} measures its segments against that line; a control wider than 55 % of one column goes under the text, as wide
     * as the line. One
     * column: no change.
     */
    @Incubating
    public SettingsPanel spanColumns() {
        Row row = last("spanColumns");
        if (row.kind != Kind.ROW || row == this.aboveRow) {
            throw new IllegalStateException("spanColumns follows a row of the list");
        }
        row.spans = true;
        if (row.choiceAuto && this.rowW > 0) {
            fitChoice(row, segmentsWidth(row.choiceNames) > (int) (lineWidth() * INLINE_SHARE));
        }
        rebuildContent();
        return this;
    }

    /** Extra words the search finds the last row by. */
    public SettingsPanel keywords(String... words) {
        last("keywords").keywords.addAll(Arrays.asList(words));
        return this;
    }

    /** A longer text for the last row, shown whole in its hover tooltip; the search matches it below the description. Incubating. */
    @Incubating
    public SettingsPanel details(String text) {
        last("details").details = text == null ? "" : text;
        rebuildContent();
        return this;
    }

    /**
     * As {@link #details(String)} for a text that changes: read each time the tooltip shows, with no rebuild. The
     * search matches the text {@link #details(String)} gave, if any.
     */
    @Incubating
    public SettingsPanel detailsFrom(Supplier<String> text) {
        last("detailsFrom").detailsFrom = Objects.requireNonNull(text, "text");
        rebuildContent();
        return this;
    }

    /**
     * A square picture before the last row's title: {@code image} once it is ready, until then (or when it fails) a
     * tile with {@code letter}. Read on every frame, so an image that arrives later shows with no rebuild.
     */
    @Incubating
    public SettingsPanel picture(Supplier<AsyncImage> image, String letter) {
        Row row = last("picture");
        row.picture = Objects.requireNonNull(image, "image");
        row.pictureLetter = letter;
        rebuildContent();
        return this;
    }

    /** Greys the last row until {@code on} is true; checked after every change and on every tick. */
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


    /**
     * The cells of the segments that edit {@code s}, in the slot above the rows or among the rows built now, where
     * they are drawn (a scrolled row's cells move with it), as {@link ToggleGroupComponent#stops()} gives them: empty
     * for a dropdown, a greyed row or a row not built. For scripted tests that click a cell.
     */
    @Incubating
    public List<BaseComponent> choiceStops(Setting<?> s) {
        List<Row> rows = new ArrayList<>();
        if (this.aboveRow != null) {
            rows.add(this.aboveRow);
        }
        if (!this.shownResults.isEmpty()) {
            rows.addAll(this.shownResults);
        } else {
            for (Tab tab : this.tabs) {
                if (this.railSections || tab == shownTab()) {
                    rows.addAll(tab.rows);
                }
            }
        }
        for (Row row : rows) {
            if (row.built != null && row.tracked.contains(s) && row.built.control() instanceof ToggleGroupComponent group) {
                return group.stops();
            }
        }
        return List.of();
    }

    private final List<Row> shownResults = new ArrayList<>();
    private boolean writing;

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
                    if ((row.kind == Kind.ROW || row.kind == Kind.BLOCK) && row.changed()) {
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

    private List<BaseComponent> place(List<Row> rows) {
        List<BaseComponent> built = new ArrayList<>();
        int y = this.content.y + 2;
        int cell = 0;
        int lineH = 0;
        for (int at = 0; at < rows.size(); at++) {
            Row row = rows.get(at);
            boolean span = row.kind != Kind.ROW || row.bare || row.spans;
            if (cell > 0 && (span || cell == this.cols)) {
                giveRoom(built.get(built.size() - 1), cell, lineH);
                y += lineH + ROW_GAP;
                cell = 0;
                lineH = 0;
            }
            if (row.kind == Kind.GROUP && !built.isEmpty()) {
                y += GROUP_GAP;
            }
            int x = this.content.x + 2 + cell * (this.rowW + FullScreen.GAP);
            SettingRowComponent widget = buildRow(row, x, y, span ? lineWidth() : this.rowW, groupPictured(rows, at));
            built.add(widget);
            lineH = Math.max(lineH, widget.h);
            cell = span ? this.cols : cell + 1;
        }
        if (!built.isEmpty()) {
            giveRoom(built.get(built.size() - 1), cell, Math.max(lineH, this.content.y + this.content.h - y));
        }
        return built;
    }

    private void giveRoom(BaseComponent last, int cell, int lineH) {
        if (cell < this.cols && last instanceof SettingRowComponent row) {
            row.roomGap = FullScreen.GAP;
            row.roomW = (this.cols - cell) * (this.rowW + FullScreen.GAP) - FullScreen.GAP;
            row.roomH = lineH;
        }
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
        at = TextMatch.fold(row.details).text.indexOf(wanted);
        if (at >= 0) {
            return TextMatch.rankOf(TextMatch.KEYWORD + 2, at);
        }
        at = TextMatch.fold(row.tab.title).text.indexOf(wanted);
        return at >= 0 ? TextMatch.rankOf(TextMatch.KEYWORD + 3, at) : TextMatch.NONE;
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
        if (this.railSections || row.tab == shownTab()) {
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

    private void regrey() {
        boolean on = this.master == null || Boolean.TRUE.equals(this.master.get());
        for (Tab tab : this.tabs) {
            for (Row row : tab.rows) {
                if (row.built != null) {
                    row.built.active(on && (row.enabledWhen == null || row.enabledWhen.getAsBoolean()));
                }
            }
        }
        if (this.aboveRow != null && this.aboveRow.built != null) {
            this.aboveRow.built.active((on || this.aboveRow.tracked.contains(this.master))
                    && (this.aboveRow.enabledWhen == null || this.aboveRow.enabledWhen.getAsBoolean()));
        }
    }

    private void afterChange() {
        if (this.masterSwitch != null && this.master != null) {
            this.masterSwitch.value(Boolean.TRUE.equals(this.master.get()));
        }
        if (this.model.changedOnly && this.model.changedFromDefault() == 0) {
            this.model.changedOnly = false;
            rebuildContent();
        }
        refresh();
    }

    private void refresh() {
        regrey();
        if (this.aboveRow != null && this.aboveRow.built != null) {
            this.aboveRow.built.changed(this.aboveRow.changed());
        }
        for (Tab tab : this.tabs) {
            for (Row row : tab.rows) {
                if (row.built != null) {
                    row.built.changed(row.changed());
                }
            }
        }
        int barBefore = bar();
        int undoCount = this.model.changesSinceBegin();
        this.undo.label(word("minuit.settings.undo", "Undo changes (%s)", undoCount));
        this.undo.shown(undoCount > 0);
        this.changedChip.label(word("minuit.settings.changed", "Modified only"));
        int changed = this.model.changedFromDefault();
        this.changedChip.shown(changed > 0 || this.model.changedOnly);
        this.changedChip.style(this.model.changedOnly ? ButtonComponent.Style.PRIMARY : ButtonComponent.Style.RAISED);
        if (this.resetAllButton != null) {
            this.resetAllButton.active(changed > 0);
        }
        refreshRail();
        placeHeader();
        placeRail();
        if (bar() != barBefore) {
            placeAbove();
        }
    }

    private void refreshRail() {
        boolean moved = this.railStale;
        if (moved) {
            List<SidebarComponent.Group> groups = new ArrayList<>(this.railItems.size());
            if (this.railSections) {
                for (Tab tab : this.tabs) {
                    List<SidebarComponent.Item> items = new ArrayList<>();
                    for (Row row : tab.rows) {
                        if (row.section != null) {
                            items.add(row.sectionItem);
                        }
                    }
                    groups.add(SidebarComponent.Group.of(this.tabs.size() > 1 ? tab.title : "", items));
                }
                this.rail.groups(groups);
                this.rail.select(this.litSection == null ? null : this.litSection.sectionItem);
            } else {
                for (int i = 0; i < this.railItems.size(); i++) {
                    groups.add(SidebarComponent.Group.of(this.railTitles.get(i), this.railItems.get(i)));
                }
                this.rail.groups(groups);
                Tab shown = shownTab();
                this.rail.select(shown == null ? null : shown.item);
            }
            this.railStale = false;
            fitRail();
        }
    }

    private void fitRail() {
        int wanted = Math.max(RAIL, Math.min(RAIL_MAX, this.rail.wholeWidth()));
        if (wanted == this.railW) {
            return;
        }
        relayout(wanted);
    }

    private void relayout(int rail) {
        int shown = this.railOn ? rail : 0;
        Layout l = this.mode == null ? Layout.centred(this.theme, this.left, this.top, shown, this.width, this.height)
                : this.layoutFor.at(shown, this.mostCols, this.rowMax);
        this.railW = rail;
        this.railX = l.railX;
        this.contentX = l.contentX;
        this.contentW = l.contentW;
        this.rowW = l.rowW;
        this.cols = l.cols;
        for (BaseComponent widget : new BaseComponent[]{this.search, this.masterSwitch}) {
            if (widget != null) {
                widget.x = this.left + this.railX;
                widget.w = this.railW;
            }
        }
        this.rail.x = this.left + this.railX;
        this.rail.openWidth(this.railW);
        this.rail.shown(this.railOn);
        if (this.masterSwitch != null) {
            this.masterSwitch.shown(this.railOn);
        }
        showSearch(this.searchWanted != null ? this.searchWanted : this.railOn);
        placeRail();
        this.content.x = this.left + this.contentX;
        this.content.w = this.contentW;
        placeAbove();
        placeBottom();
        rebuildContent();
    }

    private boolean railRule() {
        if (this.railWanted != null) {
            return this.railWanted;
        }
        return this.tabs.size() > 1 || this.railSections || this.masterSwitch != null || !this.footer.isEmpty()
                || Boolean.TRUE.equals(this.searchWanted);
    }

    private Density densityRule() {
        if (this.densityWanted != null) {
            return this.densityWanted;
        }
        boolean small = this.tabs.size() <= 1 && !this.railSections
                && (this.tabs.isEmpty() || this.tabs.get(0).rows.size() <= SMALL_ROWS);
        return small ? Density.COMPACT : Density.COMFORTABLE;
    }

    private void fitShape() {
        if (this.fitting) {
            return;
        }
        this.fitting = true;
        try {
            for (int pass = 0; pass < 3; pass++) {
                boolean rail = railRule();
                boolean compactNow = densityRule() == Density.COMPACT;
                int w = this.width;
                int h = this.height;
                if (this.mode == null) {
                    w = this.fixedW > 0 ? this.fixedW : rail ? roomy(WIDTH, ROOMY_W, this.areaW, this.areaW)
                            : !compactNow ? WIDTH : fitWidth();
                    h = this.fixedH > 0 ? this.fixedH : rail ? roomy(HEIGHT, ROOMY_H, this.areaH, this.areaW) : fitHeight();
                }
                if (rail == this.railOn && compactNow == this.compact && w == this.width && h == this.height) {
                    return;
                }
                this.railOn = rail;
                this.compact = compactNow;
                resize(w, h);
                relayout(this.railW);
            }
        } finally {
            this.fitting = false;
        }
    }

    static int roomy(int base, int roomy, int area, int screenW) {
        if (area <= 0) {
            return base;
        }
        int margin = screenW < NARROW_SCREEN ? ROOMY_MARGIN_NARROW : ROOMY_MARGIN;
        return Math.min(area, Math.min(roomy, Math.max(base, area - 2 * margin)));
    }

    private void resize(int w, int h) {
        if (this.mode != null || w == this.width && h == this.height) {
            return;
        }
        int left = this.areaW > 0 ? (this.areaW - w) / 2 : this.left;
        int top = this.areaH > 0 ? (this.areaH - h) / 2 : this.top;
        moveTo(left, top, w, h);
    }

    private void moveTo(int left, int top, int w, int h) {
        int dx = left - this.left;
        int dy = top - this.top;
        for (BaseComponent widget : this.widgets) {
            widget.x += dx;
            widget.y += dy;
        }
        this.left = left;
        this.top = top;
        this.width = w;
        this.height = h;
        this.headerRight = w - EDGE;
        this.bodyBottom = h - EDGE - this.bottomH;
        this.close.x = this.left + this.headerRight - 19;
        placeBottom();
    }

    private int fitWidth() {
        int rows = 0;
        Tab tab = shownTab();
        if (tab != null) {
            for (Row row : tab.rows) {
                rows = Math.max(rows, rowNeed(row));
            }
        }
        int header = titleX() + TextMeasure.width(this.title) + 4 + 19 + 4 + EDGE;
        int body = 2 * EDGE + Math.max(rows + ScrollComponent.BAR + 2,
                TextMeasure.width(word("minuit.settings.changed", "Modified only")) + 12 + 4
                        + TextMeasure.width(word("minuit.settings.undo", "Undo changes (%s)", 9)) + 12);
        return Math.max(MIN_WIDTH, Math.min(WIDTH, Math.max(Math.max(header, body), bottomNeed())));
    }

    private static int rowNeed(Row row) {
        int slot = SettingRowComponent.RESET + 6;
        if (row.kind != Kind.ROW) {
            return TextMeasure.width(row.titleNow()) + 8;
        }
        int control = Math.max(0, row.controlW < 0 ? 120 : row.controlW);
        if (row.bare) {
            return control + slot;
        }
        int line = 4 + TextMeasure.width(row.titleNow()) + 6 + control + slot;
        return Math.max(line, (int) Math.ceil(control / INLINE_SHARE) + 1);
    }

    private int fitHeight() {
        int above = this.content.y - (this.top + this.bodyY);
        return Math.min(HEIGHT, this.bodyY + above + this.content.contentHeight() + this.bottomH + bar() + EDGE);
    }

    private void placeAbove() {
        if (this.above != null) {
            this.widgets.remove(this.above);
            this.above = null;
        }
        int gap = 0;
        if (this.aboveMaker != null) {
            this.above = this.aboveMaker.apply(new Box("above", this.left + this.contentX + 2, this.top + this.bodyY,
                    lineWidth(), this.aboveH));
            if (this.above != null) {
                add(this.above);
                gap = this.aboveH + 4;
            }
        }
        this.content.y = this.top + this.bodyY + gap;
        this.content.heightGiven(this.bodyBottom - this.bodyY - gap - bar());
    }

    private int bar() {
        return this.undo.visible() && this.bottomH == 0 || this.changedChip.visible() && !this.railOn ? BAR_H : 0;
    }

    ScrollComponent list() {
        return this.content;
    }

    SidebarComponent rail() {
        return this.rail;
    }

    private void railPicked(SidebarComponent.Item item) {
        Runnable link = this.railLinks.get(item);
        if (link != null) {
            Tab shown = shownTab();
            this.rail.select(shown == null ? null : shown.item);
            link.run();
            return;
        }
        if (this.railSections) {
            for (Tab tab : this.tabs) {
                for (Row row : tab.rows) {
                    if (row.sectionItem == item) {
                        scrollTo(row.section);
                        return;
                    }
                }
            }
            return;
        }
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


    void rebuildContent() {
        if (this.aboveRow != null) {
            placeAbove();
        }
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
        if (shown == null && this.railSections) {
            List<Row> all = new ArrayList<>();
            for (Tab tab : this.tabs) {
                all.addAll(tab.rows);
            }
            shown = place(all);
        } else if (shown == null) {
            Tab tab = shownTab();
            shown = tab == null ? new ArrayList<>() : place(tab.rows);
        }
        alignSliders(shown);
        this.content.replaceChildren(shown);
        refresh();
        followScroll();
        fitShape();
    }

    private static void alignSliders(List<BaseComponent> rows) {
        List<SliderComponent> sliders = new ArrayList<>();
        int column = 0;
        for (BaseComponent row : rows) {
            if (row instanceof SettingRowComponent built && built.control() instanceof SliderComponent slider) {
                sliders.add(slider);
                column = Math.max(column, slider.valueWidth());
            }
        }
        for (SliderComponent slider : sliders) {
            slider.valueColumn = column;
        }
    }

    SettingRowComponent buildRow(Row row, int x, int y) {
        int at = row.tab == null ? -1 : row.tab.rows.indexOf(row);
        return buildRow(row, x, y, this.rowW, at >= 0 && groupPictured(row.tab.rows, at));
    }

    private SettingRowComponent buildRow(Row row, int x, int y, int width, boolean groupPictured) {
        String description = this.compact ? "" : row.descriptionNow();
        row.builtDescription = description;
        SettingRowComponent built;
        if (row.kind == Kind.GROUP) {
            built = new SettingRowComponent(new Box("group", x, y, width,
                    SettingRowComponent.heightFor(SettingRowComponent.Shape.HEADER, description,
                            SettingRowComponent.textWidth(SettingRowComponent.Shape.HEADER, width, 0, false), 0)),
                    row.titleNow(), description, null).shape(SettingRowComponent.Shape.HEADER).details(row.details);
        } else {
            boolean resettable = !row.tracked.isEmpty() || row.resetWith != null;
            boolean reserved = resettable || !row.bare && !row.ownsResetColumn && row.control != null;
            int slot = reserved ? SettingRowComponent.RESET + 6 : 0;
            boolean pictureSlot = row.picture == null && groupPictured;
            int lead = row.picture == null && !pictureSlot ? 0 : SettingRowComponent.PICTURE + 6;
            int cap = (int) (width * INLINE_SHARE);
            int wanted = row.controlW >= 0 ? row.controlW : row.fitW != null ? Math.min(cap, row.fitW.getAsInt()) : cap;
            int cellCap = row.spans ? (int) (this.rowW * INLINE_SHARE) : cap;
            SettingRowComponent.Shape shape = row.bare || wanted > (row.controlW < 0 ? cap : cellCap)
                    ? SettingRowComponent.Shape.STACKED : SettingRowComponent.Shape.INLINE;
            if (!row.bare && row.shapeWanted != null) {
                shape = row.shapeWanted;
                if (shape == SettingRowComponent.Shape.INLINE) {
                    wanted = Math.min(wanted, Math.max(0, width - slot - ONE_LINE_TEXT));
                }
            }
            int h;
            Box box;
            if (row.bare) {
                int controlH = row.heightAt != null ? Math.max(1, row.heightAt.applyAsInt(width - slot)) : row.controlH;
                h = SettingRowComponent.heightBare(controlH);
                box = new Box("control", x, y + 4, width - slot, controlH);
            } else if (shape == SettingRowComponent.Shape.INLINE) {
                h = SettingRowComponent.heightFor(shape, description,
                        Math.max(1, SettingRowComponent.textWidth(shape, width, wanted, reserved) - lead), row.controlH);
                box = new Box("control", x + width - slot - wanted, y + (h - row.controlH) / 2, wanted, row.controlH);
            } else {
                h = SettingRowComponent.heightFor(shape, description,
                        Math.max(1, SettingRowComponent.textWidth(shape, width, 0, reserved) - lead), row.controlH);
                box = new Box("control", x, y + h - 4 - row.controlH, width, row.controlH);
            }
            BaseComponent control = row.control.build(box);
            if (row.mark != null && control instanceof ToggleGroupComponent group) {
                group.marked(row.mark).markStyle(row.markStyle);
            } else if (row.mark != null && control instanceof DropdownComponent dropdown) {
                dropdown.marked(row.mark);
            }
            if (row.controlW < 0 && control != null && control.w > cellCap && row.shapeWanted == null) {
                shape = SettingRowComponent.Shape.STACKED;
                h = SettingRowComponent.heightFor(shape, description,
                        Math.max(1, SettingRowComponent.textWidth(shape, width, 0, reserved) - lead), row.controlH);
            }
            built = new SettingRowComponent(new Box("row", x, y, width, h), row.titleNow(), description, control)
                    .shape(shape).details(row.details).reserveResetSlot(reserved);
            if (row.picture != null) {
                built.picture(row.picture, row.pictureLetter);
            }
            built.pictureSlot = pictureSlot;
            if (row.shapeWanted == SettingRowComponent.Shape.INLINE && !row.bare) {
                built.keepText = ONE_LINE_TEXT;
            }
            if (resettable) {
                built.onReset(() -> reset(row))
                        .resetTip(word("minuit.settings.reset", "Reset to default"));
            }
        }
        if (row.titleFrom != null || row.descriptionFrom != null) {
            built.textFrom(row::titleNow, this.compact ? () -> "" : row::descriptionNow);
        }
        if (this.compact) {
            built.descriptionTip = row::descriptionNow;
        }
        if (row.detailsFrom != null) {
            built.detailsFrom(row.detailsFrom);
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

    static int segmentsWidth(List<String> names) {
        int widest = 0;
        for (String name : names) {
            widest = Math.max(widest, TextMeasure.width(name) + 10);
        }
        return widest * names.size();
    }

    private static int colorWidth(int swatches, String auto) {
        int w = swatches == 0 ? 0 : swatches * (SwatchPickerComponent.SIDE + 3) - 3 + 2 + 3;
        w += CHIP_H + 3 + TextMeasure.width("Pick...") + 12;
        if (auto != null) {
            w += TextMeasure.width(auto) + 12 + 3;
        }
        return w;
    }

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


    private void placeHeader() {
        int right = this.left + this.headerRight - 19 - 4;
        for (int i = this.headerButtons.size() - 1; i >= 0; i--) {
            ButtonComponent button = this.headerButtons.get(i);
            if (!button.visible()) {
                continue;
            }
            button.w = TextMeasure.width(button.label()) + 12;
            button.x = right - button.w;
            button.y = this.top + headerButtonY();
            right = button.x - HEADER_GAP;
        }
    }

    /**
     * A picture at the top of the rail, above its first entry and under the search, master switch and "Modified
     * only" filter: the page's badge, as a mod's icon on its theme page. {@code fit} gives the picture for the rail's
     * width, at most {@link #BADGE_H} tall, centred; null, or a picture 0 wide, leaves no room for it. Shown only while
     * the rail is.
     *
     * @since 2.3.0
     */
    @Incubating
    public SettingsPanel railBadge(java.util.function.IntFunction<IconArt> fit) {
        this.badge = fit;
        placeRail();
        return this;
    }

    private IconArt shownBadge() {
        return this.badge == null || !this.railOn ? null : this.badge.apply(this.railW);
    }

    private void placeRail() {
        int y = this.top + this.bodyY;
        if (this.search.visible()) {
            this.search.y = y;
            y += FIELD_H + 4;
        }
        if (this.masterSwitch != null) {
            this.masterSwitch.y = y;
            y += 12 + 4;
        }
        int barY = this.top + this.bodyBottom - HEADER_BUTTON_H;
        boolean chipInRail = this.changedChip.visible() && this.railOn;
        if (shownBadge() != null && !chipInRail) {
            this.badgeY = y;
            y += BADGE_H + 4;
        }
        if (this.changedChip.visible()) {
            if (this.railOn) {
                this.changedChip.x = this.left + this.railX;
                this.changedChip.w = this.railW;
                this.changedChip.y = y;
                y += HEADER_BUTTON_H + 4;
                if (shownBadge() != null) {
                    this.badgeY = y;
                    y += BADGE_H + 4;
                }
            } else {
                this.changedChip.w = TextMeasure.width(this.changedChip.label()) + 12;
                this.changedChip.x = this.left + this.contentX;
                this.changedChip.y = barY;
            }
        }
        if (this.bottomH > 0) {
            placeBottom();
        } else if (this.undo.visible()) {
            this.undo.w = TextMeasure.width(this.undo.label()) + 12;
            this.undo.x = this.left + this.contentX + this.contentW - this.undo.w;
            this.undo.y = barY;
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
        regrey();
        if (textsOutgrown()) {
            rebuildContent();
        }
        followScroll();
    }

    private boolean textsOutgrown() {
        if (this.compact) {
            return false;
        }
        for (Tab tab : this.tabs) {
            for (Row row : tab.rows) {
                if (row.built == null || row.descriptionFrom == null) {
                    continue;
                }
                String now = row.descriptionNow();
                if (now.equals(row.builtDescription)) {
                    continue;
                }
                int column = row.built.textWidth();
                if (SettingRowComponent.lines(now, column) != SettingRowComponent.lines(row.builtDescription, column)) {
                    return true;
                }
                row.builtDescription = now;
            }
        }
        return false;
    }

    /** Rail first, then the rows in order, then the header; the panel's own reading order would mix rail and rows. */
    @Override
    public List<BaseComponent> stops() {
        List<BaseComponent> order = new ArrayList<>();
        if (this.search.visible()) {
            order.add(this.search);
        }
        if (this.masterSwitch != null) {
            order.add(this.masterSwitch);
        }
        order.add(this.rail);
        if (this.above != null) {
            order.add(this.above);
        }
        order.add(this.content);
        order.addAll(this.bottomButtons);
        if (this.resetAllButton != null) {
            order.add(this.resetAllButton);
        }
        for (BaseComponent widget : readingOrder(this.widgets)) {
            if (!order.contains(widget)) {
                order.add(widget);
            }
        }
        List<BaseComponent> stops = new ArrayList<>();
        for (BaseComponent widget : order) {
            if (widget.visible() && widget.active() && widget.settled()) {
                for (BaseComponent stop : widget.stops()) {
                    if (stop.visible() && stop.active() && stop.settled()) {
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
        if (!this.footer.isEmpty() && this.railOn) {
            boxes.add(at(footerBox()));
        }
        return boxes;
    }

    private Box titleBox() {
        int right = this.headerRight - 19 - 4;
        for (ButtonComponent b : this.headerButtons) {
            if (b.visible()) {
                right = Math.min(right, b.x - this.left - 4);
            }
        }
        int titleY = this.mode == null ? 10 : this.headerTop + (this.headerH - 8) / 2;
        return new Box("title", titleX(), titleY, Math.max(1, right - titleX()), 10);
    }

    private int headerPlateRight() {
        int right = this.left + this.width - EDGE;
        for (ButtonComponent b : this.headerButtons) {
            if (b.visible()) {
                right = Math.min(right, b.x - HEADER_GAP);
            }
        }
        return right;
    }

    private Box footerBox() {
        return new Box("footer", this.railX + 2, this.bodyBottom - FOOTER_H + 2, this.railW - 4, 10);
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
            frame.panel(d, p, this.left, this.top, this.width, this.height);
            frame.header(d, p, this.left + EDGE, this.top + HEADER_Y, headerPlateRight() - this.left - EDGE, HEADER_H);
        } else {
            FullScreen.drawFrame(d, this.theme, this.mode, this.frame, true, this.look.isBarsOnly());
        }
        Box titleAt = at(titleBox());
        TitleFont titleFont = this.theme.frame().titleFont();
        if (titleFont != null && titleFont.width(this.title) <= titleAt.w()) {
            titleFont.draw(d, this.title, titleAt.x(), titleAt.y() + (titleAt.h() - titleFont.capHeight() + 1) / 2, p.text());
        } else if (TextMeasure.width(this.title) <= titleAt.w()) {
            d.textIn(this.title, titleAt, p.text());
        } else {
            d.textFit(this.title, titleAt.x(), titleAt.y(), titleAt.w(), p.text());
        }
        if (!this.railOn) {
            return;
        }
        IconArt badgeArt = shownBadge();
        if (badgeArt != null && badgeArt.width() > 0) {
            badgeArt.draw(d, this.left + this.railX + (this.railW - badgeArt.width()) / 2,
                    this.badgeY + (BADGE_H - badgeArt.height()) / 2, p.text(), 1F);
        }
        int rule = Shapes.alpha(p.textFaint(), 0x60);
        d.fill(this.left + this.railX + this.railW + 1, this.top + this.bodyY, this.left + this.railX + this.railW + 2,
                this.top + this.bodyBottom, rule);
        if (!this.footer.isEmpty()) {
            Box foot = at(footerBox());
            d.textFit(this.footer, foot.x(), foot.y(), foot.w(), p.textFaint());
        }
    }


    private String word(String key, String fallback, Object... args) {
        String text = this.words == null ? key : this.words.get(key, args);
        return text == null || text.equals(key) ? String.format(java.util.Locale.ROOT, fallback, args) : text;
    }

    static final class StatusText extends BaseComponent {
        static final int RESET_COLUMN = SettingRowComponent.RESET + 6;
        private final Supplier<String> value;

        StatusText(Box box, Supplier<String> value) {
            super(box);
            this.value = value;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            String text = this.value.get();
            if (text == null || text.isEmpty()) {
                return;
            }
            int room = Math.max(1, this.w - RESET_COLUMN);
            String shown = TextMeasure.draw().ellipsize(text, room);
            Palette p = theme.palette();
            d.text(shown, this.x + room - d.width(shown), this.y + (this.h - 8) / 2,
                    this.active() ? p.textSoft() : p.disabledText());
        }
    }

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
                part.active(this.active());
                x += part.w + GAP;
            }
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            place();
            if (!focused()) {
                this.parts.forEach(part -> part.focused(false));
            }
            for (BaseComponent part : this.parts) {
                part.draw(d, theme, mx, my, this.delta);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            place();
            for (BaseComponent part : this.parts) {
                part.focused(focused() && part.visible() && part.active() && part.takesFocus() && part.isOver(mx, my));
            }
            for (BaseComponent part : this.parts) {
                if (part.visible() && part.mouseClicked(mx, my, button)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        protected boolean takesFocus() {
            return this.parts.stream().anyMatch(BaseComponent::takesFocus);
        }

        @Override
        public boolean keyPressed(InputKey key, boolean shift) {
            for (BaseComponent part : this.parts) {
                if (part.focused() && part.keyPressed(key, shift)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        protected boolean capturesKeys() {
            return this.parts.stream().anyMatch(part -> part.focused() && part.capturesKeys());
        }

        @Override
        public boolean keyCaptured(KeyPress key) {
            for (BaseComponent part : this.parts) {
                if (part.focused() && part.capturesKeys() && part.keyCaptured(key)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean keyReleasedCaptured(KeyPress key) {
            for (BaseComponent part : this.parts) {
                if (part.focused() && part.keyReleasedCaptured(key)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean charTyped(int codepoint) {
            for (BaseComponent part : this.parts) {
                if (part.focused() && part.charTyped(codepoint)) {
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
                if (part.visible() && part.isOver(mx, my)) {
                    return part.tooltipAt(mx, my);
                }
            }
            return null;
        }

        @Override
        public Box tooltipAvoids(double mx, double my) {
            return tipBox(mx, my, false);
        }

        @Override
        public Box tooltipRoom(double mx, double my) {
            return tipBox(mx, my, true);
        }

        private Box tipBox(double mx, double my, boolean room) {
            place();
            for (BaseComponent part : this.parts) {
                if (part.visible() && part.isOver(mx, my)) {
                    return part.tooltipBox(mx, my, room);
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
