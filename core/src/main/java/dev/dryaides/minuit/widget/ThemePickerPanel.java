package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Minuit;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.internal.GlassFrame;
import dev.dryaides.minuit.internal.GlassPalette;
import dev.dryaides.minuit.theme.ScreenBackground;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.client.ModIcons;
import dev.dryaides.minuit.internal.UiScale;
import dev.dryaides.minuit.internal.Accent;
import dev.dryaides.minuit.internal.GameArea;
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
 * card is a {@link ThemePreview} drawn in the look it stands for. "Apply this theme everywhere", on the "Mods using
 * minuit" tab, hands the choice to every mod.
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
    private static final int ROW_STEP = CARD_H + 8;
    private static final int GAP = 8;
    private static final int CHIP_H = 10;
    private static final int CHIP_MIN_W = 100;
    private static final int MOST_COLUMNS = 3;
    private static final int CHIP_STEP = CHIP_H + 6;
    private static final int SCALE_STEPS = UiScale.STEPS;

    private static final String STYLE = "style";
    private static final String COLOURS = "colours";
    private static final String DISPLAY = "display";
    private static final String ADVANCED = "advanced";
    private static final String MODS = "mods";
    private static final String MY_COLOURS = "my_colours";

    /**
     * A value and where it goes, shared by every page built on one model: the model keeps the settings of the
     * first page, and their getters and setters must read and reach the page shown now.
     */
    private static final class Slot<T> {
        T value;
        T def;
        Consumer<T> sink = v -> { };
    }

    private static final Map<SettingsModel, Map<String, Slot<?>>> SLOTS = new WeakHashMap<>();

    private final Theme own;
    private final ThemeFamily ownFamily;
    private final ThemeChoice current;
    private final Consumer<ThemeChoice> pick;
    private final Consumer<ThemeChoice> everyMod;
    private final boolean choiceSet;
    private Runnable demo;
    private boolean advanced;

    /**
     * @param own      the theme the hosting mod registered; its id is the mod whose look the page sets
     * @param current  the player's choice for that mod now, or null while it wears {@code own}
     * @param pick     a new choice for that mod, for the host to save and show; null clears the mod's choice
     *                 (the "Default" card, shown when the mod registered a theme of its own)
     * @param everyMod "Apply this theme everywhere", the first row of the "Other mods" tab
     *                 ({@link #modsUsingMinuit}): {@code current} for every mod, for the host to save with the
     *                 whole-game theme on; null clears every mod's choice while the mod wears its own look. A null
     *                 consumer shows no such row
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
        this.everyMod = everyMod;
        this.choiceSet = current != null;
        this.demo = demo;
        footer("minuit " + MinuitVersion.VERSION);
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
        if (!isMinuitPage(own)) {
            demoEntry();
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

    private void demoEntry() {
        if (this.demo != null) {
            railLink(this.words.get("minuit.demo.button"), this.demo);
            this.demo = null;
        }
    }

    @Override
    public SettingsPanel tab(String id, String title) {
        if ("help".equals(id)) {
            demoEntry();
        }
        return super.tab(id, title);
    }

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
        return itemTips(mode, ItemTips.GAME, Source.NONE, set);
    }

    /** As {@link #itemTips(ItemTips, Consumer)}, the reset landing on {@code back} and the tip naming {@code from}. */
    public ThemePickerPanel itemTips(ItemTips mode, ItemTips back, Source from, Consumer<ItemTips> set) {
        ItemTips[] all = ItemTips.values();
        Slot<Integer> slot = slot("item tips", (mode == null ? ItemTips.GAME : mode).ordinal(),
                i -> set.accept(all[i]));
        List<CyclerRowComponent.Option> options = new ArrayList<>(all.length);
        for (ItemTips tips : all) {
            options.add(new CyclerRowComponent.Option(this.words.get("minuit.picker.item_tips."
                    + tips.name().toLowerCase(java.util.Locale.ROOT)), this.words.get("minuit.picker.item_tips_tip."
                    + tips.name().toLowerCase(java.util.Locale.ROOT)) + from.note(this.words)));
        }
        into(DISPLAY, () -> cycler(setting("item tips", (back == null ? ItemTips.GAME : back).ordinal(), slot), "", options));
        return this;
    }

    /**
     * Adds the toasts row to Display, under the tooltips row: who draws toasts ({@link GameToasts}), from
     * {@code mode}, {@code set} saving each step. The setting is the player's for the whole game, whichever mod's
     * page shows it.
     */
    @Incubating
    public ThemePickerPanel gameToasts(GameToasts mode, Consumer<GameToasts> set) {
        return gameToasts(mode, GameToasts.GAME, Source.NONE, set);
    }

    /** As {@link #gameToasts(GameToasts, Consumer)}, the reset landing on {@code back} and the tip naming {@code from}. */
    public ThemePickerPanel gameToasts(GameToasts mode, GameToasts back, Source from, Consumer<GameToasts> set) {
        GameToasts[] all = GameToasts.values();
        Slot<Integer> slot = slot("game toasts", (mode == null ? GameToasts.GAME : mode).ordinal(),
                i -> set.accept(all[i]));
        List<CyclerRowComponent.Option> options = new ArrayList<>(all.length);
        for (GameToasts toasts : all) {
            options.add(new CyclerRowComponent.Option(this.words.get("minuit.picker.game_toasts."
                    + toasts.name().toLowerCase(java.util.Locale.ROOT)), this.words.get("minuit.picker.game_toasts_tip."
                    + toasts.name().toLowerCase(java.util.Locale.ROOT)) + from.note(this.words)));
        }
        into(DISPLAY, () -> cycler(setting("game toasts", (back == null ? GameToasts.GAME : back).ordinal(), slot), "", options));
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
     * Where a switch's value comes from while the player's file holds none: the modpack's settings, the mods that
     * asked, or nothing ({@link #NONE}, the player's own or the default). The switch's tip says it.
     */
    public record Source(boolean modpack, java.util.Set<String> mods) {
        public static final Source NONE = new Source(false, java.util.Set.of());

        String note(Words words) {
            if (this.modpack) {
                return " " + words.get("minuit.picker.from_modpack");
            }
            return this.mods.isEmpty() ? "" : " " + words.get("minuit.picker.from_ask", String.join(", ", new java.util.TreeSet<>(this.mods)));
        }
    }

    /**
     * Adds the switch "Theme the whole game" to Display: {@code on} as the player left it, {@code set} saving a
     * flip. The game's own screens follow the look of this page once the host applies it (in game, as the page
     * closes).
     */
    public ThemePickerPanel wholeGame(boolean on, boolean back, Source from, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("whole game", on, set);
        into(DISPLAY, () -> toggle(setting("whole game", back, slot), this.words.get("minuit.picker.whole_game"),
                this.words.get("minuit.picker.whole_game_tip") + from.note(this.words)));
        return this;
    }

    /**
     * Adds the row of one game area to Display ({@link GameArea}): the main theme, off (the whole-game areas only),
     * or a family in its first chroma, {@code set} saving each step. {@code pack} is what the row's reset returns to,
     * the modpack's pick or the main theme; a step onto it saves null, so the player's key is unset and a later pack
     * update still reaches the player. {@code packSets} marks the pack's option "(modpack)". {@code edit}, when not
     * null, adds an "Edit" row under it that opens the full picker for the area. The whole-game areas grey out while
     * the whole-game switch reads off, Tooltips and Toasts while their mode row does not read Themed.
     */
    @Incubating
    public ThemePickerPanel gameArea(GameArea area, GameArea.Pick pick, GameArea.Pick pack, boolean packSets,
                                     Consumer<GameArea.Pick> set, Runnable edit) {
        List<ThemeFamily> families = Themes.families(this.own.id());
        List<GameArea.Pick> picks = new ArrayList<>();
        picks.add(GameArea.Pick.MAIN);
        if (area.wholeGame()) {
            picks.add(GameArea.Pick.OFF);
        }
        int first = picks.size();
        for (ThemeFamily f : families) {
            GameArea.Pick at = pick != null && pick.choice() != null && pick.choice().family().equals(f.id()) ? pick
                    : pack != null && pack.choice() != null && pack.choice().family().equals(f.id()) ? pack
                    : GameArea.Pick.of(new ThemeChoice(f.id(), f.first().id(), variant(), ""));
            picks.add(at);
        }
        int index = indexOf(picks, pick, first, families);
        int packIndex = indexOf(picks, pack, first, families);
        List<CyclerRowComponent.Option> options = new ArrayList<>(picks.size());
        for (int i = 0; i < picks.size(); i++) {
            GameArea.Pick p = picks.get(i);
            String name = i < first ? this.words.get(p.off() ? "minuit.picker.area.off" : "minuit.picker.area.main")
                    : named(families.get(i - first).nameKey(), families.get(i - first).id());
            ThemeFamily f = i < first ? null : families.get(i - first);
            if (f != null && (!f.first().id().equals(p.choice().chroma()) || !p.choice().accent().isEmpty())) {
                name += " " + this.words.get("minuit.picker.area.custom");
            }
            if (packSets && i == packIndex) {
                name += " " + this.words.get("minuit.picker.area.modpack");
            }
            String tip = i >= first ? "minuit.picker.area.tip_theme"
                    : p.off() ? "minuit.picker.area.tip_off" : "minuit.picker.area.tip_main";
            options.add(new CyclerRowComponent.Option(name, this.words.get(tip)));
        }
        String id = "area " + area.name();
        Slot<Integer> slot = slot(id, index, i -> set.accept(i == packIndex ? null : picks.get(i)));
        String title = areaName(area);
        java.util.function.BooleanSupplier on = area.wholeGame() ? () -> switchOn("whole game")
                : area == GameArea.TOOLTIPS ? () -> modeThemed("item tips", ItemTips.THEMED.ordinal())
                : () -> modeThemed("game toasts", GameToasts.THEMED.ordinal());
        into(DISPLAY, () -> {
            cycler(setting(id, packIndex, slot), title, options).enabledWhen(on);
            if (edit != null) {
                action(this.words.get("minuit.picker.area.edit_title", title), "",
                        this.words.get("minuit.picker.area.edit"), edit)
                        .enabledWhen(() -> on.getAsBoolean() && slot.value >= first);
            }
        });
        return this;
    }

    /** The area's name on the settings page. */
    public String areaName(GameArea area) {
        return this.words.get("minuit.picker.area." + area.name().toLowerCase(java.util.Locale.ROOT));
    }

    private static int indexOf(List<GameArea.Pick> picks, GameArea.Pick pick, int first, List<ThemeFamily> families) {
        if (pick == null || pick.choice() == null) {
            return pick != null && pick.off() && first > 1 ? 1 : 0;
        }
        for (int i = 0; i < families.size(); i++) {
            if (families.get(i).id().equals(pick.choice().family())) {
                return first + i;
            }
        }
        return 0;
    }

    private boolean switchOn(String id) {
        Slot<?> on = SLOTS.getOrDefault(model(), Map.of()).get(id);
        return on == null || !(on.value instanceof Boolean b) || b;
    }

    private boolean modeThemed(String id, int themed) {
        Slot<?> mode = SLOTS.getOrDefault(model(), Map.of()).get(id);
        return mode == null || !(mode.value instanceof Integer i) || i == themed;
    }

    /**
     * Adds the switch "Theme tab on inventories" to Display: {@code on} as the player or the modpack left it,
     * {@code set} saving a flip. The tab on the game's container screens opens this page.
     */
    @Incubating
    public ThemePickerPanel themeTab(boolean on, boolean back, Source from, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("theme tab", on, set);
        into(DISPLAY, () -> toggle(setting("theme tab", back, slot), this.words.get("minuit.picker.theme_tab"),
                this.words.get("minuit.picker.theme_tab_tip") + from.note(this.words)));
        return this;
    }

    /**
     * Adds the switch "Themed player list" to Display: {@code on} as the player or the modpack left it, {@code set}
     * saving a flip. On, minuit's card ({@link PlayerListOverlay}) replaces the game's list while the list key is held;
     * off is the player's "vanilla", which no modpack or server overrides.
     */
    @Incubating
    public ThemePickerPanel playerList(boolean on, boolean back, Source from, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("player list", on, set);
        into(DISPLAY, () -> toggle(setting("player list", back, slot), this.words.get("minuit.picker.player_list"),
                this.words.get("minuit.picker.player_list_tip") + from.note(this.words)));
        return this;
    }

    /**
     * Adds the switch "Bedrock hotbar" to Display: {@code on} as the player left it, {@code set} saving a flip. On,
     * the game's hotbar and the bars above it sit a few pixels up with a whole selection frame, as in Bedrock
     * Edition. The player's for the whole game.
     */
    public ThemePickerPanel bedrockHotbar(boolean on, Consumer<Boolean> set) {
        return bedrockHotbar(on, false, Source.NONE, set);
    }

    /** As {@link #bedrockHotbar(boolean, Consumer)}, the reset landing on {@code back} and the tip naming {@code from}. */
    public ThemePickerPanel bedrockHotbar(boolean on, boolean back, Source from, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("bedrock hotbar", on, set);
        into(DISPLAY, () -> toggle(setting("bedrock hotbar", back, slot), this.words.get("minuit.picker.bedrock_hotbar"),
                this.words.get("minuit.picker.bedrock_hotbar_tip") + from.note(this.words)));
        return this;
    }

    /**
     * Adds the switch "Chat bubbles over players" to Display: {@code on} as the player left it, {@code set} saving a
     * flip. The player's for the whole game.
     */
    public ThemePickerPanel chatBubbles(boolean on, boolean back, Source from, Consumer<Boolean> set) {
        Slot<Boolean> slot = slot("chat bubbles", on, set);
        into(DISPLAY, () -> toggle(setting("chat bubbles", back, slot), this.words.get("minuit.picker.chat_bubbles"),
                this.words.get("minuit.picker.chat_bubbles_tip") + from.note(this.words)));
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
     * Adds the UI scale row to Display: steps from the game's GUI Scale, 0 following it, then Auto past the last
     * step ({@link UiScale#AUTO} stored), {@code set} saving each choice; the row's reset goes back to following the
     * GUI Scale. The setting is the player's for every minuit screen.
     */
    public ThemePickerPanel uiScale(int steps, IntConsumer set) {
        int autoPick = SCALE_STEPS + 1;
        int shown = steps == UiScale.AUTO ? autoPick : Math.max(-SCALE_STEPS, Math.min(SCALE_STEPS, steps));
        Slot<Integer> slot = slot("ui scale", shown, v -> set.accept(v == autoPick ? UiScale.AUTO : v));
        String game = this.words.get("minuit.picker.ui_scale.game");
        String auto = this.words.get("minuit.picker.ui_scale.auto");
        into(DISPLAY, () -> steps(setting("ui scale", 0, slot), this.words.get("minuit.picker.ui_scale"),
                this.words.get("minuit.picker.ui_scale_desc"), -SCALE_STEPS, autoPick, 1,
                v -> v == autoPick ? auto : v == 0 ? game : v > 0 ? "+" + v : Integer.toString(v)));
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

    private boolean opaqueFace() {
        Slot<?> face = SLOTS.getOrDefault(model(), Map.of()).get("face opacity");
        return face != null && face.value instanceof Integer v && v >= 100;
    }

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


    @SuppressWarnings("unchecked")
    private <T> Slot<T> slot(String id, T value, Consumer<T> sink) {
        Slot<T> slot = (Slot<T>) SLOTS.computeIfAbsent(model(), m -> new HashMap<>()).computeIfAbsent(id, k -> new Slot<>());
        slot.value = value;
        slot.sink = sink;
        return slot;
    }

    @SuppressWarnings("unchecked")
    private <T> Setting<T> setting(String id, T defaultValue, Slot<T> slot) {
        slot.def = defaultValue;
        for (Setting<?> s : model().settings()) {
            if (s.id().equals(id)) {
                return (Setting<T>) s;
            }
        }
        return model().add(Setting.withLiveDefault(id, () -> slot.def, () -> slot.value, v -> {
            slot.value = v;
            slot.sink.accept(v);
        }));
    }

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
     * A mod using minuit, as the "Other mods" tab lists it: the features it asked for ({@link Minuit.Features#turnOn}
     * or its metadata, empty for a mod that only registered a theme), whether the player grants them, and whether
     * minuit's theme dresses its screens; {@code hasHud} when it has parts on the HUD, which the HUD editor moves.
     */
    public record AskingMod(String id, String name, java.util.Set<Feature> features, boolean granted, boolean themed,
                            boolean hasHud) {

        public AskingMod(String id, String name, java.util.Set<Feature> features, boolean granted, boolean themed) {
            this(id, name, features, granted, themed, false);
        }
    }

    /**
     * Adds the tab "My colours": the inspect trigger, the player's colour profiles (Punchy's layout: Load, Rename,
     * Duplicate, Delete per profile, a name field with New and New from current), and sharing (copy and paste a
     * profile as text, a resource pack of the global layer). {@code rebuild} builds the page again after a change;
     * {@code exportPack} writes the pack and returns its path, or null when there is nothing to export.
     */
    @Internal
    public ThemePickerPanel playerColours(Runnable rebuild, java.util.concurrent.Callable<java.nio.file.Path> exportPack,
                                          java.util.function.Supplier<String> inspectKey) {
        dev.dryaides.minuit.internal.ColorProfiles colors = dev.dryaides.minuit.internal.HostState.colors();
        Runnable changed = () -> {
            colors.save();
            rebuild.run();
        };
        tab(MY_COLOURS, this.words.get("minuit.picker.tab.my_colours"));
        custom(this.words.get("minuit.colours.trigger"), this.words.get("minuit.colours.trigger_tip"), 14,
                box -> new KeybindFieldComponent(box, this.words, ColorInspect.triggerBinding(this.words)));
        stacked();
        status(this.words.get("minuit.colours.inspect_key"), this.words.get("minuit.colours.inspect_key_tip"), inspectKey);

        group(this.words.get("minuit.colours.profiles"));
        String active = colors.active();
        String[] typed = {""};
        custom(this.words.get("minuit.colours.name"), this.words.get("minuit.colours.name_tip"), 14,
                box -> new TextFieldComponent(box, "", t -> typed[0] = t).maxLength(32));
        stacked();
        action(this.words.get("minuit.colours.new"), this.words.get("minuit.colours.new_tip"),
                this.words.get("minuit.colours.new_button"), () -> {
                    colors.create(typed[0], false);
                    changed.run();
                });
        action(this.words.get("minuit.colours.copy_current"), this.words.get("minuit.colours.copy_current_tip"),
                this.words.get("minuit.colours.new_button"), () -> {
                    colors.create(typed[0].isBlank() && active != null ? active : typed[0], true);
                    changed.run();
                });
        for (String name : colors.names()) {
            boolean on = name.equals(active);
            String title = on ? this.words.get("minuit.colours.active_name", name) : name;
            custom(title, "", 14, box -> {
                StackComponent row = new StackComponent(box).vertical(false).gap(2);
                int w = Math.max(20, (box.w() - 6) / 4);
                row.add(new ButtonComponent(new Box("load", 0, 0, w, box.h()),
                        this.words.get(on ? "minuit.colours.unload" : "minuit.colours.load"), () -> {
                            colors.activate(on ? null : name);
                            changed.run();
                        }).compact(true).role(on ? ButtonComponent.Role.SECONDARY : ButtonComponent.Role.PRIMARY));
                row.add(new ButtonComponent(new Box("rename", 0, 0, w, box.h()), this.words.get("minuit.colours.rename"), () -> {
                    if (colors.rename(name, typed[0])) {
                        changed.run();
                    }
                }).compact(true).tooltip(this.words.get("minuit.colours.rename_tip")));
                row.add(new ButtonComponent(new Box("duplicate", 0, 0, w, box.h()), this.words.get("minuit.colours.duplicate"), () -> {
                    colors.duplicate(name);
                    changed.run();
                }).compact(true));
                row.add(new ButtonComponent(new Box("delete", 0, 0, w, box.h()), this.words.get("minuit.colours.delete"), () -> {
                    colors.delete(name);
                    changed.run();
                }).compact(true).role(ButtonComponent.Role.DESTRUCTIVE)
                        .clickToConfirm(this.words.get("minuit.colours.delete_confirm"), 3000));
                return row;
            });
        }
        if (active != null) {
            action(this.words.get("minuit.colours.clear"), this.words.get("minuit.colours.clear_tip"),
                    this.words.get("minuit.colours.clear_button"), () -> {
                        colors.clear();
                        changed.run();
                    });
        }

        group(this.words.get("minuit.colours.share"));
        String[] said = {""};
        if (active != null) {
            action(this.words.get("minuit.colours.copy"), this.words.get("minuit.colours.copy_tip"),
                    this.words.get("minuit.colours.copy_button"), () -> {
                        TextFieldComponent.clipboard().set(colors.export(active));
                        said[0] = this.words.get("minuit.colours.copied");
                    });
        }
        action(this.words.get("minuit.colours.paste"), this.words.get("minuit.colours.paste_tip"),
                this.words.get("minuit.colours.paste_button"), () -> {
                    if (colors.importText(TextFieldComponent.clipboard().get()) != null) {
                        changed.run();
                    } else {
                        said[0] = this.words.get("minuit.colours.paste_bad");
                    }
                });
        if (active != null) {
            action(this.words.get("minuit.colours.pack"), this.words.get("minuit.colours.pack_tip"),
                    this.words.get("minuit.colours.pack_button"), () -> {
                        try {
                            java.nio.file.Path zip = exportPack.call();
                            said[0] = zip == null ? this.words.get("minuit.colours.pack_none")
                                    : this.words.get("minuit.colours.pack_done", zip.getFileName().toString());
                        } catch (Exception e) {
                            said[0] = this.words.get("minuit.colours.pack_none");
                        }
                    });
        }
        status("", "", () -> said[0]);
        return this;
    }

    /**
     * Adds the tab "Other mods". At its top, when the page was built with an "Apply everywhere" consumer, the row
     * "Apply this theme everywhere". Then one block per mod in {@code mods}: its icon and name, a switch for minuit's
     * theme on its screens ({@code themed} saves a flip with the mod's id; null shows no such switch) and, for a mod
     * that asked for features, a switch naming them: on grants the asks; off withholds them, so they turn nothing on,
     * and another mod's ask still counts ({@code set} saves a flip). No tab when there is nothing to show.
     */
    @Incubating
    public ThemePickerPanel modsUsingMinuit(List<AskingMod> mods, java.util.function.BiConsumer<String, Boolean> themed,
                                            java.util.function.BiConsumer<String, Boolean> set) {
        return modsUsingMinuit(mods, themed, set, null);
    }

    /**
     * As {@link #modsUsingMinuit(List, java.util.function.BiConsumer, java.util.function.BiConsumer)}, with the row
     * "Edit HUD" at the top of the tab, for every mod's HUD parts, and an "Edit HUD" button in the block of each mod
     * that has some ({@link AskingMod#hasHud}); {@code editHud} opens the editor on a mod's id, or on every mod for
     * null. Null shows neither.
     */
    @Incubating
    public ThemePickerPanel modsUsingMinuit(List<AskingMod> mods, java.util.function.BiConsumer<String, Boolean> themed,
                                            java.util.function.BiConsumer<String, Boolean> set,
                                            Consumer<String> editHud) {
        return modsUsingMinuit(mods, themed, set, editHud, null);
    }

    /**
     * Lists, in the "Other mods" tab under "Apply this theme everywhere", every other mod that called
     * {@link Themes#register}, by the name it registered, each with a button that hands its id to {@code openPage}
     * for the host to open that mod's theme page. Nothing on a mod's own page.
     *
     * @since 2.3.0
     */
    @Incubating
    public ThemePickerPanel modsUsingMinuit(Consumer<String> openPage) {
        if (!isMinuitPage(this.own)) {
            return this;
        }
        List<AskingMod> mods = new ArrayList<>();
        for (String id : Themes.registeredIds()) {
            if (!id.equals(this.own.id())) {
                mods.add(new AskingMod(id, Themes.ownName(id), java.util.Set.of(), true, true));
            }
        }
        return modsUsingMinuit(mods, null, null, null, openPage);
    }

    /**
     * As {@link #modsUsingMinuit(List, java.util.function.BiConsumer, java.util.function.BiConsumer, Consumer)}, with
     * an "Open" button in the block of each mod that called {@link Themes#register}: {@code openPage} opens that
     * mod's theme page. Null shows none.
     */
    @Incubating
    public ThemePickerPanel modsUsingMinuit(List<AskingMod> mods, java.util.function.BiConsumer<String, Boolean> themed,
                                            java.util.function.BiConsumer<String, Boolean> set,
                                            Consumer<String> editHud, Consumer<String> openPage) {
        boolean anyHud = false;
        for (AskingMod mod : mods) {
            anyHud |= mod.hasHud();
        }
        boolean hudRow = editHud != null && anyHud;
        if (mods.isEmpty() && this.everyMod == null) {
            return this;
        }
        tab(MODS, this.words.get("minuit.picker.tab.mods"));
        if (this.everyMod != null) {
            Consumer<ThemeChoice> every = this.everyMod;
            boolean everyOn = this.choiceSet || hasOwnLook();
            action(this.words.get("minuit.picker.every_mod"), this.words.get("minuit.picker.every_mod_tip"),
                    this.words.get("minuit.picker.every_mod_button"), () -> {
                        if (everyOn) {
                            every.accept(isOwnDefault(this.current) ? null : this.current);
                        }
                    });
        }
        if (hudRow) {
            action(this.words.get("minuit.hud.edit_all"), this.words.get("minuit.hud.edit_all_tip"),
                    this.words.get("minuit.hud.edit"), () -> editHud.accept(null));
        }
        for (AskingMod mod : mods) {
            String name = mod.name().isEmpty() ? mod.id() : mod.name();
            String letter = name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT);
            group(name);
            boolean pictured = false;
            if (openPage != null && Themes.isRegistered(mod.id()) && !mod.id().equals(this.own.id())) {
                action(this.words.get("minuit.picker.title_of", name), this.words.get("minuit.picker.mods.page_tip"),
                        this.words.get("minuit.picker.mods.open"), () -> openPage.accept(mod.id()));
                picture(() -> dev.dryaides.minuit.internal.ModIcons.of(mod.id()), letter);
                pictured = true;
            }
            if (themed != null) {
                Slot<Boolean> look = slot("theme " + mod.id(), mod.themed(), on -> themed.accept(mod.id(), on));
                toggle(setting("theme " + mod.id(), true, look), this.words.get("minuit.picker.mods.themed"),
                        this.words.get("minuit.picker.mods.themed_tip"));
                if (!pictured) {
                    picture(() -> dev.dryaides.minuit.internal.ModIcons.of(mod.id()), letter);
                    pictured = true;
                }
            }
            if (!mod.features().isEmpty()) {
                List<String> asked = new ArrayList<>();
                for (Feature f : mod.features()) {
                    asked.add(this.words.get("minuit.feature." + f.name().toLowerCase(java.util.Locale.ROOT)));
                }
                Slot<Boolean> slot = slot("mod " + mod.id(), mod.granted(), on -> set.accept(mod.id(), on));
                toggle(setting("mod " + mod.id(), true, slot), this.words.get("minuit.picker.mods.grant"),
                        this.words.get("minuit.picker.mods.asks", String.join(", ", asked)));
                if (!pictured) {
                    picture(() -> dev.dryaides.minuit.internal.ModIcons.of(mod.id()), letter);
                    pictured = true;
                }
            }
            if (editHud != null && mod.hasHud()) {
                action(this.words.get("minuit.hud.edit_mod"), this.words.get("minuit.hud.edit_mod_tip"),
                        this.words.get("minuit.hud.edit"), () -> editHud.accept(mod.id()));
                if (!pictured) {
                    picture(() -> dev.dryaides.minuit.internal.ModIcons.of(mod.id()), letter);
                }
            }
        }
        return this;
    }

    private void into(String id, Runnable rows) {
        this.addingTo = id;
        try {
            rows.run();
        } finally {
            this.addingTo = null;
        }
    }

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


    private boolean hasOwnLook() {
        return Themes.isRegistered(this.own.id());
    }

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

    private static ThemeChoice defaultChoice(Theme own) {
        boolean wearsDefault = !Themes.isRegistered(own.id());
        boolean offered = Themes.family(own.id(), Themes.DEFAULT_CHOICE.family()) != null;
        return wearsDefault && offered ? Themes.DEFAULT_CHOICE : null;
    }

    private String accent() {
        return this.current == null ? "" : this.current.accent();
    }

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

    private Theme look(ThemeFamily family, ThemeFamily.Chroma chroma) {
        return new Theme(family.id(), chroma.palette(variant()), family.frame());
    }

    private String named(String key, String id) {
        String name = this.words.get(key);
        if (!name.equals(key) || id == null || id.isEmpty()) {
            return name;
        }
        String plain = id.replace('_', ' ').replace('-', ' ');
        return Character.toUpperCase(plain.charAt(0)) + plain.substring(1);
    }
}
