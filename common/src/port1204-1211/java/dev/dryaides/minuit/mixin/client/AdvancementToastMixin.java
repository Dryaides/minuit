package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.widget.ToastSpec;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.internal.GameToasts;
import dev.dryaides.minuit.port.mc.AdvancementToasts;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game's advancement toast in the theme of minuit's own page when the player chose so
 * ({@link GameToasts#THEMED}), 1.20.4 to 1.21.1. The toast stays the game's in the game's stack. On this version one method
 * draws, plays the challenge sound and answers the time, so the themed path keeps the last two as the game does.
 */
@Mixin(AdvancementToast.class)
public abstract class AdvancementToastMixin {

    @Shadow
    @Final
    private AdvancementHolder advancement;

    @Shadow
    private boolean playedSound;

    @Unique
    private ToastSpec minuit$spec;

    @Unique
    private GameToasts.Kind minuit$kind;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void minuit$themed(GuiGraphics graphics, ToastComponent toasts, long visibleForMs,
                                CallbackInfoReturnable<Toast.Visibility> cir) {
        if (MinuitClient.gameToasts() != GameToasts.THEMED) {
            return;
        }
        DisplayInfo display = this.advancement.value().display().orElse(null);
        if (display == null) {
            return;
        }
        if (this.minuit$spec == null) {
            AdvancementType type = display.getType();
            this.minuit$kind = type == AdvancementType.CHALLENGE ? GameToasts.Kind.CHALLENGE
                    : type == AdvancementType.GOAL ? GameToasts.Kind.GOAL : GameToasts.Kind.TASK;
            this.minuit$spec = AdvancementToasts.spec(type.getDisplayName(), display.getTitle(), this.minuit$kind,
                    display.getIcon());
        }
        GameToasts.drawAdvancement(new GuiDraw(graphics), null, this.minuit$spec, this.minuit$kind, 0, 0, visibleForMs, toasts.getNotificationDisplayTimeMultiplier());
        if (!this.playedSound && visibleForMs > 0L) {
            this.playedSound = true;
            if (this.minuit$kind == GameToasts.Kind.CHALLENGE) {
                toasts.getMinecraft().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F));
            }
        }
        cir.setReturnValue(visibleForMs >= 5000.0 * toasts.getNotificationDisplayTimeMultiplier()
                ? Toast.Visibility.HIDE : Toast.Visibility.SHOW);
    }
}
