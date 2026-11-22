package dev.dryaides.minuit.client;

import dev.dryaides.minuit.HudMode;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ItemTips;
import dev.dryaides.minuit.ScreenBackground;
import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.ThemeChoice;
import dev.dryaides.minuit.ThemeChoices;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.LayoutStore;
import dev.dryaides.minuit.internal.ClientConfigFile;
import dev.dryaides.minuit.internal.ContainerTab;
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
    private static volatile LayoutStore layouts;

    private MinuitClient() {
    }

    /** The player's choices, read once on first call; the loader entry points ask at client start. */
    public static ThemeChoices themeChoices() {
        return settings().choices();
    }

    /** The player's reduced-motion flag, read with the theme choices. */
    public static boolean reducedMotion() {
        return settings().reducedMotion();
    }

    /** Sets the reduced-motion flag for every widget from the next frame on and saves it. */
    public static void reducedMotion(boolean value) {
        save(settings().withReducedMotion(value));
    }

    /** How many GUI scale steps minuit draws away from the game's GUI Scale; 0 follows it. */
    @Incubating
    public static int uiScaleSteps() {
        return settings().uiScaleSteps();
    }

    /** Sets the UI scale steps for screens and HUD built from now on and saves them; 0 follows the GUI Scale. */
    @Incubating
    public static void uiScaleSteps(int steps) {
        save(settings().withUiScaleSteps(steps));
    }

    /** The player's {@link HudMode}: FULL, MINIMAL or IMMERSIVE; FULL by default. F1 still hides everything. */
    @Incubating
    public static HudMode hudMode() {
        return settings().hudMode();
    }

    /** Sets the player's HUD mode from the next frame on and saves it; HIDDEN or null reads as FULL. */
    @Incubating
    public static void hudMode(HudMode mode) {
        save(settings().withHudMode(mode));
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
        return settings().motion();
    }

    /** Sets the player's motion style for every widget from the next frame on and saves it; null gives each mod its own. */
    public static void motion(MotionStyle value) {
        save(settings().withMotion(value));
    }

    /** Where the theme tab sits on the game's container screens, read with the theme choices. */
    public static ClientConfigFile.TabPlace containerTab() {
        return settings().containerTab();
    }

    /** True when the player chose to draw every tooltip of the game in minuit's theme; off by default. */
    public static boolean themedItemTips() {
        return settings().themedItemTips();
    }

    /** Who draws tooltips, the player's choice; the game's own by default. */
    public static ItemTips itemTips() {
        return settings().itemTips();
    }

    /** Draws tooltips as {@code value} says from the next frame on, and saves it. */
    public static void itemTips(ItemTips value) {
        save(settings().withItemTips(value));
    }

    /** The player's own choice for the held item's card ({@code HeldItemCard}): null while they have set nothing, then it is off unless a mod turns it on. */
    public static Boolean heldItemCard() {
        return settings().heldItemCard();
    }

    /** Shows the held item's card, or the game's own name line, from the next change on, and saves it. */
    public static void heldItemCard(boolean value) {
        save(settings().withHeldItemCard(value));
    }

    /** Who draws toasts, the player's choice; the game's own by default. */
    @Incubating
    public static dev.dryaides.minuit.internal.GameToasts gameToasts() {
        return settings().gameToasts();
    }

    /** Draws toasts as {@code value} says from the next frame on, and saves it. */
    @Incubating
    public static void gameToasts(dev.dryaides.minuit.internal.GameToasts value) {
        save(settings().withGameToasts(value));
    }

    /** How a toast minuit draws leaves, the player's choice; a fade by default. */
    @Incubating
    public static dev.dryaides.minuit.internal.ToastLeave toastLeave() {
        return settings().toastLeave();
    }

    /** Toasts minuit draws leave as {@code value} says from the next frame on, and saves it. */
    @Incubating
    public static void toastLeave(dev.dryaides.minuit.internal.ToastLeave value) {
        save(settings().withToastLeave(value));
    }

    /** True when the player chose to restyle the game's own screens in minuit's theme ({@code WholeGame}); off by default. */
    public static boolean wholeGame() {
        return settings().wholeGame();
    }

    /** Saves the whole-game choice; the game applies it when the theme page closes. */
    public static void wholeGame(boolean value) {
        save(settings().withWholeGame(value));
    }

    /** True when a player's chat line shows as a speech bubble over that player ({@code chatBubbles} in the config); off by default. */
    public static boolean chatBubbles() {
        return settings().chatBubbles();
    }

    /** Switches chat bubbles on or off for this player, saved in the client config; a mod may call it too. */
    public static void chatBubbles(boolean value) {
        save(settings().withChatBubbles(value));
    }

    /** How many chat bubbles stack over one player before the oldest goes ({@code chatBubbleMax} in the config); 3 by default. */
    public static int chatBubbleMax() {
        return settings().chatBubbleMax();
    }

    /** Sets how many chat bubbles stack over one player, 1 to 5, saved in the client config. */
    public static void chatBubbleMax(int value) {
        save(settings().withChatBubbleMax(value));
    }

    /**
     * False when the player keeps every screen whole while a value is dragged ({@code peekOnDrag} in the config),
     * whatever a mod asked with {@code PanelComponent.peekOnDrag}; on by default.
     */
    public static boolean peekOnDrag() {
        return settings().peekOnDrag();
    }

    /** Lets screens fade while a value is dragged, or keeps them whole, saved in the client config. */
    public static void peekOnDrag(boolean value) {
        save(settings().withPeekOnDrag(value));
    }

    /** True when the game's hotbar sits where Bedrock Edition draws it ({@code bedrockHotbar} in the config); off by default. */
    public static boolean bedrockHotbar() {
        return settings().bedrockHotbar();
    }

    /** Lifts the game's hotbar to the Bedrock place, or puts it back, from the next frame on, and saves it. */
    public static void bedrockHotbar(boolean value) {
        save(settings().withBedrockHotbar(value));
    }

    /** What minuit screens draw behind their panel, the player's pick for the whole game; {@link ScreenBackground#NONE}'s by default. */
    public static ScreenBackground background() {
        return ScreenBackground.byId(settings().background());
    }

    /** Draws background {@code id} behind every minuit screen from the next frame on, and saves it. */
    public static void background(String id) {
        save(settings().withBackground(id));
    }

    /** The opacity of every minuit face, in percent from 0 to 100; 80 by default. */
    @Incubating
    public static int faceOpacity() {
        return settings().faceOpacity();
    }

    /** Draws faces at {@code percent} (clamped to 0..100, in steps of 5) from the next frame on, and saves it. */
    @Incubating
    public static void faceOpacity(int percent) {
        int stepped = Math.round(percent / 5f) * 5;
        save(settings().withFaceOpacity(stepped));
    }

    /** True when full-screen minuit screens keep the game's blur behind the face; on by default. */
    @Incubating
    public static boolean fullScreenBlur() {
        return settings().fullScreenBlur();
    }

    /** Turns the blur behind full-screen minuit screens on or off from the next frame on, and saves it. */
    @Incubating
    public static void fullScreenBlur(boolean value) {
        save(settings().withFullScreenBlur(value));
    }

    /** How dark minuit lays the backdrop under a full-screen face, in percent of black; 75 by default. */
    @Incubating
    public static int fullScreenDim() {
        return settings().fullScreenDim();
    }

    /** Dims the backdrop of full-screen minuit screens at {@code percent} (clamped, in steps of 5) and saves it. */
    @Incubating
    public static void fullScreenDim(int percent) {
        save(settings().withFullScreenDim(Math.round(percent / 5f) * 5));
    }

    /**
     * Writes {@code choice}, the look the player sees on {@code modId}'s screens, as a resource pack zip in the game's
     * resourcepacks folder, to share or to enable on another install. Returns the zip, or null when the family's
     * shapes cannot be named in a pack (an image family).
     */
    public static java.nio.file.Path exportTheme(String modId, dev.dryaides.minuit.ThemeChoice choice)
            throws java.io.IOException {
        dev.dryaides.minuit.ThemeFamily family = Themes.family(modId, choice.family());
        if (family == null) {
            return null;
        }
        dev.dryaides.minuit.ThemeFamily.Chroma chroma = choice.ownChroma() && Themes.isRegistered(modId)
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
            now = ClientConfigFile.load(file());
            settings = now;
            Themes.choose(now.choices());
            HostState.reducedMotion(now.reducedMotion());
            HostState.uiScaleSteps(now.uiScaleSteps());
            HostState.hudMode(now.hudMode());
            HostState.itemTips(now.itemTips());
            HostState.toastLeave(now.toastLeave());
            HostState.peekOnDrag(now.peekOnDrag());
            HostState.playerMotion(now.motion());
            HostState.fullScreen(fullScreenLook(now));
            HostState.hudThemes(Themes::byId);
        }
        return now;
    }

    /** Applies {@code picked} to {@code modId}'s screens built from now on and saves it; null clears the mod's choice. */
    public static void themeChoice(String modId, ThemeChoice picked) {
        save(settings().withChoices(picked == null ? themeChoices().without(modId) : themeChoices().with(modId, picked)));
    }

    /** Applies {@code picked} to every mod's screens built from now on and saves it; null clears every choice. */
    public static void themeChoiceEveryMod(ThemeChoice picked) {
        save(settings().withChoices(themeChoices().everyMod(picked)));
    }

    private static HostState.FullScreenLook fullScreenLook(ClientConfigFile.Settings s) {
        return new HostState.FullScreenLook(s.faceOpacity(), s.fullScreenDim(), s.fullScreenBlur(), s.background());
    }

    private static void save(ClientConfigFile.Settings picked) {
        settings = picked;
        Themes.choose(picked.choices());
        HostState.reducedMotion(picked.reducedMotion());
        HostState.uiScaleSteps(picked.uiScaleSteps());
        HostState.hudMode(picked.hudMode());
        HostState.itemTips(picked.itemTips());
        HostState.toastLeave(picked.toastLeave());
        HostState.peekOnDrag(picked.peekOnDrag());
        HostState.playerMotion(picked.motion());
        HostState.fullScreen(fullScreenLook(picked));
        try {
            ClientConfigFile.save(file(), picked);
        } catch (IOException ignored) {
            // A read-only config keeps the pick for this session.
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
    public static dev.dryaides.minuit.OnceHints.Store onceHints() {
        return ONCE_HINTS;
    }

    private static final dev.dryaides.minuit.OnceHints.Store ONCE_HINTS = new dev.dryaides.minuit.OnceHints.Store() {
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
                    // A read-only config shows the hint again next session.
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
}
