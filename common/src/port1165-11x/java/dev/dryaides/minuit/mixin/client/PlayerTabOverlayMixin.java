package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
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

/**
 * minuit's card in place of the game's player list ({@link PlayerListOverlay}) while the player or the modpack turned
 * it on. The game calls this method only on the frames it shows its list, so the card keeps the game's "when" and
 * its place in the HUD. 1.16.5 to 1.19.2.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @Shadow
    private Component header;

    @Shadow
    private Component footer;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void minuit$card(PoseStack pose, int screenWidth, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        if (PlayerListOverlay.drawInPlace(new GuiDraw(pose), screenWidth, () -> GamePlayers.lines(this.header),
                () -> GamePlayers.lines(this.footer))) {
            ci.cancel();
        }
    }
}
