package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.widget.HeldItemCard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The held item's name over the hotbar, left to minuit's held item card while it is on. Hooks every overload:
 * vanilla 1.21.11 has only {@code (GuiGraphicsExtractor)}, while 26.x and NeoForge's GUI layer
 * ({@code maybeExtractSelectedItemName}) reach the {@code (GuiGraphicsExtractor, int)} one, so the handler takes no
 * game argument.
 */
@Pseudo
@Mixin(targets = {"net.minecraft.client.gui.Gui", "net.minecraft.client.gui.Hud"})
public abstract class HudHeldNameMixin {

    @Inject(method = "extractSelectedItemName*",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void minuit$heldItemCard(CallbackInfo ci) {
        if (HeldItemCard.replacesGameLine()) {
            ci.cancel();
        }
    }
}
