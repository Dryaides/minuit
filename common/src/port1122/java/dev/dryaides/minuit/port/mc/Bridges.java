package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.HeldKeys;
import dev.dryaides.minuit.widget.RichTextComponent;
import dev.dryaides.minuit.widget.ItemLookup;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;

import java.nio.file.Path;
import java.util.function.ToIntFunction;

/**
 * Hands core the 1.12.2 game: the client proxy calls {@link #install} first.
 */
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
                return Minecraft.getMinecraft().gameDir.toPath();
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
                return I18n::format;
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
                return GameScreens::confirmLink;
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
