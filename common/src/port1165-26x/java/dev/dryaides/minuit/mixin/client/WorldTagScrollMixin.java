package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.WorldTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The mouse wheel over an aimed surface panel scrolls the panel, not the hotbar. Only in the world: with a screen
 * open the wheel stays the screen's.
 */
@Mixin(MouseHandler.class)
public abstract class WorldTagScrollMixin {

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void minuit$tagScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (yOffset != 0 && dev.dryaides.minuit.port.mc.GameScreens.current() == null && client.player != null && WorldTags.scroll(yOffset)) {
            ci.cancel();
        }
    }
}
