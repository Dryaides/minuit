package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.ItemTipDraw;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Declared item tips on Fabric 1.16.5: the stack overload, which containers and the creative screen's other tabs
 * call, draws the whole tip itself when a rule claims the stack. Forge uses its Pre event instead.
 */
@Mixin(Screen.class)
public abstract class ScreenItemTipMixin {

    @Inject(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void minuit$itemTip(PoseStack pose, ItemStack stack, int x, int y, CallbackInfo ci) {
        if (ItemTipDraw.mixinPath && ItemTipDraw.draw(pose, stack, x, y)) {
            ci.cancel();
        }
    }
}
