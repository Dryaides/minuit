package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.widget.HeldItemCard;
import dev.dryaides.minuit.internal.ChatBubbles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * The HUD's held item name and chat entry. Forge's ForgeIngameGui calls the name draw too; Forge's chat
 * event fires before handleChat, so a cancelled line never reaches it.
 */
@Mixin(Gui.class)
public abstract class GuiHudMixin {

    @Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void minuit$cardReplacesName(PoseStack pose, CallbackInfo ci) {
        if (HeldItemCard.replacesGameLine()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleChat", at = @At("HEAD"))
    private void minuit$chatBubble(ChatType type, Component line, UUID sender, CallbackInfo ci) {
        if (ChatBubbles.fromGameChat && type == ChatType.CHAT) {
            minuit$heard(sender, line);
        }
    }

    private static void minuit$heard(UUID sender, Component line) {
        Minecraft client = Minecraft.getInstance();
        Entity camera = client.getCameraEntity();
        Player speaker = sender == null || client.level == null || camera == null ? null : client.level.getPlayerByUUID(sender);
        ChatBubbles.heardFrom(speaker == null ? -1 : speaker.getId(), speaker == null ? null : speaker.getScoreboardName(),
                speaker != null && client.getPlayerSocialManager().shouldHideMessageFrom(sender), line.getString(),
                speaker == null ? 0 : Math.sqrt(camera.distanceToSqr(speaker)));
    }
}
