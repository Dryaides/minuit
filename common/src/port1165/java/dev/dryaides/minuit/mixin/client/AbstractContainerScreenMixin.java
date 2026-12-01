package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.MinuitContainerScreen;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.internal.ContainerTab;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The slots the screen hides ({@link MinuitContainerScreen#showsSlot}) are neither drawn nor found
 * under the pointer, a slot is drawn and found at the screen's offset
 * ({@link MinuitContainerScreen#slotOffsetX}), and the carried stack is not drawn while the screen asks so
 * ({@link MinuitContainerScreen#drawsCarried}); the snapback item still flies home. 1.16.5 draws
 * the slots through the GL matrix, so the offset moves that matrix.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Shadow
    protected Slot hoveredSlot;

    @Shadow
    private ItemStack snapbackItem;

    @Unique
    private boolean minuit$slotMoved;

    @Shadow
    private boolean isHovering(Slot slot, double x, double y) {
        throw new AssertionError();
    }

    @Shadow
    private Slot findSlot(double x, double y) {
        throw new AssertionError();
    }

    @Inject(method = "findSlot", at = @At("HEAD"), cancellable = true)
    private void minuit$shownSlot(double x, double y, CallbackInfoReturnable<Slot> cir) {
        if ((Object) this instanceof MinuitContainerScreen<?>) {
            MinuitContainerScreen<?> screen = (MinuitContainerScreen<?>) (Object) this;
            Slot found = null;
            if (!screen.placement().reachable(x, y)) {
                cir.setReturnValue(null);
                return;
            }
            for (Slot slot : this.menu.slots) {
                if (slot.isActive() && screen.placement().finds(slot.index) && screen.showsSlot(slot)
                        && isHovering(slot, x - screen.slotOffsetX(slot) - screen.placement().shiftX(slot.index),
                                y - screen.slotOffsetY(slot) - screen.placement().shiftY(slot.index))) {
                    found = slot;
                    break;
                }
            }
            cir.setReturnValue(found);
        }
    }

    @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
    private void minuit$hiddenSlot(PoseStack pose, Slot slot, CallbackInfo ci) {
        this.minuit$slotMoved = false;
        if ((Object) this instanceof MinuitContainerScreen<?>) {
            MinuitContainerScreen<?> screen = (MinuitContainerScreen<?>) (Object) this;
            if (!screen.showsSlot(slot) || !screen.placement().drawsItem(slot.index)) {
                ci.cancel();
                return;
            }
            float ox = screen.slotOffsetX(slot) + screen.placement().shiftX(slot.index);
            float oy = screen.slotOffsetY(slot) + screen.placement().shiftY(slot.index);
            if (ox != 0F || oy != 0F) {
                RenderSystem.pushMatrix();
                RenderSystem.translatef(ox, oy, 0F);
                this.minuit$slotMoved = true;
            }
        }
    }

    @Inject(method = "renderSlot", at = @At("RETURN"))
    private void minuit$movedSlotBack(PoseStack pose, Slot slot, CallbackInfo ci) {
        if (this.minuit$slotMoved) {
            this.minuit$slotMoved = false;
            RenderSystem.popMatrix();
        }
    }

    /** The render loop picks the hovered slot inline, at the menu's places; the screen's lookup replaces it before labels, tooltip and keys read it. */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lcom/mojang/blaze3d/vertex/PoseStack;II)V"))
    private void minuit$hiddenHover(PoseStack pose, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if ((Object) this instanceof MinuitContainerScreen<?>) {
            this.hoveredSlot = findSlot(mouseX, mouseY);
        }
    }

    @Inject(method = "renderFloatingItem", at = @At("HEAD"), cancellable = true)
    private void minuit$hiddenCarried(ItemStack stack, int x, int y, String count, CallbackInfo ci) {
        if ((Object) this instanceof MinuitContainerScreen<?> && stack != this.snapbackItem
                && !((MinuitContainerScreen<?>) (Object) this).drawsCarried()) {
            ci.cancel();
        }
    }

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    /** minuit's own container screens draw their tab; the creative tabs fill the top edge. */
    @Unique
    private boolean minuit$hasTab() {
        return !((Object) this instanceof MinuitContainerScreen<?>) && !((Object) this instanceof CreativeModeInventoryScreen);
    }

    /** The theme tab on a container screen minuit does not draw, before the labels, where the pose stands at the container's corner. */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lcom/mojang/blaze3d/vertex/PoseStack;II)V"))
    private void minuit$themeTab(PoseStack pose, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if (minuit$hasTab()) {
            ContainerTab.draw(this, new GuiDraw(pose), this.leftPos, this.topPos, this.leftPos, this.topPos, mouseX, mouseY);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void minuit$themeTabTip(PoseStack pose, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if (minuit$hasTab()) {
            ContainerTab.drawTip(this, new GuiDraw(pose), this.leftPos, this.topPos, mouseX, mouseY);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void minuit$clickThemeTab(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (minuit$hasTab() && button == 0 && ContainerTab.click(this, this.leftPos, this.topPos, mouseX, mouseY)) {
            cir.setReturnValue(true);
        }
    }

    /** Back from the theme page the screen comes again: the menu stays open. */
    @Inject(method = "removed", at = @At("HEAD"), cancellable = true)
    private void minuit$backFromThemePage(CallbackInfo ci) {
        if (ContainerTab.leaving(this)) {
            ci.cancel();
        }
    }
}
