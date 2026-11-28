package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.HeldKeys;
import dev.dryaides.minuit.widget.ItemLookup;
import dev.dryaides.minuit.widget.RichTextComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.UiSound;
import dev.dryaides.minuit.Words;

import java.nio.file.Path;
import java.util.function.ToIntFunction;

public interface GamePlatform {

    default Path gameDir() {
        return Path.of(".");
    }

    default TextureBridge textures() {
        return TextureBridge.NONE;
    }

    default SkinBridge skins() {
        return SkinBridge.NONE;
    }

    default PlayerBridge players() {
        return PlayerBridge.NONE;
    }

    default ToastBridge toasts() {
        return ToastBridge.NONE;
    }

    default ScreenBridge screens() {
        return ScreenBridge.NONE;
    }

    default KeyCodes keyCodes() {
        return KeyCodes.GLFW;
    }

    default Words words() {
        return (key, args) -> key;
    }

    default UiSound sound() {
        return BaseComponent.sound();
    }

    default HeldKeys keys() {
        return BaseComponent.heldKeys();
    }

    default TextFieldComponent.Clipboard clipboard() {
        return TextFieldComponent.clipboard();
    }

    default RichTextComponent.LinkOpener links() {
        return HostState.links();
    }

    default ToIntFunction<String> font() {
        return TextMeasure.font();
    }

    default ItemLookup items() {
        return null;
    }
}
