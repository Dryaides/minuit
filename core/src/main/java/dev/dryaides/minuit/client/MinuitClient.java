package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.widget.HudMode;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ItemTips;
import dev.dryaides.minuit.theme.ScreenBackground;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.internal.ThemeChoices;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.LayoutStore;
import dev.dryaides.minuit.widget.ThemePickerPanel;
import dev.dryaides.minuit.internal.ClientConfigFile;
import dev.dryaides.minuit.internal.ClientKey;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.FeatureAsks;
import dev.dryaides.minuit.internal.LayoutFile;
import dev.dryaides.minuit.internal.UiScale;
import dev.dryaides.minuit.internal.port.Platform;

import java.io.IOException;
import java.nio.file.Path;

/**
 * The player's side of the kit, kept in {@code config/minuit-client.json}: the theme choices, handed
 * to {@link Themes#choose} so every {@code Themes.byId} wears them, and the reduced-motion flag, set
 * on {@link BaseComponent#reducedMotion} for every animated widget.
 */
public final class MinuitClient {

    private static volatile ClientConfigFile.Settings settings;
    private static volatile ClientConfigFile.Settings pack;
    private static volatile LayoutStore layouts;

    private MinuitClient() {
    }

    /** The player's choices, read once on first call; the loader entry points ask at client start. */
    public static ThemeChoices themeChoices() {
        return settings().choices();
    }

    /** The player's reduced-motion flag, read with the theme choices. */
    public static boolean reducedMotion() {
        return settings().get(HostState.REDUCED_MOTION);
    }

    /** Sets the reduced-motion flag for every widget from the next frame on and saves it. */
    public static void reducedMotion(boolean value) {
        save(settings().with(HostState.REDUCED_MOTION, value));
    }

    /** The stored UI scale steps that mean Auto: the scale comes from the window size, not from the game's GUI Scale. */
    @Incubating
    public static final int UI_SCALE_AUTO = UiScale.AUTO;

    /** How many GUI scale steps minuit draws away from the game's GUI Scale; 0 follows it, {@link #UI_SCALE_AUTO} is Auto. */
    @Incubating
    public static int uiScaleSteps() {
        return settings().get(UiScale.KEY);
    }

    /** Sets the UI scale steps for screens and HUD built from now on and saves them; 0 follows the GUI Scale,
     * {@link #UI_SCALE_AUTO} picks from the window size. */
    @Incubating
    public static void uiScaleSteps(int steps) {
        save(settings().with(UiScale.KEY, steps));
    }

    /** The player's {@link HudMode}: FULL, MINIMAL or IMMERSIVE; FULL by default. F1 still hides everything. */
    @Incubating
    public static HudMode hudMode() {
        return settings().get(HostState.HUD_MODE);
    }

    /** Sets the player's HUD mode from the next frame on and saves it; HIDDEN or null reads as FULL. */
    @Incubating
    public static void hudMode(HudMode mode) {
        save(settings().with(HostState.HUD_MODE, mode));
    }

    /**
     * The GUI scale minuit draws at: the game's {@code gameGuiScale} moved by the player's steps, kept between 1 and
     * the largest scale the window holds. A mod drawing its own HUD divides this by {@code gameGuiScale} for its push.
     *
     * @param guiWidth the game's GUI width, which gives the framebuffer width with {@code gameGuiScale}
     */
    @Incubating
    public static int uiScale(int gameGuiScale, int guiWidth, int guiHeight) {
        return UiScale.effective(gameGuiScale, uiScaleSteps(), guiWidth, guiHeight);
    }

    /** The player's motion style over every mod's, or null when they chose none. */
    public static MotionStyle motion() {
        return settings().get(HostState.MOTION);
    }

    /** Sets the player's motion style for every widget from the next frame on and saves it; null gives each mod its own. */
    public static void motion(MotionStyle value) {
        save(settings().with(HostState.MOTION, value));
    }

    /** Where the theme tab sits on the game's container screens, read with the theme choices. */
    public static ClientConfigFile.TabPlace containerTab() {
        return settings().get(ContainerTab.KEY);
    }

    /** True while {@code feature} is on, the settings read on the first call. */
    public static boolean on(Feature feature) {
        settings();
        return HostState.on(feature);
    }

    /** Shows or hides the theme tab on the game's container screens, at its place, and saves it as the player's. */
    public static void themeTab(boolean shown) {
        ClientConfigFile.TabPlace now = settings().get(ContainerTab.KEY);
        ClientConfigFile.TabPlace next = new ClientConfigFile.TabPlace(shown, now.offsetX(), now.offsetY());
        save(settings().with(ContainerTab.KEY, next.equals(inherited(ContainerTab.KEY)) ? null : next));
    }

    /** True when the player chose to draw every tooltip of the game in minuit's theme; off by default. */
    public static boolean themedItemTips() {
        return settings().get(ItemTips.KEY) == ItemTips.THEMED;
    }

    /** Who draws tooltips, the player's choice; the game's own by default. */
    public static ItemTips itemTips() {
        return settings().get(ItemTips.KEY);
    }

    /** Draws tooltips as {@code value} says from the next frame on, and saves it. */
    public static void itemTips(ItemTips value) {
        pick(ItemTips.KEY, value);
    }

    /** The held item's card ({@code HeldItemCard}): the player's choice, else the modpack's, else true when a mod asked, else null. */
    public static Boolean heldItemCard() {
        return settings().get(dev.dryaides.minuit.internal.HeldCardLines.KEY);
    }

    /** Shows the held item's card, or the game's own name line, from the next change on, and saves it. */
    public static void heldItemCard(boolean value) {
        pick(dev.dryaides.minuit.internal.HeldCardLines.KEY, value);
    }

    /** Who draws toasts, the player's choice; the game's own by default. */
    @Incubating
    public static dev.dryaides.minuit.internal.GameToasts gameToasts() {
        return settings().get(dev.dryaides.minuit.internal.GameToasts.KEY);
    }

    /** Draws toasts as {@code value} says from the next frame on, and saves it. */
    @Incubating
    public static void gameToasts(dev.dryaides.minuit.internal.GameToasts value) {
        pick(dev.dryaides.minuit.internal.GameToasts.KEY, value);
    }

    /** How a toast minuit draws leaves, the player's choice; a fade by default. */
    @Incubating
    public static dev.dryaides.minuit.internal.ToastLeave toastLeave() {
        return settings().get(dev.dryaides.minuit.internal.ToastLeave.KEY);
    }

    /** Toasts minuit draws leave as {@code value} says from the next frame on, and saves it. */
    @Incubating
    public static void toastLeave(dev.dryaides.minuit.internal.ToastLeave value) {
        save(settings().with(dev.dryaides.minuit.internal.ToastLeave.KEY, value));
    }

    /** True when the player chose to restyle the game's own screens in minuit's theme ({@code WholeGame}); off by default. */
    public static boolean wholeGame() {
        return settings().get(dev.dryaides.minuit.internal.WholeGame.KEY);
    }

    /** What the modpack puts on the game's menus (background, logo, decor), or null. Not API. */
    public static dev.dryaides.minuit.internal.MenuLook menuLook() {
        return settings().get(dev.dryaides.minuit.internal.MenuLook.KEY);
    }

    /** The pictures the modpack places around the game's container screens; empty when none. Not API. */
    public static java.util.List<dev.dryaides.minuit.internal.MenuLook.Piece> containerDecor() {
        return settings().get(dev.dryaides.minuit.internal.MenuLook.CONTAINERS);
    }

    /** The modpack's pointer picture, or null. Not API. */
    public static dev.dryaides.minuit.internal.MenuLook.Cursor cursorLook() {
        return settings().get(dev.dryaides.minuit.internal.MenuLook.CURSOR);
    }

    /** Saves the whole-game choice; the game applies it when the theme page closes. */
    public static void wholeGame(boolean value) {
        flag(dev.dryaides.minuit.internal.WholeGame.KEY, value);
    }

    /** The theme picked for {@code area}: the player's, else the modpack's, else the main theme. */
    public static dev.dryaides.minuit.internal.GameArea.Pick areaPick(dev.dryaides.minuit.internal.GameArea area) {
        return settings().get(area.key);
    }

    /** Saves the player's pick for {@code area}; null unsets it, back to the modpack's pick or the main theme. */
    public static void areaPick(dev.dryaides.minuit.internal.GameArea area, dev.dryaides.minuit.internal.GameArea.Pick pick) {
        save(settings().with(area.key, pick));
    }

    /** True when the modpack sets a pick for {@code area}. */
    public static boolean areaPackSets(dev.dryaides.minuit.internal.GameArea area) {
        return settings().packSets(area.key);
    }

    /** The modpack's pick for {@code area}, what the row's reset returns to; the main theme when it sets none. */
    public static dev.dryaides.minuit.internal.GameArea.Pick areaPackPick(dev.dryaides.minuit.internal.GameArea area) {
        settings();
        ClientConfigFile.Settings p = pack;
        return p == null ? dev.dryaides.minuit.internal.GameArea.Pick.MAIN : p.get(area.key);
    }

    /** True when the player or the modpack set minuit's card in place of the game's player list; off by default. */
    @Incubating
    public static boolean playerList() {
        return settings().get(dev.dryaides.minuit.internal.ServerPlayerList.KEY);
    }

    /** Draws minuit's card (true) or the game's list (false) from the next frame on, and saves it as the player's. */
    @Incubating
    public static void playerList(boolean value) {
        flag(dev.dryaides.minuit.internal.ServerPlayerList.KEY, value);
    }

    /** True when the game's hotbar sits where Bedrock Edition draws it ({@code bedrockHotbar} in the config); off by default. */
    public static boolean bedrockHotbar() {
        return settings().get(dev.dryaides.minuit.internal.BedrockHotbar.KEY);
    }

    /** Lifts the game's hotbar to the Bedrock place, or puts it back, from the next frame on, and saves it. */
    public static void bedrockHotbar(boolean value) {
        pick(dev.dryaides.minuit.internal.BedrockHotbar.KEY, value);
    }

    /**
     * Each mod using minuit (one that registered a theme or asked for features), with whether the player grants its asks
     * and lets minuit's theme dress its screens, for the "Other mods" tab; a mod with HUD parts is listed too.
     * minuit itself is left out.
     */
    public static java.util.List<dev.dryaides.minuit.widget.ThemePickerPanel.AskingMod> askingMods() {
        java.util.Set<String> withheld = settings().withheld();
        java.util.Set<String> own = settings().get(dev.dryaides.minuit.internal.OwnScreens.KEY);
        java.util.Map<String, java.util.Set<Feature>> mods = new java.util.TreeMap<>(FeatureAsks.byMod());
        for (String id : Themes.registeredIds()) {
            if (!ContainerTab.THEME_ID.equals(id)) {
                mods.putIfAbsent(id, java.util.Set.of());
            }
        }
        java.util.Set<String> hud = new java.util.HashSet<>();
        for (dev.dryaides.minuit.widget.HudPart p : dev.dryaides.minuit.widget.HudLayer.main().parts()) {
            if (!ContainerTab.THEME_ID.equals(p.modId)) {
                hud.add(p.modId);
                mods.putIfAbsent(p.modId, java.util.Set.of());
            }
        }
        java.util.List<dev.dryaides.minuit.widget.ThemePickerPanel.AskingMod> out = new java.util.ArrayList<>();
        mods.forEach((id, features) -> out.add(new dev.dryaides.minuit.widget.ThemePickerPanel.AskingMod(id,
                FeatureAsks.nameOf(id), features, !withheld.contains(id), !own.contains(id), hud.contains(id))));
        return out;
    }

    /**
     * Opens minuit's HUD editor on {@code modId}'s HUD parts, the other mods' dimmed and locked, or on every mod's for
     * null: for a mod's own "Edit HUD" button. The screen open now is where the editor goes back to. Any thread.
     */
    public static void editHud(String modId) {
        dev.dryaides.minuit.internal.port.ScreenBridge screens = Platform.screens();
        if (screens != null) {
            screens.onGameThread(() -> screens.openHudEditor(modId));
        }
    }

    /**
     * Lets minuit's theme dress {@code modId}'s screens (true) or keeps them in the theme the mod registered (false),
     * for screens built from now on, saved in the player's file. A list equal to the modpack's is not kept.
     */
    public static void themedMod(String modId, boolean themed) {
        java.util.Set<String> next = new java.util.TreeSet<>(settings().get(dev.dryaides.minuit.internal.OwnScreens.KEY));
        if (themed) {
            next.remove(modId);
        } else {
            next.add(modId);
        }
        pick(dev.dryaides.minuit.internal.OwnScreens.KEY, java.util.Set.copyOf(next));
    }

    /**
     * "Apply this theme everywhere": {@code picked} for every mod's screens, none kept out, and the whole-game theme on
     * where this game version has it. The whole-game switch goes through the player's setting like a flip of its row,
     * so a reset still returns to the modpack's or an ask's value.
     */
    public static void applyEverywhere(ThemeChoice picked) {
        save(settings().withChoices(themeChoices().everyMod(picked))
                .with(dev.dryaides.minuit.internal.OwnScreens.KEY, null));
        if (dev.dryaides.minuit.internal.WholeGame.supported()) {
            wholeGame(true);
        }
    }

    /**
     * Grants or withholds {@code modId}'s asks for this player, saved in the player's file; a withheld mod's asks turn
     * nothing on, another mod's still do. A list equal to the modpack's is not kept, so a reset lands on it.
     */
    public static void grantMod(String modId, boolean granted) {
        java.util.Set<String> next = new java.util.TreeSet<>(settings().withheld());
        if (granted) {
            next.remove(modId);
        } else {
            next.add(modId);
        }
        save(settings().with(FeatureAsks.WITHHELD, next.equals(inherited(FeatureAsks.WITHHELD)) ? null : java.util.Set.copyOf(next)));
    }

    /** The player's own settings, key by key as the file holds them: what differs from the defaults, for a bug report. */
    public static java.util.Map<String, String> changedSettings() {
        return settings().ownEntries();
    }

    /** True when a player's chat line shows as a speech bubble over that player ({@code chatBubbles} in the config); off by default. */
    public static boolean chatBubbles() {
        return settings().get(dev.dryaides.minuit.internal.ChatBubbles.KEY);
    }

    /** Switches chat bubbles on or off for this player, saved as the player's; a mod asks with {@code Minuit.features().turnOn} instead. */
    public static void chatBubbles(boolean value) {
        flag(dev.dryaides.minuit.internal.ChatBubbles.KEY, value);
    }

    /** How many chat bubbles stack over one player before the oldest goes ({@code chatBubbleMax} in the config); 3 by default. */
    public static int chatBubbleMax() {
        return settings().get(dev.dryaides.minuit.internal.ChatBubbles.STACK_KEY);
    }

    /** Sets how many chat bubbles stack over one player, 1 to 5, saved in the client config. */
    public static void chatBubbleMax(int value) {
        save(settings().with(dev.dryaides.minuit.internal.ChatBubbles.STACK_KEY, value));
    }

    /**
     * False when the player keeps every screen whole while a value is dragged ({@code peekOnDrag} in the config),
     * whatever a mod asked with {@code PanelComponent.peekOnDrag}; on by default.
     */
    public static boolean peekOnDrag() {
        return settings().get(HostState.PEEK_ON_DRAG);
    }

    /** Lets screens fade while a value is dragged, or keeps them whole, saved in the client config. */
    public static void peekOnDrag(boolean value) {
        save(settings().with(HostState.PEEK_ON_DRAG, value));
    }

    /** What minuit screens draw behind their panel, the player's pick for the whole game; {@link ScreenBackground#NONE}'s by default. */
    public static ScreenBackground background() {
        return ScreenBackground.byId(settings().get(HostState.BACKGROUND));
    }

    /** Draws background {@code id} behind every minuit screen from the next frame on, and saves it. */
    public static void background(String id) {
        save(settings().with(HostState.BACKGROUND, id == null || id.equals(ScreenBackground.NONE) ? null : id));
    }

    /** The opacity of every minuit face, in percent from 0 to 100; 80 by default. */
    @Incubating
    public static int faceOpacity() {
        return settings().get(HostState.FACE_OPACITY);
    }

    /** Draws faces at {@code percent} (clamped to 0..100, in steps of 5) from the next frame on, and saves it. */
    @Incubating
    public static void faceOpacity(int percent) {
        int stepped = Math.round(percent / 5f) * 5;
        save(settings().with(HostState.FACE_OPACITY, stepped));
    }

    /** True when full-screen minuit screens keep the game's blur behind the face; on by default. */
    @Incubating
    public static boolean fullScreenBlur() {
        return settings().get(HostState.FULL_SCREEN_BLUR);
    }

    /** Turns the blur behind full-screen minuit screens on or off from the next frame on, and saves it. */
    @Incubating
    public static void fullScreenBlur(boolean value) {
        save(settings().with(HostState.FULL_SCREEN_BLUR, value));
    }

    /** How dark minuit lays the backdrop under a full-screen face, in percent of black; 75 by default. */
    @Incubating
    public static int fullScreenDim() {
        return settings().get(HostState.FULL_SCREEN_DIM);
    }

    /** Dims the backdrop of full-screen minuit screens at {@code percent} (clamped, in steps of 5) and saves it. */
    @Incubating
    public static void fullScreenDim(int percent) {
        save(settings().with(HostState.FULL_SCREEN_DIM, Math.round(percent / 5f) * 5));
    }

    /**
     * Writes {@code choice}, the look the player sees on {@code modId}'s screens, as a resource pack zip in the game's
     * resourcepacks folder, to share or to enable on another install. Returns the zip, or null when the family's
     * shapes cannot be named in a pack (an image family).
     */
    public static java.nio.file.Path exportTheme(String modId, dev.dryaides.minuit.theme.ThemeChoice choice)
            throws java.io.IOException {
        dev.dryaides.minuit.theme.ThemeFamily family = Themes.family(modId, choice.family());
        if (family == null) {
            return null;
        }
        dev.dryaides.minuit.theme.ThemeFamily.Chroma chroma = choice.ownChroma() && Themes.isRegistered(modId)
                ? Themes.ownChroma(Themes.registered(modId)) : family.chroma(choice.chroma());
        if (chroma == null) {
            chroma = family.first();
        }
        String name = family.id() + " " + chroma.id() + " " + choice.variant().name().toLowerCase(java.util.Locale.ROOT)
                + (choice.accent().isEmpty() ? "" : " " + choice.accent());
        try {
            return dev.dryaides.minuit.internal.ThemePackExport.write(Platform.gameDir().resolve("resourcepacks"),
                    name, family, chroma, choice);
        } catch (IllegalArgumentException unnamed) {
            return null;
        }
    }

    /**
     * Writes the player's look on minuit's own page with the global layer of their active colour profile laid in, as
     * a resource pack named after the profile; null when there is no theme to export (no look picked, or an image
     * family). The mod and component layers have no pack form; the profile's text on the clipboard carries them.
     */
    @dev.dryaides.minuit.Internal
    public static java.nio.file.Path exportColors() throws java.io.IOException {
        dev.dryaides.minuit.internal.ColorProfiles colors = dev.dryaides.minuit.internal.HostState.colors();
        String profile = colors.active();
        dev.dryaides.minuit.theme.ThemeChoice choice = Themes.choices().forMod(ContainerTab.THEME_ID);
        if (profile == null || choice == null) {
            return null;
        }
        dev.dryaides.minuit.theme.ThemeFamily family = Themes.family(ContainerTab.THEME_ID, choice.family());
        if (family == null) {
            return null;
        }
        dev.dryaides.minuit.theme.ThemeFamily.Chroma chroma = family.chroma(choice.chroma());
        if (chroma == null) {
            chroma = family.first();
        }
        try {
            return dev.dryaides.minuit.internal.ThemePackExport.write(Platform.gameDir().resolve("resourcepacks"),
                    profile, family, chroma, choice, colors);
        } catch (IllegalArgumentException unnamed) {
            return null;
        }
    }

    /**
     * Keeps minuit's theme tab off the container screens of {@code screenClass} and its subclasses. A mod
     * calls it at client start for its own screens that have no room for the tab or draw their own.
     */
    public static void hideThemeTab(Class<?> screenClass) {
        ContainerTab.hideOn(screenClass);
    }

    /** Keeps the theme tab off every container screen whose class sits in {@code packagePrefix}, such as a mod's root package. */
    public static void hideThemeTabIn(String packagePrefix) {
        ContainerTab.hideIn(packagePrefix);
    }

    private static ClientConfigFile.Settings settings() {
        ClientConfigFile.Settings now = settings;
        if (now == null) {
            pack = ClientConfigFile.loadPack(packFile());
            now = ClientConfigFile.resolve(ClientConfigFile.load(file()), pack).withAsks(FeatureAsks.all());
            settings = now;
            push(now);
            HostState.hudThemes(Themes::byId);
            dev.dryaides.minuit.internal.ServerPlayerList.onRequest(() -> HostState.features(features(settings())));
            FeatureAsks.onChange(MinuitClient::asksChanged);
        }
        return now;
    }

    private static void asksChanged() {
        ClientConfigFile.Settings now = settings;
        if (now != null) {
            now = now.withAsks(FeatureAsks.all());
            settings = now;
            push(now);
        }
    }

    private static void push(ClientConfigFile.Settings now) {
        HostState.features(features(now));
        Themes.choose(now.choices().keepingOwn(now.get(dev.dryaides.minuit.internal.OwnScreens.KEY)));
        HostState.reducedMotion(now.get(HostState.REDUCED_MOTION));
        HostState.uiScaleSteps(now.get(UiScale.KEY));
        HostState.hudMode(now.get(HostState.HUD_MODE));
        HostState.itemTips(now.get(ItemTips.KEY));
        HostState.toastLeave(now.get(dev.dryaides.minuit.internal.ToastLeave.KEY));
        HostState.peekOnDrag(now.get(HostState.PEEK_ON_DRAG));
        HostState.playerMotion(now.get(HostState.MOTION));
        HostState.fullScreen(fullScreenLook(now));
    }

    /** Applies {@code picked} to {@code modId}'s screens built from now on and saves it; null clears the mod's choice. */
    public static void themeChoice(String modId, ThemeChoice picked) {
        save(settings().withChoices(picked == null ? themeChoices().without(modId) : themeChoices().with(modId, picked)));
    }

    /** Applies {@code picked} to every mod's screens built from now on and saves it; null clears every choice. */
    public static void themeChoiceEveryMod(ThemeChoice picked) {
        save(settings().withChoices(themeChoices().everyMod(picked)));
    }

    private static java.util.Set<Feature> features(ClientConfigFile.Settings s) {
        java.util.Set<Feature> on = java.util.EnumSet.noneOf(Feature.class);
        if (s.get(ContainerTab.KEY).shown()) {
            on.add(Feature.THEME_TAB);
        }
        if (s.get(ItemTips.KEY) == ItemTips.THEMED) {
            on.add(Feature.GAME_TOOLTIPS);
        }
        if (s.get(dev.dryaides.minuit.internal.GameToasts.KEY) == dev.dryaides.minuit.internal.GameToasts.THEMED) {
            on.add(Feature.GAME_TOASTS);
        }
        if (s.get(dev.dryaides.minuit.internal.WholeGame.KEY)) {
            on.add(Feature.WHOLE_GAME);
            if (s.get(dev.dryaides.minuit.internal.MenuLook.KEY) != null
                    || !s.get(dev.dryaides.minuit.internal.MenuLook.CONTAINERS).isEmpty()
                    || s.get(dev.dryaides.minuit.internal.MenuLook.CURSOR) != null) {
                on.add(Feature.MENUS);
            }
        }
        if (ClientConfigFile.playerList(s, pack, dev.dryaides.minuit.internal.ServerPlayerList.asks())) {
            on.add(Feature.PLAYER_LIST);
        }
        if (Boolean.TRUE.equals(s.get(dev.dryaides.minuit.internal.HeldCardLines.KEY))) {
            on.add(Feature.HELD_ITEM_CARD);
        }
        if (s.get(dev.dryaides.minuit.internal.ChatBubbles.KEY)) {
            on.add(Feature.CHAT_BUBBLES);
        }
        if (s.get(dev.dryaides.minuit.internal.BedrockHotbar.KEY)) {
            on.add(Feature.BEDROCK_HOTBAR);
        }
        return on;
    }

    private static HostState.FullScreenLook fullScreenLook(ClientConfigFile.Settings s) {
        return new HostState.FullScreenLook(s.get(HostState.FACE_OPACITY), s.get(HostState.FULL_SCREEN_DIM), s.get(HostState.FULL_SCREEN_BLUR), s.get(HostState.BACKGROUND));
    }

    /** Saves a switch; a value equal to what the pack or an ask gives is not kept, so the player's key goes and a reset lands there. */
    private static void flag(ClientKey<Boolean> key, boolean value) {
        pick(key, value);
    }

    /** Saves the player's {@code value}; one equal to what the pack or an ask gives is not kept, so withholding the asker turns it off. */
    private static <T> void pick(ClientKey<T> key, T value) {
        save(settings().with(key, java.util.Objects.equals(value, inherited(key)) ? null : value));
    }

    /** What {@code key} reads with the player's own value removed: the modpack's, an ask's, or the fallback. What its reset returns to. */
    public static <T> T inherited(ClientKey<T> key) {
        return settings().with(key, null).get(key);
    }

    /** Where {@code key}'s value comes from while the player's file holds none, for the settings page. */
    public static ThemePickerPanel.Source sourceOf(ClientKey<?> key) {
        ClientConfigFile.Settings s = settings();
        if (s.isSet(key)) {
            return ThemePickerPanel.Source.NONE;
        }
        if (s.packSets(key)) {
            return new ThemePickerPanel.Source(true, java.util.Set.of());
        }
        return key.feature() == null ? ThemePickerPanel.Source.NONE
                : new ThemePickerPanel.Source(false, withoutWithheld(FeatureAsks.askers(key.feature()), s.withheld()));
    }

    private static java.util.Set<String> withoutWithheld(java.util.Set<String> askers, java.util.Set<String> withheld) {
        java.util.Set<String> out = new java.util.TreeSet<>(askers);
        out.removeAll(withheld);
        return out;
    }

    private static void save(ClientConfigFile.Settings picked) {
        settings = picked;
        push(picked);
        try {
            ClientConfigFile.save(file(), picked);
        } catch (IOException ignored) {
        }
    }

    /**
     * The windows' saved places, {@code config/minuit-layouts.json}. The file is opened on the first
     * get or put: the platform is installed while mods construct, before the game knows its folder.
     */
    public static LayoutStore layouts() {
        return LAZY_LAYOUTS;
    }

    /**
     * The one-time hints the player has seen, kept in {@code config/minuit-client.json}; read once, then each new
     * key is written as it is marked.
     */
    @dev.dryaides.minuit.Incubating
    public static dev.dryaides.minuit.widget.OnceHints.Store onceHints() {
        return ONCE_HINTS;
    }

    private static final dev.dryaides.minuit.widget.OnceHints.Store ONCE_HINTS = new dev.dryaides.minuit.widget.OnceHints.Store() {
        private java.util.Set<String> seen;

        @Override
        public synchronized boolean seen(String key) {
            return loaded().contains(key);
        }

        @Override
        public synchronized void markSeen(String key) {
            if (loaded().add(key)) {
                try {
                    ClientConfigFile.markHintSeen(file(), key);
                } catch (IOException ignored) {
                }
            }
        }

        private java.util.Set<String> loaded() {
            if (this.seen == null) {
                this.seen = new java.util.HashSet<>(ClientConfigFile.hintsSeen(file()));
            }
            return this.seen;
        }
    };

    private static final LayoutStore LAZY_LAYOUTS = new LayoutStore() {
        @Override
        public Layout get(String key) {
            return file().get(key);
        }

        @Override
        public void put(String key, Layout layout) {
            file().put(key, layout);
        }

        private LayoutStore file() {
            LayoutStore now = layouts;
            if (now == null) {
                now = new LayoutFile(Platform.gameDir().resolve("config")
                        .resolve("minuit-layouts.json"));
                layouts = now;
            }
            return now;
        }
    };

    private static Path file() {
        return Platform.gameDir().resolve("config").resolve("minuit-client.json");
    }

    private static Path packFile() {
        return Platform.gameDir().resolve("minuit").resolve("modpack").resolve("settings.json");
    }
}
