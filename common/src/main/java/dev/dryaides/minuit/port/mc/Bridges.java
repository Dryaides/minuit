package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.HeldKeys;
import dev.dryaides.minuit.widget.ItemLookup;
import dev.dryaides.minuit.widget.RichTextComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.UiSound;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.game.GameItems;
import dev.dryaides.minuit.internal.port.GamePlatform;
import dev.dryaides.minuit.internal.port.KeyCodes;
import dev.dryaides.minuit.internal.port.Platform;
import dev.dryaides.minuit.internal.port.PlayerBridge;
import dev.dryaides.minuit.internal.port.ScreenBridge;
import dev.dryaides.minuit.internal.port.SkinBridge;
import dev.dryaides.minuit.internal.port.TextureBridge;
import dev.dryaides.minuit.internal.port.ToastBridge;

import java.nio.file.Path;
import java.util.function.ToIntFunction;

/** Hands core the game of the version being built (its {@link GameBasics} holds the per-version calls): the loader's client entry calls {@link #install} first; it also installs the whole-game pack's port. */
public final class Bridges {

    private static final GameTextures TEXTURES = new GameTextures();
    private static final SkinBridge SKINS = new GameSkins();
    private static final PlayerBridge PLAYERS = new GamePlayers();
    private static final ScreenBridge SCREENS = new GameScreenBridge();

    private Bridges() {
    }

    public static void install() {
        dev.dryaides.minuit.internal.ItemTipLook.hook();
        ImageFamily.install(TEXTURES);
        Platform.install(new GamePlatform() {
            @Override
            public Path gameDir() {
                return GameBasics.gameDir();
            }

            @Override
            public TextureBridge textures() {
                return TEXTURES;
            }

            @Override
            public SkinBridge skins() {
                return SKINS;
            }

            @Override
            public PlayerBridge players() {
                return PLAYERS;
            }

            @Override
            public ToastBridge toasts() {
                return ThemedToast::show;
            }

            @Override
            public ScreenBridge screens() {
                return SCREENS;
            }

            @Override
            public KeyCodes keyCodes() {
                return GameInput.CODES;
            }

            @Override
            public Words words() {
                return GameBasics.words();
            }

            @Override
            public UiSound sound() {
                return GameInput.SOUNDS;
            }

            @Override
            public HeldKeys keys() {
                return GameInput.HELD_KEYS;
            }

            @Override
            public TextFieldComponent.Clipboard clipboard() {
                return GameInput.CLIPBOARD;
            }

            @Override
            public RichTextComponent.LinkOpener links() {
                return GameInput.LINKS;
            }

            @Override
            public ToIntFunction<String> font() {
                return GameInput::width;
            }

            /** Fresh on each screen init. */
            @Override
            public ItemLookup items() {
                return new GameItems();
            }
        });
        WholeGamePacks.install();
        dev.dryaides.minuit.internal.GameToasts.serve();
    }
}
