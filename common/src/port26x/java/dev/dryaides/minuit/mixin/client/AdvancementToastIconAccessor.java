package dev.dryaides.minuit.mixin.client;

import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AdvancementToast.class)
public interface AdvancementToastIconAccessor {

    @Accessor("iconItem")
    ItemStack minuit$iconItem();
}
