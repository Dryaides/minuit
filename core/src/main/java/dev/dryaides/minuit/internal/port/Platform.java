package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.widget.ItemLookup;
import dev.dryaides.minuit.widget.RichTextComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.widget.WindowComponent;
import dev.dryaides.minuit.client.MinuitClient;

import java.nio.file.Path;
import java.util.Objects;

public final class Platform {

    private static volatile GamePlatform game = new GamePlatform() {
    };
    private static volatile boolean installed;
    private static volatile TextureBridge textures = TextureBridge.NONE;
    private static volatile SkinBridge skins = SkinBridge.NONE;
    private static volatile PlayerBridge players = PlayerBridge.NONE;
    private static volatile ToastBridge toasts = ToastBridge.NONE;
    private static volatile ScreenBridge screens = ScreenBridge.NONE;
    private static volatile KeyCodes keyCodes = KeyCodes.GLFW;
    private static volatile Words words = game.words();
    private static volatile boolean development;

    private Platform() {
    }

    public static void install(GamePlatform platform) {
        game = Objects.requireNonNull(platform);
        textures = platform.textures();
        skins = platform.skins();
        players = platform.players();
        toasts = platform.toasts();
        screens = platform.screens();
        keyCodes = platform.keyCodes();
        words = platform.words();
        installed = true;
        HostState.settings(dev.dryaides.minuit.internal.SettingsStore.files());
        HostState.hudPlaces(dev.dryaides.minuit.internal.HudPlaces.files(
                () -> gameDir().resolve("config").resolve("minuit-hud.json"),
                () -> gameDir().resolve("minuit").resolve("modpack").resolve("hud.json")));
        HostState.colors(dev.dryaides.minuit.internal.ColorProfiles.files(
                () -> gameDir().resolve("config").resolve("minuit-colors.json"),
                () -> gameDir().resolve("minuit").resolve("modpack").resolve("colors.json")));
        plugIn();
    }

    public static void plugIn() {
        if (!installed) {
            return;
        }
        GamePlatform now = game;
        HostState.sound(now.sound());
        HostState.keys(now.keys());
        TextFieldComponent.clipboard(now.clipboard());
        HostState.links(now.links());
        TextMeasure.font(now.font());
        ItemLookup items = now.items();
        if (items != null) {
            ItemLookup.plugIn(items);
        }
        WindowComponent.layouts(MinuitClient.layouts());
        dev.dryaides.minuit.widget.OnceHints.store(MinuitClient.onceHints());
    }

    public static Path gameDir() {
        return game.gameDir();
    }

    public static TextureBridge textures() {
        return textures;
    }

    public static SkinBridge skins() {
        return skins;
    }

    public static PlayerBridge players() {
        return players;
    }

    public static void players(PlayerBridge bridge) {
        players = Objects.requireNonNull(bridge);
    }

    public static ToastBridge toasts() {
        return toasts;
    }

    public static ScreenBridge screens() {
        return screens;
    }

    public static KeyCodes keyCodes() {
        return keyCodes;
    }

    public static Words words() {
        return words;
    }

    public static void development(boolean on) {
        development = on;
    }

    public static boolean development() {
        return development;
    }

    /** One line on {@code System.err}, which the game copies into its log on every version; core has no logger. */
    public static void note(String line) {
        System.err.println(line);
    }
}
