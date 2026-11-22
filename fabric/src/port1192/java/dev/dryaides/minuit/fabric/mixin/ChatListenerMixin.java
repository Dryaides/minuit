package dev.dryaides.minuit.fabric.mixin;

import dev.dryaides.minuit.internal.ChatBubbles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.time.Instant;
import java.util.UUID;

/**
 * Chat bubbles on Fabric 1.19.2, whose Fabric API has no client chat event: a signed player line the game
 * showed, the line as the chat box shows it, name included, like the 1.16.5 and 1.18.2 hooks. Fabric only (minuit-fabric1192.mixins.json): Forge's
 * chat event already feeds the bubbles.
 */
@Mixin(ChatListener.class)
public abstract class ChatListenerMixin {

    @Inject(method = "showMessageToPlayer", at = @At("RETURN"))
    private void minuit$chatBubble(ChatType.Bound bound, PlayerChatMessage message, Component decorated,
                                   PlayerInfo info, boolean onlyShowSecure, Instant time,
                                   CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || message.signer().isSystem()) {
            return;
        }
        UUID sender = message.signer().profileId();
        Minecraft client = Minecraft.getInstance();
        Entity camera = client.getCameraEntity();
        Player speaker = client.level == null || camera == null ? null : client.level.getPlayerByUUID(sender);
        ChatBubbles.heardFrom(speaker == null ? -1 : speaker.getId(), speaker == null ? null : speaker.getScoreboardName(),
                speaker != null && client.getPlayerSocialManager().shouldHideMessageFrom(sender), decorated.getString(),
                speaker == null ? 0 : Math.sqrt(camera.distanceToSqr(speaker)));
    }
}
