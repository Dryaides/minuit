package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.ToastSpec;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.internal.GameToasts;
import dev.dryaides.minuit.port.mc.GameScreens;
import dev.dryaides.minuit.port.mc.AdvancementToasts;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game's advancement toast in the theme of minuit's own page when the player chose so
 * ({@link GameToasts#THEMED}). Only the drawing is replaced: the toast stays the game's in the game's stack, and its
 * time and challenge sound live in other methods, left as they are.
 */
@Mixin(AdvancementToast.class)
public abstract class AdvancementToastMixin {

    @Shadow
    @Final
    private AdvancementHolder advancement;

    @Shadow
    @Final
    private ItemStack iconItem;

    @Unique
    private ToastSpec minuit$spec;

    @Unique
    private GameToasts.Kind minuit$kind;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void minuit$themed(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs, CallbackInfo ci) {
        if (MinuitClient.gameToasts() != GameToasts.THEMED) {
            return;
        }
        DisplayInfo display = this.advancement.value().display().orElse(null);
        if (display == null) {
            return;
        }
        if (this.minuit$spec == null) {
            AdvancementType type = GameScreens.advancementType(display);
            this.minuit$kind = type == AdvancementType.CHALLENGE ? GameToasts.Kind.CHALLENGE
                    : type == AdvancementType.GOAL ? GameToasts.Kind.GOAL : GameToasts.Kind.TASK;
            this.minuit$spec = AdvancementToasts.spec(type.getDisplayName(), GameScreens.advancementTitle(display),
                    this.minuit$kind, this.iconItem);
        }
        GameToasts.drawAdvancement(new GuiDraw(graphics), null, this.minuit$spec, this.minuit$kind, 0, 0,
                fullyVisibleForMs, GameScreens.toasts().getNotificationDisplayTimeMultiplier());
        ci.cancel();
    }
}
