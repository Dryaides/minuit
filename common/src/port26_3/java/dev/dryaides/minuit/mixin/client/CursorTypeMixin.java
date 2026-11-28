package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.dryaides.minuit.port.mc.GameCursor;
import org.lwjgl.sdl.SDLMouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game picks a pointer per widget (text beam, hand, resize) and the system arrow for the rest: the modpack's
 * pointer ({@link GameCursor}) stands in for that arrow only. 26.3 sets pointers through SDL3.
 */
@Mixin(CursorType.class)
public abstract class CursorTypeMixin {

    @Inject(method = "select", at = @At("HEAD"), cancellable = true)
    private void minuit$packArrow(CallbackInfo ci) {
        long pack = GameCursor.handle();
        if (pack != 0L && (Object) this == CursorType.DEFAULT) {
            SDLMouse.SDL_SetCursor(pack);
            ci.cancel();
        }
    }
}
