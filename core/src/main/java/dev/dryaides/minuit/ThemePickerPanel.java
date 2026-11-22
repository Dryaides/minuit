package dev.dryaides.minuit;

import dev.dryaides.minuit.client.ModIcons;
import dev.dryaides.minuit.internal.Accent;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.GameToasts;
import dev.dryaides.minuit.internal.ToastLeave;
import dev.dryaides.minuit.internal.ItemTips;
import dev.dryaides.minuit.internal.MinuitVersion;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The page a player picks the look of one mod's screens on, in tabs: Style (a card per family the mod is offered,
 * the shared ones and its own), Colours (a chip per chroma of the chosen family, then light, dark, glass or auto,
 * then the accent), Display (rows the host adds: background, UI scale, tooltips, whole game) and Advanced. Each
 * card is a {@link ThemePreview} drawn in the look it stands for. "Apply everywhere" hands the choice to every mod.
 * The page wears the mod's look, so a pick shows at once when the host builds a new page for it, on the same
 * {@link SettingsModel} so it reopens on the same tab and scroll; {@code client.ThemeScreen} is that host in game.
 *
 * <p>The theme choice is four settings in the model (family, chroma, variant, accent), so "Undo changes" counts a
 * family and an accent change apart.
 */
public final class ThemePickerPanel extends SettingsPanel {

    public static final int WIDTH = SettingsPanel.WIDTH;
    public static final int HEIGHT = SettingsPanel.HEIGHT;
    /** Family cards across at least; a wider panel holds more. */
    public static final int COLUMNS = 2;

    private static final int CARD_W = 107;
    private static final int CARD_H = 42;
    /** Room under a card for its shadow and the selection ring. */
    private static final int ROW_STEP = CARD_H + 8;
    private static final int GAP = 8;
    private static final int CHIP_H = 10;
    /** Chips across stop here: a palette chip narrower than this cuts its name. */
    private static final int CHIP_MIN_W = 100;
    /** Family cards across at most: past it a row reads as a strip, not a choice. */
    private static final int MOST_COLUMNS = 3;
    /** Room under a chip for the selection ring. */
    private static final int CHIP_STEP = CHIP_H + 6;
    /** UI scale steps either side of the game's GUI Scale. */
    private static final int SCALE_STEPS = 3;
    /** A mod's icon left of its row in "Other mods". */
    private static final int ROW_ICON = 20;

    // The boxes of the 2.0 page, which had no tabs. They no longer describe the page; kept until 3.0.
    @Deprecated public static final int FAMILY_ROWS = 2;
    @Deprecated public static final Box HEADER = new Box("header", 6, 6, 288, 18);
    @Deprecated public static final Box TITLE = new Box("title", 14, 10, 100, 10);
    @Deprecated public static final Box EVERY_MOD = new Box("every mod", 118, 7, 153, 14);
    @Deprecated public static final Box EVERY_MOD_SHORT = new Box("every mod", 118, 7, 113, 14);
    @Deprecated public static final Box DEMO = new Box("demo", 235, 7, 36, 14);
    @Deprecated public static final Box CLOSE = new Box("close", 275, 8, 15, 15);
    @Deprecated public static final Box FAMILY_LABEL = new Box("family label", 14, 28, 272, 10);
    @Deprecated public static final Box FAMILY_SCROLL = new Box("family scroll", 10, 39, 278, 101);
    @Deprecated public static final Box FAMILY_GRID = new Box("family cards", 12, 41, 268, CARD_H);
    @Deprecated public static final Box CHROMA_LABEL = new Box("chroma label", 14, 142, 272, 10);
    @Deprecated public static final Box CHROMA_SCROLL = new Box("chroma scroll", 10, 153, 278, 51);
    @Deprecated public static final Box CHROMA_GRID = new Box("chroma chips", 12, 155, 268, CHIP_H);
    @Deprecated public static final Box VARIANT_LABEL = new Box("variant label", 14, 206, 92, 10);
    @Deprecated public static final Box VARIANT_ROW = new Box("variant buttons", 108, 204, 180, 14);
    @Deprecated public static final Box ACCENT_LABEL = new Box("accent label", 14, 224, 92, 10);
    @Deprecated public static final Box ACCENT_ROW = new Box("accent swatches", 108, 222, 180, 14);
    @Deprecated public static final int HEIGHT_WITH_ITEM_TIPS = HEIGHT;
    @Deprecated public static final Box ITEM_TIPS_ROW = new Box("item tips", 14, 240, 272, 14);
    @Deprecated public static final int OPTION_ROW = 18;

    private static final String STYLE = "style";
    private static final String COLOURS = "colours";
    private static final String DISPLAY = "display";
    private static final String ADVANCED = "advanced";
    /** The tab id minuit 3.0 keeps for the same tab. */
    private static final String MODS = "mods";

    /**
     * A value and where it goes, shared by every page built on one model: the model keeps the settings of the
     * first page, and their getters and setters must read and reach the page shown now.
     */
    private static final class Slot<T> {
        T value;
        Consumer<T> sink = v -> { };
    }

    private static final Map<SettingsModel, Map<String, Slot<?>>> SLOTS = new WeakHashMap<>();

    private final Theme own;
    /** The family the mod's own theme draws with, or null: what the "Default" card picks with the mod's palette. */
    private final ThemeFamily ownFamily;
    private final ThemeChoice current;
    private final Consumer<ThemeChoice> pick;
    private boolean advanced;

    /**
     * @param own      the theme the hosting mod registered; its id is the mod whose look the page sets
     * @param current  the player's choice for that mod now, or null while it wears {@code own}
     * @param pick     a new choice for that mod, for the host to save and show; null clears the mod's choice
     *                 (the "Default" card, shown when the mod registered a theme of its own)
     * @param everyMod "Apply this theme everywhere", the first row of the "Other mods" tab on minuit's page only: {@code current}
     *                 for every mod, for the host to save; null clears every mod's choice while the mod wears its
     *                 own look
     * @param close    the cross: closes the screen and every page under it
     * @param back     the arrow: back to the page this one was opened from, or null when there is none
     */
    public ThemePickerPanel(Words words, int left, int top, Theme own, ThemeChoice current,
                            Consumer<ThemeChoice> pick, Consumer<ThemeChoice> everyMod, Runnable close,
                            Runnable back) {
        this(words, left, top, own, current, pick, everyMod, close, back, null);
    }

    /** @param demo the rail's "Demo" entry: opens the components in this look, or null for no entry */
    public ThemePickerPanel(Words words, int left, int top, Theme own, ThemeChoice current,
                            Consumer<ThemeChoice> pick, Consumer<ThemeChoice> everyMod, Runnable close,
                            Runnable back, Runnable demo) {
        this(words, left, top, own, current, pick, everyMod, close, back, demo, new SettingsModel());
    }

    /**
     * @param model the host's model, kept across the pages it builds after each pick: the page reopens on the same
     *              tab and scroll, and "Undo changes" returns to what the host's {@link SettingsModel#begin} saw
     */
    public ThemePickerPanel(Words words, int left, int top, Theme own, ThemeChoice current,
                            Consumer<ThemeChoice> pick, Consumer<ThemeChoice> everyMod, Runnable close,
                            Runnable back, Runnable demo, SettingsModel model) {
        super(pageTheme(own, current), words, left, top, model, pageTitle(words, own), close, back);
        this.own = own;
        this.ownFamily = Themes.ownFamily(own.id());
        ThemeChoice fallback = this.ownFamily != null ? ownDefault() : defaultChoice(own);
        this.current = current != null ? current : fallback;
        this.pick = choice -> pick.accept(isOwnDefault(choice) ? null : choice);
        search(false);
        footer("minuit " + MinuitVersion.VERSION);
        // minuit's page carries minuit's own icon: its theme id is its mod id
        railBadge(width -> ModIcons.fitted(own.id(), width - 8, SettingsPanel.BADGE_H));

        Slot<ThemeChoice> theme = slot("theme", this.current, this.pick);
        Setting<String> family = part(theme, "theme.family", fallback, c -> c.family());
        Setting<String> chroma = part(theme, "theme.chroma", fallback, c -> c.chroma());
        Setting<String> variant = part(theme, "theme.variant", fallback, c -> c.variant().id());
        Setting<String> accent = part(theme, "theme.accent", fallback, c -> c.accent());

        railHeading(words.get("minuit.picker.tab.look"));
        tab(STYLE, words.get("minuit.picker.tab.style"));
        group(words.get("minuit.picker.family"));
        addFamilies(family, chroma);
        sample();
        tab(COLOURS, words.get("minuit.picker.tab.colours"));
        addChromas(chroma);
        addVariants(variant);
        addAccents(accent);
        sample();
        railHeading(words.get("minuit.picker.tab.more"));
        tab(DISPLAY, words.get("minuit.picker.tab.display"));
        // Other mods and "Apply everywhere" belong to minuit's page: on a mod's page they read as that mod's.
        if (isMinuitPage(own)) {
            tab(MODS, words.get("minuit.picker.tab.mods"));
            boolean everyOn = current != null || hasOwnLook();
            action(words.get("minuit.picker.every_mod"), words.get("minuit.picker.every_mod_tip"),
                    words.get("minuit.picker.every_mod_button"), () -> {
                        if (everyOn) {
                            everyMod.accept(isOwnDefault(this.current) ? null : this.current);
                        }
                    });
        }
        if (demo != null) {
            railLink(words.get("minuit.demo.button"), demo);
        }
        if (hasOwnLook()) {
            advanced().action(words.get("minuit.picker.own_back"), words.get("minuit.picker.own_back_tip"),
                    words.get("minuit.settings.reset"), () -> pick.accept(null));
        }
    }

    /**
     * minuit's own page wears the look it sets; another mod's page wears the player's minuit look, so picking that
     * mod's look never reads as changing minuit's, and the mod's look shows in the {@link #sample}.
     */
    private static Theme pageTheme(Theme own, ThemeChoice current) {
        return isMinuitPage(own) ? Themes.resolve(own, current) : Themes.byId(ContainerTab.THEME_ID);
    }

    private static String pageTitle(Words words, Theme own) {
        return isMinuitPage(own) ? words.get("minuit.picker.title")
                : words.get("minuit.picker.title_of", Themes.ownName(own.id()));
    }

    private static boolean isMinuitPage(Theme own) {
        return ContainerTab.THEME_ID.equals(own.id());
    }

    /** "Preview": the look being edited, drawn on real components under the pickers. */
    private void sample() {
        Theme look = Themes.resolve(this.own, this.current);
        group(this.words.get("minuit.picker.sample"));
        block(LookSample.HEIGHT, box -> new LookSample(box, look, this.words));
    }

    public static int left(int screenWidth) {
        return SettingsPanel.left(screenWidth);
    }

    public static int top(int screenHeight) {
        return SettingsPanel.top(screenHeight);
    }

    /** Same as {@link #top(int)}: the page no longer grows with its rows. */
    public static int topWithItemTips(int screenHeight) {
        return top(screenHeight);
    }

    /** Same as {@link #top(int)}: the page no longer grows with its rows. */
    public static int top(int screenHeight, int rows) {
        return top(screenHeight);
    }

    /**
     * Adds the tooltips row to Display: who draws tooltips ({@link ItemTips}), from {@code mode}, {@code set}
     * saving each step. The setting is the player's for the whole game, whichever mod's page shows it.
     */
    public ThemePickerPanel itemTips(ItemTips mode, Consumer<ItemTips> set) {
        ItemTips[] all = ItemTips.values();
        Slot<Integer> slot = slot("item tips", (mode == null ? ItemTips.GAME : mode).ordinal(),
                i -> set.accept(all[i]));
        List<CyclerRowComponent.Option> options = new ArrayList<>(all.length);
        for (ItemTips tips : all) {
            options.add(new CyclerRowComponent.Option(this.words.get("minuit.picker.item_tips."
                    + tips.name().toLowerCase(java.util.Locale.ROOT)), this.words.get("minuit.picker.item_tips_tip")));
        }
        into(DISPLAY, () -> cycler(setting("item tips", ItemTips.GAME.ordinal(), slot), "", options));
        return this;
    }

    /**
     * Adds the toasts row to Display, under the tooltips row: who draws toasts ({@link GameToasts}), from
     * {@code mode}, {@code set} saving each step. The setting is the player's for the whole game, whichever mod's
     * page shows it.
     */
    @Incubating
    public ThemePickerPanel gameToasts(GameToasts mode, Consumer<GameToasts> set) {
        GameToasts[] all = GameToasts.values();
        Slot<Integer> slot = slot("game toasts", (mode == null ? GameToasts.GAME : mode).ordinal(),
                i -> set.accept(all[i]));
        List<CyclerRowComponent.Option> options = new ArrayList<>(all.length);
        for (GameToasts toasts : all) {
            options.add(new CyclerRowComponent.Option(this.words.get("minuit.picker.game_toasts."
                    + toasts.name().toLowerCase(java.util.Locale.ROOT)), this.words.get("minuit.picker.game_toasts_tip")));
        }
        into(DISPLAY, () -> cycler(setting("game toasts", GameToasts.GAME.ordinal(), slot), "", options));
        return this;
    }

    /**
     * Adds the toast leave row to Display, under the toasts row: how a toast minuit draws leaves
     * ({@link ToastLeave}), from {@code mode}, {@code set} saving each step. The player's for the whole game.
     */
    @Incubating
    public ThemePickerPanel toastLeave(ToastLeave mode, Consumer<ToastLeave> set) {
        ToastLeave[] all = ToastLeave.values();
        Slot<Integer> slot = slot("toast leave", (mode == null ? ToastLeave.FADE : mode).ordinal(),
                i -> set.accept(all[i]));
        List<CyclerRowComponent.Option> options = new ArrayList<>(all.length);
        for (ToastLeave leave : all) {
            options.add(new CyclerRowComponent.Option(this.words.get("minuit.picker.toast_leave."
                    + leave.name().toLowerCase(java.util.Locale.ROOT)), this.words.get("minuit.picker.toast_leave_tip")));
        }
        into(DISPLAY, () -> cycler(setting("toast leave", ToastLeave.FADE.ordinal(), slot), "", options));
        return this;
    }

    /**
     * Adds the switch "Theme the whole game" to Display: {@code on} as the player left it, {@code set} saving a
     * flip. The game's own screens follow the look of this page once the host applies it (in game, as the page
     * closes).
     */
    public ThemePickerPanel wholeGame(boolean on, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("whole game", on, set);
        into(DISPLAY, () -> toggle(setting("whole game", false, slot), this.words.get("minuit.picker.whole_game"),
                this.words.get("minuit.picker.whole_game_tip")));
        return this;
    }

    /**
     * Adds the switch "Bedrock hotbar" to Display: {@code on} as the player left it, {@code set} saving a flip. On,
     * the game's hotbar and the bars above it sit a few pixels up with a whole selection frame, as in Bedrock
     * Edition. The player's for the whole game.
     */
    public ThemePickerPanel bedrockHotbar(boolean on, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("bedrock hotbar", on, set);
        into(DISPLAY, () -> toggle(setting("bedrock hotbar", false, slot), this.words.get("minuit.picker.bedrock_hotbar"),
                this.words.get("minuit.picker.bedrock_hotbar_tip")));
        return this;
    }

    /**
     * Adds the switch "Chat bubbles over players" to Display: {@code on} as the player left it, {@code set} saving a
     * flip. The player's for the whole game.
     */
    public ThemePickerPanel chatBubbles(boolean on, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("chat bubbles", on, set);
        into(DISPLAY, () -> toggle(setting("chat bubbles", false, slot), this.words.get("minuit.picker.chat_bubbles"),
                this.words.get("minuit.picker.chat_bubbles_tip")));
        return this;
    }

    /**
     * Adds the "Bubbles per player" row to Display: {@code count} from {@code min} to {@code max}, {@code set} saving
     * each step, reset to {@code def}. Greyed while the chat bubbles switch on the page reads off.
     */
    public ThemePickerPanel chatBubbleMax(int count, int min, int max, int def, IntConsumer set) {
        Slot<Integer> slot = slot("chat bubble max", Math.max(min, Math.min(max, count)), set::accept);
        into(DISPLAY, () -> steps(setting("chat bubble max", def, slot), this.words.get("minuit.picker.chat_bubble_max"),
                this.words.get("minuit.picker.chat_bubble_max_desc"), min, max, 1, Integer::toString)
                .enabledWhen(this::chatBubblesOn));
        return this;
    }

    /** False when the chat bubbles switch exists and reads off. */
    private boolean chatBubblesOn() {
        Slot<?> on = SLOTS.getOrDefault(model(), Map.of()).get("chat bubbles");
        return on == null || !(on.value instanceof Boolean b) || b;
    }

    /**
     * Adds the switch "Fade screens while dragging" to Display: {@code on} as the player left it, {@code set} saving
     * a flip. Off, no screen fades while a value is dragged, whatever its mod asked. The player's for the whole game.
     */
    public ThemePickerPanel peekOnDrag(boolean on, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("peek on drag", on, set);
        into(DISPLAY, () -> toggle(setting("peek on drag", true, slot), this.words.get("minuit.picker.peek_on_drag"),
                this.words.get("minuit.picker.peek_on_drag_tip")));
        return this;
    }

    /**
     * Adds the background row to Display: steps through {@link ScreenBackground#all()} from {@code id}, {@code set}
     * saving each step. The setting is the player's for the whole game, whichever mod's page shows it.
     */
    public ThemePickerPanel background(String id, Consumer<String> set) {
        List<ScreenBackground> all = ScreenBackground.all();
        Slot<Integer> slot = slot("background", indexOf(all, ScreenBackground.byId(id).id()),
                i -> set.accept(all.get(i).id()));
        List<CyclerRowComponent.Option> options = new ArrayList<>(all.size());
        for (ScreenBackground b : all) {
            options.add(new CyclerRowComponent.Option(backgroundName(b.id()), ""));
        }
        into(DISPLAY, () -> cycler(setting("background", indexOf(all, ScreenBackground.byId(null).id()), slot),
                this.words.get("minuit.picker.background"), options));
        return this;
    }

    /**
     * Adds the UI scale row to Display: steps from the game's GUI Scale, 0 following it, {@code set} saving each
     * step; the row's reset goes back to following the GUI Scale. The setting is the player's for every minuit
     * screen.
     */
    public ThemePickerPanel uiScale(int steps, IntConsumer set) {
        Slot<Integer> slot = slot("ui scale", Math.max(-SCALE_STEPS, Math.min(SCALE_STEPS, steps)), set::accept);
        String auto = this.words.get("minuit.picker.ui_scale.auto");
        into(DISPLAY, () -> steps(setting("ui scale", 0, slot), this.words.get("minuit.picker.ui_scale"),
                this.words.get("minuit.picker.ui_scale_desc"), -SCALE_STEPS, SCALE_STEPS, 1,
                v -> v == 0 ? auto : v > 0 ? "+" + v : Integer.toString(v)));
        return this;
    }

    /**
     * Adds the screen opacity row to Display: {@code percent} from {@code min} to {@code max} in steps of 5, {@code set}
     * saving each step; the reset goes back to {@code def}. Greyed while the page wears a glass theme.
     */
    public ThemePickerPanel faceOpacity(int percent, int min, int max, int def, IntConsumer set) {
        Slot<Integer> slot = slot("face opacity", Math.max(min, Math.min(max, percent)), set::accept);
        into(DISPLAY, () -> slider(setting("face opacity", def, slot), this.words.get("minuit.picker.face_opacity"),
                this.words.get("minuit.picker.face_opacity_desc"), min, max, 5, v -> v + " %")
                .enabledWhen(() -> !glass()));
        return this;
    }

    /** Adds the switch "Blur behind full-screen menus" to Display, greyed while the page wears a glass theme. */
    public ThemePickerPanel fullScreenBlur(boolean on, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("full screen blur", on, set);
        into(DISPLAY, () -> toggle(setting("full screen blur", true, slot), this.words.get("minuit.picker.full_screen_blur"),
                this.words.get("minuit.picker.full_screen_blur_desc")).enabledWhen(() -> !glass()));
        return this;
    }

    /**
     * Adds the "Backdrop dimming" slider to Display: {@code percent} of black from {@code min} to {@code max} in steps
     * of 5 under full-screen menus, reset to {@code def}. Greyed under glass and while the screen opacity row reads 100.
     */
    @Incubating
    public ThemePickerPanel fullScreenDim(int percent, int min, int max, int def, IntConsumer set) {
        Slot<Integer> slot = slot("full screen dim", Math.max(min, Math.min(max, percent)), set::accept);
        into(DISPLAY, () -> slider(setting("full screen dim", def, slot), this.words.get("minuit.picker.full_screen_dim"),
                this.words.get("minuit.picker.full_screen_dim_desc"), min, max, 5, v -> v + " %")
                .enabledWhen(() -> !glass() && !opaqueFace()));
        return this;
    }

    /** True when the screen opacity row exists and reads 100: an opaque face hides the dim. */
    private boolean opaqueFace() {
        Slot<?> face = SLOTS.getOrDefault(model(), Map.of()).get("face opacity");
        return face != null && face.value instanceof Integer v && v >= 100;
    }

    /** True when the page's theme is glass: a glass theme sets its own face, so the two rows above do nothing. */
    private boolean glass() {
        Theme t = theme();
        return t.frame() instanceof GlassFrame || GlassPalette.isGlass(t.palette());
    }

    /**
     * Adds "Export as resource pack" to Advanced: {@code export} writes the look on show (family, chroma, variant,
     * accent) as a pack for the host to save and report.
     */
    public ThemePickerPanel exportPack(Consumer<ThemeChoice> export) {
        advanced().action(this.words.get("minuit.picker.export"), this.words.get("minuit.picker.export_tip"),
                this.words.get("minuit.picker.export_button"), () -> export.accept(this.current));
        return this;
    }

    // ---- settings over slots ----

    /** The model's slot for {@code id}, now holding {@code value} and reaching {@code sink}. */
    @SuppressWarnings("unchecked")
    private <T> Slot<T> slot(String id, T value, Consumer<T> sink) {
        Slot<T> slot = (Slot<T>) SLOTS.computeIfAbsent(model(), m -> new HashMap<>()).computeIfAbsent(id, k -> new Slot<>());
        slot.value = value;
        slot.sink = sink;
        return slot;
    }

    /** The model's setting {@code id}, added on the first page built on the model. */
    @SuppressWarnings("unchecked")
    private <T> Setting<T> setting(String id, T defaultValue, Slot<T> slot) {
        for (Setting<?> s : model().settings()) {
            if (s.id().equals(id)) {
                return (Setting<T>) s;
            }
        }
        return model().add(Setting.of(id, defaultValue, () -> slot.value, v -> {
            slot.value = v;
            slot.sink.accept(v);
        }));
    }

    /** One part of the theme choice as its own setting; "" while the mod wears its own look with no choice. */
    private Setting<String> part(Slot<ThemeChoice> theme, String id, ThemeChoice fallback,
                                 java.util.function.Function<ThemeChoice, String> of) {
        for (Setting<?> s : model().settings()) {
            if (s.id().equals(id)) {
                @SuppressWarnings("unchecked")
                Setting<String> found = (Setting<String>) s;
                return found;
            }
        }
        String own = this.own.id();
        return model().add(Setting.of(id, fallback == null ? "" : of.apply(fallback),
                () -> theme.value == null ? "" : of.apply(theme.value), v -> {
                    theme.value = with(own, theme.value, id, v);
                    theme.sink.accept(theme.value);
                }));
    }

    /** {@code c} with one part replaced; a family on no choice starts from that family's first chroma. */
    private static ThemeChoice with(String ownId, ThemeChoice c, String part, String v) {
        if (part.equals("theme.family")) {
            if (v == null || v.isEmpty()) {
                return null;
            }
            if (c == null) {
                ThemeFamily f = Themes.family(ownId, v);
                return new ThemeChoice(v, f == null ? "" : f.first().id(), ThemeChoice.Variant.AUTO);
            }
            return new ThemeChoice(v, c.chroma(), c.variant(), c.accent());
        }
        if (c == null) {
            return null;
        }
        return switch (part) {
            case "theme.chroma" -> new ThemeChoice(c.family(), v, c.variant(), c.accent());
            case "theme.variant" -> new ThemeChoice(c.family(), c.chroma(), ThemeChoice.Variant.parse(v), c.accent());
            default -> c.withAccent(v);
        };
    }

    /**
     * Lists, in the "Other mods" tab under "Apply this theme everywhere", every other mod that called
     * {@link Themes#register}, by the name it registered, each with a button that hands its id to {@code openPage}
     * for the host to open that mod's theme page.
     *
     * @since 2.3.0
     */
    @Incubating
    public ThemePickerPanel modsUsingMinuit(Consumer<String> openPage) {
        if (!isMinuitPage(this.own)) {
            return this;
        }
        List<String> ids = Themes.modIds();
        ids.remove(this.own.id());
        ids.sort(java.util.Comparator.comparing(id -> Themes.ownName(id).toLowerCase(java.util.Locale.ROOT)));
        if (ids.isEmpty()) {
            return this;
        }
        into(MODS, () -> {
            group(this.words.get("minuit.picker.mods.list"));
            for (String id : ids) {
                action(Themes.ownName(id), this.words.get("minuit.picker.mods.page_tip"),
                        this.words.get("minuit.picker.mods.open"), () -> openPage.accept(id));
                lead(ModIcons.square(id, ROW_ICON), ROW_ICON);
            }
        });
        return this;
    }

    /** Declares rows in tab {@code id} while a later tab exists. */
    private void into(String id, Runnable rows) {
        this.addingTo = id;
        try {
            rows.run();
        } finally {
            this.addingTo = null;
        }
    }

    /** The Advanced tab, declared on first use so a page without its rows shows none. */
    private ThemePickerPanel advanced() {
        if (!this.advanced) {
            tab(ADVANCED, this.words.get("minuit.picker.tab.advanced"));
            this.advanced = true;
        }
        return this;
    }

    private static int indexOf(List<ScreenBackground> all, String id) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id().equals(id)) {
                return i;
            }
        }
        return 0;
    }

    private String backgroundName(String id) {
        String key = "minuit.background." + id;
        String name = this.words.get(key);
        return name == null || name.equals(key) ? id : name;
    }

    // ---- rows of the theme ----

    /** One card of a grid: the look it shows, its name, what a click picks. */
    private record Card(Theme look, String name, ThemeChoice choice) {
    }

    private void addFamilies(Setting<String> family, Setting<String> chroma) {
        List<Card> cards = new ArrayList<>();
        Card chosen = null;
        if (hasOwnLook()) {
            // A null choice is "no choice": the host clears the mod's entry.
            Card own = new Card(this.own, this.words.get("minuit.picker.family.default"), null);
            cards.add(own);
            if (this.current == null || this.ownFamily != null && this.current.ownChroma()
                    && chosenFamily() == this.ownFamily) {
                chosen = own;
            }
        }
        Card ownCard = chosen;
        for (ThemeFamily f : Themes.families(this.own.id())) {
            ThemeFamily.Chroma first = f.first();
            Card card = new Card(look(f, first), named(f.nameKey(), f.id()),
                    new ThemeChoice(f.id(), first.id(), variant(), accent()));
            cards.add(card);
            if (ownCard == null && f == chosenFamily()) {
                chosen = card;
            }
        }
        grid(cards, chosen, true, CARD_W, CARD_H, ROW_STEP,
                (d, theme, card, cell, glow, selected) -> ThemePreview.paint(d, theme, card.look(), card.name(), cell,
                        glow, selected));
        tracks(family, chroma);
    }

    private void addChromas(Setting<String> chromaSetting) {
        ThemeFamily family = chosenFamily();
        if (family == null) {
            group(this.words.get("minuit.picker.own_note"));
            return;
        }
        group(this.words.get("minuit.picker.chroma"));
        List<Card> cards = new ArrayList<>();
        Card chosen = null;
        List<ThemeFamily.Chroma> chromas = new ArrayList<>();
        if (hasOwnLook()) {
            chromas.add(Themes.ownChroma(this.own));
        }
        chromas.addAll(family.chromas());
        for (ThemeFamily.Chroma chroma : chromas) {
            String name = ThemeChoice.OWN_CHROMA.equals(chroma.id()) ? Themes.ownName(this.own.id())
                    : named(chroma.nameKey(), chroma.id());
            Card card = new Card(look(family, chroma), name,
                    new ThemeChoice(family.id(), chroma.id(), variant(), accent()));
            cards.add(card);
            if (chroma == chosenChroma(family)) {
                chosen = card;
            }
        }
        grid(cards, chosen, false, 0, CHIP_H, CHIP_STEP,
                (d, theme, card, cell, glow, selected) -> ThemePreview.paintPalette(d, theme, card.look(), card.name(),
                        cell, glow, selected));
        tracks(chromaSetting);
    }

    /**
     * A full-width block of cards, as many across as the width holds: family cards at their own size, at least
     * {@link #COLUMNS}; palette chips ({@code cellW} 0) spread over the row, each at least {@link #CHIP_MIN_W}.
     */
    private void grid(List<Card> cards, Card chosen, boolean cardsAtSize, int cellW, int cellH, int step,
                      GridComponent.GlowingCell<Card> paint) {
        block(width -> Math.max(1, rows(cards.size(), columns(cardsAtSize, width - 4))) * step + 2, box -> {
            int columns = columns(cardsAtSize, box.w() - 4);
            int w = cellW == 0 ? box.w() - 4 : columns * cellW + (columns - 1) * GAP;
            return new GridComponent<>(new Box("cards", box.x() + 2, box.y() + 2, w, cellH), columns, cellH, GAP,
                    step - cellH, cards, GridComponent.glowing(paint), card -> this.pick.accept(card.choice()))
                    .selected(chosen)
                    .deselectOnEmpty(false);
        });
    }

    /** Cards across in {@code width}: never under {@link #COLUMNS}, never over {@link #MOST_COLUMNS}. */
    static int columns(boolean cardsAtSize, int width) {
        int cell = cardsAtSize ? CARD_W : CHIP_MIN_W;
        int fit = (width + GAP) / (cell + GAP);
        return Math.max(COLUMNS, Math.min(MOST_COLUMNS, fit));
    }

    private static int rows(int cards, int columns) {
        return (cards + columns - 1) / columns;
    }

    private void addVariants(Setting<String> variantSetting) {
        ThemeFamily family = chosenFamily();
        ThemeFamily.Chroma chroma = family == null ? null : chosenChroma(family);
        ThemeChoice.Variant[] variants = {ThemeChoice.Variant.LIGHT, ThemeChoice.Variant.DARK, ThemeChoice.Variant.GLASS,
                ThemeChoice.Variant.AUTO};
        List<String> labels = new ArrayList<>(variants.length);
        int w = 0;
        for (ThemeChoice.Variant v : variants) {
            String label = this.words.get("minuit.picker." + v.id());
            labels.add(label);
            w += TextMeasure.width(label) + 10;
        }
        int width = w;
        custom(this.words.get("minuit.picker.variant"), this.words.get("minuit.picker.variant_desc"), 14, box -> {
            Set<Integer> on = new LinkedHashSet<>();
            if (chroma != null) {
                on.add(java.util.Arrays.asList(variants).indexOf(variant()));
            }
            ToggleGroupComponent group = new ToggleGroupComponent(
                    new Box("variants", box.x() + box.w() - Math.min(width, box.w()), box.y(), Math.min(width, box.w()), box.h()),
                    labels, ToggleGroupComponent.Mode.SINGLE, on, picked -> {
                        if (!picked.isEmpty() && this.current != null) {
                            ThemeChoice.Variant v = variants[picked.iterator().next()];
                            this.pick.accept(new ThemeChoice(this.current.family(), this.current.chroma(), v, accent()));
                        }
                    }).required(true);
            for (int i = 0; i < variants.length; i++) {
                group.disabled(i, chroma == null || !chroma.has(variants[i]));
            }
            return group;
        }).tracks(variantSetting).enabledWhen(() -> chroma != null);
    }

    /** A header, then "None", a swatch per {@link Accent#presets()} and a field for a custom hex code. */
    private void addAccents(Setting<String> accentSetting) {
        boolean on = chosenFamily() != null;
        List<Accent> presets = Accent.presets();
        group(this.words.get("minuit.picker.accent"));
        block(16, box -> {
            SettingsPanel.Strip strip = new SettingsPanel.Strip(new Box("accent", box.x() + 2, box.y(), box.w() - 4, 14));
            String noneLabel = this.words.get("minuit.picker.accent_none");
            ButtonComponent none = strip.add(ButtonComponent.small(new Box("accent none", 0, 0,
                    TextMeasure.width(noneLabel) + 12, 14), noneLabel, () -> this.pick.accept(this.current.withAccent(""))));
            none.selected(on && accent().isEmpty());
            int[] colours = new int[presets.size()];
            String[] names = new String[presets.size()];
            int at = -1;
            for (int i = 0; i < presets.size(); i++) {
                colours[i] = presets.get(i).on(this.theme.palette());
                names[i] = this.words.get("minuit.picker.accent." + presets.get(i).id());
                if (on && presets.get(i).id().equals(accent())) {
                    at = i;
                }
            }
            strip.add(new SwatchPickerComponent(new Box("accents", 0, 0, 0, 0), colours, at,
                    i -> this.pick.accept(this.current.withAccent(presets.get(i).id())))
                    .columns(colours.length).names(names));
            String hexLabel = this.words.get("minuit.picker.accent_custom");
            strip.add(new TextFieldComponent(new Box("accent hex", 0, 0, Math.max(50, TextMeasure.width(hexLabel) + 12), 14),
                    Accent.isHex(accent()) ? accent() : "", text -> {
                        if (Accent.isHex(text) && this.current != null) {
                            this.pick.accept(this.current.withAccent(text));
                        }
                    }).placeholder(hexLabel).maxLength(7));
            return strip;
        }).tracks(accentSetting).enabledWhen(() -> on);
    }

    // ---- the choice ----

    /** True when the mod registered a look of its own, one the player can go back to. */
    private boolean hasOwnLook() {
        return Themes.isRegistered(this.own.id());
    }

    /** The mod's own look as a choice: its family and its palette, as the mod made it. */
    private ThemeChoice ownDefault() {
        return new ThemeChoice(this.ownFamily.id(), ThemeChoice.OWN_CHROMA, ThemeChoice.Variant.AUTO);
    }

    /**
     * True for the choice that only restates the mod's own look; it is saved as no choice, so the mod keeps
     * following its registered theme (and stays marked own-look under a global choice).
     */
    private boolean isOwnDefault(ThemeChoice choice) {
        return choice != null && this.ownFamily != null && choice.equals(ownDefault());
    }

    /** The kit's default look, as the choice that selects it, while {@code own} still wears it and the player picked nothing. */
    private static ThemeChoice defaultChoice(Theme own) {
        boolean wearsDefault = !Themes.isRegistered(own.id());
        boolean offered = Themes.family(own.id(), Themes.defaultTheme().id()) != null;
        return wearsDefault && offered
                ? new ThemeChoice(Themes.defaultTheme().id(), Themes.defaultTheme().id(), ThemeChoice.Variant.LIGHT)
                : null;
    }

    private String accent() {
        return this.current == null ? "" : this.current.accent();
    }

    /** The picked family, or null while the mod wears its own look or for a family it is not offered. */
    private ThemeFamily chosenFamily() {
        return this.current == null ? null : Themes.family(this.own.id(), this.current.family());
    }

    private ThemeChoice.Variant variant() {
        return this.current == null ? ThemeChoice.Variant.AUTO : this.current.variant();
    }

    private ThemeFamily.Chroma chosenChroma(ThemeFamily family) {
        if (this.current.ownChroma() && hasOwnLook()) {
            return Themes.ownChroma(this.own);
        }
        ThemeFamily.Chroma chroma = family.chroma(this.current.chroma());
        return chroma != null ? chroma : family.first();
    }

    /** A chroma as its card shows it: in the variant the player chose. */
    private Theme look(ThemeFamily family, ThemeFamily.Chroma chroma) {
        return new Theme(family.id(), chroma.palette(variant()), family.frame());
    }

    /** The translated name, or for a pack that ships no language file its id as words: "bedrock_img" reads "Bedrock img". */
    private String named(String key, String id) {
        String name = this.words.get(key);
        if (!name.equals(key) || id == null || id.isEmpty()) {
            return name;
        }
        String plain = id.replace('_', ' ').replace('-', ' ');
        return Character.toUpperCase(plain.charAt(0)) + plain.substring(1);
    }
}
