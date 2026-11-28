package dev.dryaides.minuit.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import dev.dryaides.minuit.widget.PlayerListOverlay;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.port.mc.GamePlayers;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.dryaides.minuit.internal.WholeGame;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * minuit's card in place of the game's player list ({@link PlayerListOverlay}) while the player or the modpack turned
 * it on. The game calls this method only on the frames it shows its list, so the card keeps the game's "when" and
 * its place in the HUD. 26.1.2, 26.2 and 26.3.
 *
 * <p>Otherwise the player list (Tab) takes the theme of the whole-game pack while it is loaded: the game draws its box and row
 * cells with plain fills and its header, footer and names in white, so the colours change at those calls
 * ({@link WholeGame#tabFill}, {@link WholeGame#tabText}).
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @Shadow
    private Component header;

    @Shadow
    private Component footer;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void minuit$card(GuiGraphicsExtractor graphics, int screenWidth, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        if (PlayerListOverlay.drawInPlace(new GuiDraw(graphics), screenWidth, () -> GamePlayers.lines(this.header),
                () -> GamePlayers.lines(this.footer))) {
            ci.cancel();
        }
    }

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), index = 4, require = 0)
    private int minuit$fill(int color) {
        return WholeGame.tabFill(color);
    }

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)V"),
            index = 4, require = 0)
    private int minuit$headerInk(int color) {
        return WholeGame.tabText(color, false);
    }

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"),
            index = 4, require = 0)
    private int minuit$nameInk(int color) {
        return WholeGame.tabText(color, true);
    }
}
