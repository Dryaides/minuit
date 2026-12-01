package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.MinuitContainerScreen;
import dev.dryaides.minuit.draw.SpriteIcon;
import dev.dryaides.minuit.widget.SlotPlacement;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the theme's empty-slot outline instead of the game's. The low priority gives the call to another
 * mod's redirect of it; the outline then stays as that mod returns it.
 */
@Mixin(value = AbstractContainerScreen.class, priority = 500)
public abstract class ContainerGhostMixin {

    @Unique
    private Pair<ResourceLocation, ResourceLocation> minuit$ghost;

    @Redirect(method = "renderSlot", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/Slot;getNoItemIcon()Lcom/mojang/datafixers/util/Pair;"))
    private Pair<ResourceLocation, ResourceLocation> minuit$themeGhost(Slot slot) {
        if ((Object) this instanceof MinuitContainerScreen<?>
                && ((MinuitContainerScreen<?>) (Object) this).placement() != SlotPlacement.NONE) {
            this.minuit$ghost = slot.getNoItemIcon();
            return null;
        }
        return slot.getNoItemIcon();
    }

    /** Applied before {@link AbstractContainerScreenMixin} restores the pose of a moved slot. */
    @Inject(method = "renderSlot", at = @At("RETURN"))
    private void minuit$drawGhost(PoseStack pose, Slot slot, CallbackInfo ci) {
        Pair<ResourceLocation, ResourceLocation> ghost = this.minuit$ghost;
        this.minuit$ghost = null;
        if (ghost != null && (Object) this instanceof MinuitContainerScreen<?>) {
            ((MinuitContainerScreen<?>) (Object) this).placement().drawGhost(new GuiDraw(pose), slot.index,
                    new SpriteIcon(ghost.getFirst().toString(), ghost.getSecond().toString(), 16, 16), slot.x, slot.y);
        }
    }
}
