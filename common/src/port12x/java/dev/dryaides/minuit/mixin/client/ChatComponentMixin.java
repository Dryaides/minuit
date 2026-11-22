package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The chat's background in the theme of the whole-game pack while it is loaded: the game draws it with black fills,
 * so the colour changes at those calls ({@link WholeGame#chatFill}).
 */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {

    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), index = 4, require = 0)
    private int minuit$fill(int color) {
        return WholeGame.chatFill(color, false);
    }
}
