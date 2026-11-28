package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.GameArea;
import dev.dryaides.minuit.internal.WholeGame;
import dev.dryaides.minuit.port.mc.GameScreens;
import dev.dryaides.minuit.internal.LabelShadow;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The game's dark grey labels on a container screen's panel (its title, "Inventory") in the theme's text colour while
 * the whole-game pack is loaded ({@link WholeGame#panelText}), one hook for every container screen, the game's and
 * mods', that writes in that grey, and for the advancement window's title. Both text paths: the string one and the one components and wrapped lines take.
 */
@Mixin(GuiGraphics.class)
public abstract class PanelTextMixin {

    @ModifyVariable(method = {
            "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
            "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"},
            at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private int minuit$panelInk(int color) {
        Screen s = WholeGame.on(GameArea.INVENTORIES) ? GameScreens.current() : null;
        return s instanceof AbstractContainerScreen<?> || s instanceof AdvancementsScreen
                ? WholeGame.panelText(color) : color;
    }

    /** A button or slider label's shadow, kept or dropped by its ink ({@link WholeGame#labelShadow}). */
    @ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private boolean minuit$labelShadow(boolean shadow) {
        int ink = LabelShadow.ink;
        return ink == 0 ? shadow : WholeGame.labelShadow(ink, shadow);
    }
}
