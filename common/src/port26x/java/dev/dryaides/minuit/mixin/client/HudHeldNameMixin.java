package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.HeldItemCard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The held item's name over the hotbar, left to minuit's held item card while it is on. Hooks the
 * {@code (GuiGraphicsExtractor, int)} overload: vanilla's one-argument method and NeoForge's GUI layer
 * ({@code maybeExtractSelectedItemName}) both end there (javap, 26.1.2 {@code Gui}, 26.2 and 26.3 {@code Hud}).
 */
@Pseudo
@Mixin(targets = {"net.minecraft.client.gui.Gui", "net.minecraft.client.gui.Hud"})
public abstract class HudHeldNameMixin {

    @Inject(method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void minuit$heldItemCard(GuiGraphicsExtractor graphics, int yShift, CallbackInfo ci) {
        if (HeldItemCard.replacesGameLine()) {
            ci.cancel();
        }
    }
}
