package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.MinuitContainerScreen;
import dev.dryaides.minuit.draw.SpriteIcon;
import dev.dryaides.minuit.widget.SlotPlacement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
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
    private Identifier minuit$ghost;

    @Redirect(method = "extractSlot", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/Slot;getNoItemIcon()Lnet/minecraft/resources/Identifier;"))
    private Identifier minuit$themeGhost(Slot slot) {
        if ((Object) this instanceof MinuitContainerScreen<?> screen && screen.placement() != SlotPlacement.NONE) {
            this.minuit$ghost = slot.getNoItemIcon();
            return null;
        }
        return slot.getNoItemIcon();
    }

    @Inject(method = "extractSlot", at = @At("RETURN"))
    private void minuit$drawGhost(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        Identifier ghost = this.minuit$ghost;
        this.minuit$ghost = null;
        if (ghost != null && (Object) this instanceof MinuitContainerScreen<?> screen) {
            screen.placement().drawGhost(new GuiDraw(graphics), slot.index,
                    SpriteIcon.gui(ghost.toString(), 16, 16), slot.x, slot.y);
        }
    }
}
