package dev.dryaides.minuit.internal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.dryaides.minuit.HudMode;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.ScreenBackground;
import dev.dryaides.minuit.ThemeChoice;
import dev.dryaides.minuit.ThemeChoices;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Reads and writes {@code config/minuit-client.json}, one file shared by every mod that draws with
 * the kit. Not API: the file's shape may grow within 1.x, {@link ThemeChoices} stays.
 *
 * <pre>{"global": {"family": "slate", "chroma": "teal", "variant": "auto"},
 *  "mods": {"goodboy": {"family": "leather", "chroma": "paper", "variant": "light"}},
 *  "ownLook": ["sesame"],
 *  "reducedMotion": false, "motion": "bouncy",
 *  "containerTab": {"shown": true, "offsetX": 0, "offsetY": 0},
 *  "itemTips": "game", "wholeGame": false, "hudMode": "minimal", "gameToasts": "themed",
 *  "toastLeave": "slide", "heldItemCard": true, "chatBubbles": true, "chatBubbleMax": 3, "peekOnDrag": false,
 *  "bedrockHotbar": true}</pre>
 *
 * <p>{@code reducedMotion} sets {@link dev.dryaides.minuit.BaseComponent#reducedMotion} for every
 * animated widget. {@code motion} (none, subtle, bouncy) is the player's {@link MotionStyle} over every
 * mod's; absent, each mod's own. {@code containerTab} places the theme tab on the game's container
 * screens ({@link ContainerTab}): hidden, or moved by an offset when another mod's buttons sit there.
 * {@code itemTips} (game, vanilla, themed) is who draws tooltips ({@link ItemTips}); absent, the older
 * {@code themedItemTips} flag reads true as themed and false as game. {@code wholeGame} restyles
 * the game's own screens from textures drawn in the player's theme
 * ({@link WholeGame}); absent, off. {@code gameToasts} (game, vanilla, themed) is who draws toasts
 * ({@link GameToasts}); absent, game. {@code toastLeave} (slide, fade) is how a toast minuit draws leaves
 * ({@link ToastLeave}); absent, fade. {@code heldItemCard} true or false is the player's choice for the held item
 * card; absent, no choice (off unless a mod turns it on). {@code chatBubbles} true shows a player's chat line as a
 * bubble over the speaker; absent, off. {@code chatBubbleMax} (1 to 5) is how many of those bubbles stack over one
 * speaker before the oldest goes; absent, 3. {@code peekOnDrag} false keeps every screen whole while a value is dragged,
 * whatever its mod asked ({@code PanelComponent.peekOnDrag}); absent, on. {@code bedrockHotbar} true lifts the game's
 * hotbar and the bars above it to where Bedrock Edition draws them ({@link BedrockHotbar}); absent, off. {@code hudMode} (minimal, immersive) is the player's {@link HudMode};
 * absent, full.
 *
 * <p>The shape before per-mod choices, {@code {"theme": {...}}}, reads as the global choice; its
 * family {@code own} meant no choice. A family merged into another ({@code wiki}) reads as that family.
 */
public final class ClientConfigFile {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String OLD_OWN = "own";
    /**
     * Families merged into another, by saved id: the family it became, the chroma that keeps its colours when the
     * file names none, the variant it forces (null keeps the saved one) and the chromas that left with it. Wiki
     * joined Bedrock and lives on as Bedrock's wiki chroma. Glass became a mode: a glass
     * choice reads as Vanilla in glass, its own chromas clear and green gone to the family's first.
     */
    private static final Map<String, Merged> MERGED = Map.of(
            "wiki", new Merged("bedrock", "wiki", null, Set.of()),
            "glass", new Merged("vanilla", "", ThemeChoice.Variant.GLASS, Set.of("clear", "green")),
            "leather", new Merged("bubbly", "cream", null, Set.of("paper")));

    private record Merged(String family, String chroma, ThemeChoice.Variant variant, Set<String> gone) {
    }

    private ClientConfigFile() {
    }

    /** The theme tab on the game's container screens: shown or not, and moved by an offset in GUI pixels. */
    public record TabPlace(boolean shown, int offsetX, int offsetY) {
        public static final TabPlace DEFAULT = new TabPlace(true, 0, 0);
    }

    /**
     * What the file holds: the theme choices, the reduced-motion flag, the motion style (null for none), the container
     * tab, the themed game tooltips, the screen background ({@link ScreenBackground} id, null for the game's own) and
     * the whole-game theme.
     */
    public record Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                           ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                           HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim,
                           GameToasts gameToasts, ToastLeave toastLeave, Boolean heldItemCard,
                           boolean chatBubbles, boolean peekOnDrag, boolean bedrockHotbar, int chatBubbleMax) {
        public static final int FACE_OPACITY_DEFAULT = 80;
        public static final int FACE_OPACITY_MIN = 0;
        public static final int FACE_OPACITY_MAX = 100;
        public static final int FULL_SCREEN_DIM_DEFAULT = 75;
        public static final int FULL_SCREEN_DIM_MIN = 0;
        public static final int FULL_SCREEN_DIM_MAX = 100;
        public static final int CHAT_BUBBLE_MAX_DEFAULT = 3;
        public static final int CHAT_BUBBLE_MAX_MIN = 1;
        public static final int CHAT_BUBBLE_MAX_MAX = 5;

        public static final Settings NONE = new Settings(ThemeChoices.NONE, false, null, TabPlace.DEFAULT,
                ItemTips.GAME, null, false, 0, HudMode.FULL, FACE_OPACITY_DEFAULT, true, FULL_SCREEN_DIM_DEFAULT,
                GameToasts.GAME, ToastLeave.FADE, null, false, true, false, CHAT_BUBBLE_MAX_DEFAULT);

        public Settings {
            itemTips = itemTips == null ? ItemTips.GAME : itemTips;
            gameToasts = gameToasts == null ? GameToasts.GAME : gameToasts;
            toastLeave = toastLeave == null ? ToastLeave.FADE : toastLeave;
            faceOpacity = Math.max(FACE_OPACITY_MIN, Math.min(FACE_OPACITY_MAX, faceOpacity));
            fullScreenDim = Math.max(FULL_SCREEN_DIM_MIN, Math.min(FULL_SCREEN_DIM_MAX, fullScreenDim));
            chatBubbleMax = Math.max(CHAT_BUBBLE_MAX_MIN, Math.min(CHAT_BUBBLE_MAX_MAX, chatBubbleMax));
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim,
                        GameToasts gameToasts, ToastLeave toastLeave, Boolean heldItemCard, boolean chatBubbles,
                        boolean peekOnDrag, boolean bedrockHotbar) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, fullScreenDim, gameToasts, toastLeave, heldItemCard, chatBubbles,
                    peekOnDrag, bedrockHotbar, CHAT_BUBBLE_MAX_DEFAULT);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim,
                        GameToasts gameToasts, ToastLeave toastLeave, Boolean heldItemCard, boolean chatBubbles,
                        boolean peekOnDrag) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, fullScreenDim, gameToasts, toastLeave, heldItemCard, chatBubbles,
                    peekOnDrag, false);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim,
                        GameToasts gameToasts, ToastLeave toastLeave) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, fullScreenDim, gameToasts, toastLeave, null);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim,
                        GameToasts gameToasts, ToastLeave toastLeave, Boolean heldItemCard) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, fullScreenDim, gameToasts, toastLeave, heldItemCard, false);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim,
                        GameToasts gameToasts, ToastLeave toastLeave, Boolean heldItemCard, boolean chatBubbles) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, fullScreenDim, gameToasts, toastLeave, heldItemCard, chatBubbles, true);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim,
                        GameToasts gameToasts) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, fullScreenDim, gameToasts, ToastLeave.FADE);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur, int fullScreenDim) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, fullScreenDim, GameToasts.GAME);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        ItemTips itemTips, String background, boolean wholeGame, int uiScaleSteps,
                        HudMode hudMode, int faceOpacity, boolean fullScreenBlur) {
            this(choices, reducedMotion, motion, containerTab, itemTips, background, wholeGame, uiScaleSteps, hudMode,
                    faceOpacity, fullScreenBlur, FULL_SCREEN_DIM_DEFAULT);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        boolean themedItemTips, String background, boolean wholeGame) {
            this(choices, reducedMotion, motion, containerTab, themedItemTips ? ItemTips.THEMED : ItemTips.GAME,
                    background, wholeGame, 0, HudMode.FULL, FACE_OPACITY_DEFAULT, true, FULL_SCREEN_DIM_DEFAULT);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        boolean themedItemTips, String background) {
            this(choices, reducedMotion, motion, containerTab, themedItemTips, background, false);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion, TabPlace containerTab,
                        boolean themedItemTips) {
            this(choices, reducedMotion, motion, containerTab, themedItemTips, null);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion) {
            this(choices, reducedMotion, null, TabPlace.DEFAULT, false);
        }

        public Settings(ThemeChoices choices, boolean reducedMotion, MotionStyle motion) {
            this(choices, reducedMotion, motion, TabPlace.DEFAULT, false);
        }

        public Settings withChoices(ThemeChoices picked) {
            return new Settings(picked, this.reducedMotion, this.motion, this.containerTab, this.itemTips, this.background,
                    this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withReducedMotion(boolean value) {
            return new Settings(this.choices, value, this.motion, this.containerTab, this.itemTips, this.background,
                    this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withMotion(MotionStyle value) {
            return new Settings(this.choices, this.reducedMotion, value, this.containerTab, this.itemTips, this.background,
                    this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        /** True when the game's tooltips and minuit's tips wear the theme. */
        public boolean themedItemTips() {
            return this.itemTips == ItemTips.THEMED;
        }

        public Settings withItemTips(ItemTips value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, value, this.background,
                    this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withWholeGame(boolean value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, value, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withHudMode(HudMode mode) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, mode == null || mode == HudMode.HIDDEN ? HudMode.FULL : mode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withUiScaleSteps(int steps) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, steps, this.hudMode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withBackground(String id) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    id == null || id.equals(ScreenBackground.NONE) ? null : id, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withFaceOpacity(int percent) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, percent, this.fullScreenBlur, this.fullScreenDim, this.gameToasts,
                    this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withFullScreenBlur(boolean value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, value, this.fullScreenDim,
                    this.gameToasts, this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        public Settings withFullScreenDim(int percent) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    percent, this.gameToasts, this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        /** Who draws toasts ({@link GameToasts}); the game's own by default. */
        public Settings withGameToasts(GameToasts value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    this.fullScreenDim, value, this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        /** How a toast minuit draws leaves ({@link ToastLeave}); a fade by default. */
        public Settings withToastLeave(ToastLeave value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    this.fullScreenDim, this.gameToasts, value, this.heldItemCard, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        /** The player's own choice for the held item card, or null while they have set nothing (then off, unless a mod turns it on). */
        public Settings withHeldItemCard(Boolean value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    this.fullScreenDim, this.gameToasts, this.toastLeave, value, this.chatBubbles, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        /** Whether a player's chat line shows as a bubble over the speaker; off by default. */
        public Settings withChatBubbles(boolean value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    this.fullScreenDim, this.gameToasts, this.toastLeave, this.heldItemCard, value, this.peekOnDrag, this.bedrockHotbar, this.chatBubbleMax);
        }

        /** Whether a screen whose author asked for it fades while the player drags a value; on by default. */
        public Settings withPeekOnDrag(boolean value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    this.fullScreenDim, this.gameToasts, this.toastLeave, this.heldItemCard, this.chatBubbles, value, this.bedrockHotbar, this.chatBubbleMax);
        }

        /** Whether the game's hotbar sits where Bedrock Edition draws it ({@link BedrockHotbar}); off by default. */
        public Settings withBedrockHotbar(boolean value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    this.fullScreenDim, this.gameToasts, this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag,
                    value, this.chatBubbleMax);
        }

        /** How many chat bubbles stack over one player before the oldest goes; 3 by default. */
        public Settings withChatBubbleMax(int value) {
            return new Settings(this.choices, this.reducedMotion, this.motion, this.containerTab, this.itemTips,
                    this.background, this.wholeGame, this.uiScaleSteps, this.hudMode, this.faceOpacity, this.fullScreenBlur,
                    this.fullScreenDim, this.gameToasts, this.toastLeave, this.heldItemCard, this.chatBubbles, this.peekOnDrag,
                    this.bedrockHotbar, value);
        }
    }

    /** The settings in {@code text}; a missing or broken part reads as no choice and full motion. */
    public static Settings parse(String text) {
        try {
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            boolean reduced = flag(root, "reducedMotion");
            ItemTips itemTips = ItemTips.parse(string(root, "itemTips"));
            if (itemTips == null) {
                itemTips = flag(root, "themedItemTips") ? ItemTips.THEMED : ItemTips.GAME;
            }
            boolean wholeGame = flag(root, "wholeGame");
            GameToasts gameToasts = GameToasts.parse(string(root, "gameToasts"));
            ToastLeave toastLeave = ToastLeave.parse(string(root, "toastLeave"));
            boolean chatBubbles = flag(root, "chatBubbles");
            boolean peekOnDrag = !root.has("peekOnDrag") || flag(root, "peekOnDrag");
            boolean bedrockHotbar = flag(root, "bedrockHotbar");
            int bubbleMax = root.has("chatBubbleMax") ? integer(root, "chatBubbleMax") : Settings.CHAT_BUBBLE_MAX_DEFAULT;
            Boolean heldItemCard = root.has("heldItemCard") ? Boolean.valueOf(flag(root, "heldItemCard")) : null;
            MotionStyle motion = MotionStyle.parse(string(root, "motion"));
            TabPlace tab = tabPlace(root.get("containerTab"));
            String background = string(root, "background");
            int uiScale = integer(root, "uiScale");
            HudMode hudMode = hudMode(string(root, "hudMode"));
            int faceOpacity = root.has("faceOpacity") ? integer(root, "faceOpacity") : Settings.FACE_OPACITY_DEFAULT;
            boolean blur = !root.has("fullScreenBlur") || flag(root, "fullScreenBlur");
            int dim = root.has("fullScreenDim") ? integer(root, "fullScreenDim") : Settings.FULL_SCREEN_DIM_DEFAULT;
            if (!root.has("global") && !root.has("mods")) {
                ThemeChoice old = choice(root.get("theme"));
                return new Settings(new ThemeChoices(old == null || old.family().equals(OLD_OWN) ? null : old, Map.of()),
                        reduced, motion, tab, itemTips, background, wholeGame, uiScale, hudMode, faceOpacity, blur, dim,
                        gameToasts, toastLeave, heldItemCard, chatBubbles, peekOnDrag, bedrockHotbar, bubbleMax);
            }
            Map<String, ThemeChoice> mods = new LinkedHashMap<>();
            if (root.get("mods") instanceof JsonObject byMod) {
                byMod.entrySet().forEach(e -> mods.put(e.getKey(), choice(e.getValue())));
            }
            Set<String> ownLook = new java.util.TreeSet<>();
            if (root.get("ownLook") instanceof com.google.gson.JsonArray marks) {
                marks.forEach(m -> {
                    if (m.isJsonPrimitive() && m.getAsJsonPrimitive().isString()) {
                        ownLook.add(m.getAsString());
                    }
                });
            }
            return new Settings(new ThemeChoices(choice(root.get("global")), mods, ownLook), reduced, motion, tab,
                    itemTips, background, wholeGame, uiScale, hudMode, faceOpacity, blur, dim,
                        gameToasts, toastLeave, heldItemCard, chatBubbles, peekOnDrag, bedrockHotbar, bubbleMax);
        } catch (JsonParseException | IllegalStateException e) {
            return Settings.NONE;
        }
    }

    public static String write(Settings settings) {
        ThemeChoices choices = settings.choices();
        JsonObject root = new JsonObject();
        if (choices.global() != null) {
            root.add("global", json(choices.global()));
        }
        JsonObject mods = new JsonObject();
        choices.mods().forEach((id, choice) -> mods.add(id, json(choice)));
        root.add("mods", mods);
        if (!choices.ownLook().isEmpty()) {
            com.google.gson.JsonArray marks = new com.google.gson.JsonArray();
            choices.ownLook().forEach(marks::add);
            root.add("ownLook", marks);
        }
        root.addProperty("reducedMotion", settings.reducedMotion());
        if (settings.motion() != null) {
            root.addProperty("motion", settings.motion().name().toLowerCase(java.util.Locale.ROOT));
        }
        JsonObject tab = new JsonObject();
        tab.addProperty("shown", settings.containerTab().shown());
        tab.addProperty("offsetX", settings.containerTab().offsetX());
        tab.addProperty("offsetY", settings.containerTab().offsetY());
        root.add("containerTab", tab);
        root.addProperty("itemTips", settings.itemTips().name().toLowerCase(java.util.Locale.ROOT));
        root.addProperty("wholeGame", settings.wholeGame());
        if (settings.gameToasts() != GameToasts.GAME) {
            root.addProperty("gameToasts", settings.gameToasts().name().toLowerCase(java.util.Locale.ROOT));
        }
        if (settings.toastLeave() != ToastLeave.FADE) {
            root.addProperty("toastLeave", settings.toastLeave().name().toLowerCase(java.util.Locale.ROOT));
        }
        if (settings.heldItemCard() != null) {
            root.addProperty("heldItemCard", settings.heldItemCard());
        }
        if (settings.chatBubbles()) {
            root.addProperty("chatBubbles", true);
        }
        if (settings.chatBubbleMax() != Settings.CHAT_BUBBLE_MAX_DEFAULT) {
            root.addProperty("chatBubbleMax", settings.chatBubbleMax());
        }
        if (!settings.peekOnDrag()) {
            root.addProperty("peekOnDrag", false);
        }
        if (settings.bedrockHotbar()) {
            root.addProperty("bedrockHotbar", true);
        }
        if (settings.uiScaleSteps() != 0) {
            root.addProperty("uiScale", settings.uiScaleSteps());
        }
        if (settings.hudMode() != HudMode.FULL) {
            root.addProperty("hudMode", settings.hudMode().name().toLowerCase(java.util.Locale.ROOT));
        }
        if (settings.faceOpacity() != Settings.FACE_OPACITY_DEFAULT) {
            root.addProperty("faceOpacity", settings.faceOpacity());
        }
        if (!settings.fullScreenBlur()) {
            root.addProperty("fullScreenBlur", false);
        }
        if (settings.fullScreenDim() != Settings.FULL_SCREEN_DIM_DEFAULT) {
            root.addProperty("fullScreenDim", settings.fullScreenDim());
        }
        if (settings.background() != null) {
            root.addProperty("background", settings.background());
        }
        return GSON.toJson(root) + "\n";
    }

    /** The file's settings; a missing file is created empty so players can find it. */
    public static Settings load(Path file) {
        try {
            if (Files.isRegularFile(file)) {
                return parse(Files.readString(file, StandardCharsets.UTF_8));
            }
            save(file, Settings.NONE);
        } catch (IOException ignored) {
            // An unreadable or read-only config keeps every mod's own look.
        }
        return Settings.NONE;
    }

    public static void save(Path file, Settings settings) throws IOException {
        JsonObject root = JsonParser.parseString(write(settings)).getAsJsonObject();
        com.google.gson.JsonArray seen = seenArray(file);
        if (seen.size() > 0) {
            root.add(HINTS_SEEN, seen);
        }
        writeRoot(file, root);
    }

    /** The key of the one-time hints the player has seen, kept beside the settings and carried by {@link #save}. */
    private static final String HINTS_SEEN = "hintsSeen";

    /** The one-time hint keys the file marks as seen; an unreadable file reads as none. */
    public static Set<String> hintsSeen(Path file) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        seenArray(file).forEach(e -> {
            if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
                keys.add(e.getAsString());
            }
        });
        return keys;
    }

    /** Adds {@code key} to the seen hints, keeping everything else in the file as it is. */
    public static void markHintSeen(Path file, String key) throws IOException {
        JsonObject root = readRoot(file);
        com.google.gson.JsonArray seen = root.get(HINTS_SEEN) instanceof com.google.gson.JsonArray old ? old
                : new com.google.gson.JsonArray();
        for (JsonElement e : seen) {
            if (e.isJsonPrimitive() && key.equals(e.getAsString())) {
                return;
            }
        }
        seen.add(key);
        root.add(HINTS_SEEN, seen);
        writeRoot(file, root);
    }

    private static com.google.gson.JsonArray seenArray(Path file) {
        return readRoot(file).get(HINTS_SEEN) instanceof com.google.gson.JsonArray seen ? seen
                : new com.google.gson.JsonArray();
    }

    private static JsonObject readRoot(Path file) {
        try {
            if (Files.isRegularFile(file)) {
                JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                if (root instanceof JsonObject o) {
                    return o;
                }
            }
        } catch (IOException | JsonParseException | IllegalStateException ignored) {
            // a broken file is rewritten whole by the next save
        }
        return new JsonObject();
    }

    private static void writeRoot(Path file, JsonObject root) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** One choice, or null when it is missing or has no family. */
    private static ThemeChoice choice(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject o = element.getAsJsonObject();
        String family = string(o, "family");
        if (family == null || family.isBlank()) {
            return null;
        }
        String chroma = string(o, "chroma");
        ThemeChoice.Variant variant = ThemeChoice.Variant.parse(string(o, "variant"));
        Merged merged = MERGED.get(family);
        if (merged != null) {
            family = merged.family();
            chroma = chroma == null || chroma.isBlank() || merged.gone().contains(chroma) ? merged.chroma() : chroma;
            variant = merged.variant() == null ? variant : merged.variant();
        }
        // paper left in 2.2 and was offered under every family: a saved one reads as cream
        if ("paper".equals(chroma)) {
            chroma = "cream";
        }
        return new ThemeChoice(family, chroma, variant, accent(string(o, "accent")));
    }

    /** The container tab's place; a missing or broken part keeps the default. */
    private static boolean flag(JsonObject o, String key) {
        JsonElement flag = o.get(key);
        return flag != null && flag.isJsonPrimitive() && flag.getAsJsonPrimitive().isBoolean() && flag.getAsBoolean();
    }

    private static TabPlace tabPlace(JsonElement element) {
        if (!(element instanceof JsonObject o)) {
            return TabPlace.DEFAULT;
        }
        JsonElement shown = o.get("shown");
        return new TabPlace(!(shown != null && shown.isJsonPrimitive() && shown.getAsJsonPrimitive().isBoolean())
                || shown.getAsBoolean(), integer(o, "offsetX"), integer(o, "offsetY"));
    }

    /** The saved HUD mode; absent, unknown or hidden (F1 is never saved) reads as full. */
    private static HudMode hudMode(String name) {
        if (name != null) {
            for (HudMode m : HudMode.values()) {
                if (m != HudMode.HIDDEN && m.name().equalsIgnoreCase(name)) {
                    return m;
                }
            }
        }
        return HudMode.FULL;
    }

    private static int integer(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsInt() : 0;
    }

    /** The saved accent id; "dryaides", a preset of the first releases, became "midnight". */
    private static String accent(String id) {
        return "dryaides".equals(id) ? "midnight" : id;
    }

    private static JsonObject json(ThemeChoice choice) {
        JsonObject o = new JsonObject();
        o.addProperty("family", choice.family());
        o.addProperty("chroma", choice.chroma());
        o.addProperty("variant", choice.variant().id());
        if (!choice.accent().isEmpty()) {
            o.addProperty("accent", choice.accent());
        }
        return o;
    }

    private static String string(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : null;
    }
}
