package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The chat input line's background in the theme of the whole-game pack while it is loaded ({@link WholeGame#chatFill}). */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), index = 4, require = 0)
    private int minuit$fill(int color) {
        return WholeGame.chatFill(color, true);
    }
}
