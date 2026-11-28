package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ChatBubbles;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public final class ChatBubbleHook {
    private ChatBubbleHook() {
    }

    public static void heard(UUID sender, Component line) {
        Minecraft client = Minecraft.getInstance();
        if (sender == null || client.level == null || client.getCameraEntity() == null
                || client.getPlayerSocialManager().shouldHideMessageFrom(sender)) {
            return;
        }
        net.minecraft.world.entity.player.Player speaker = client.level.getPlayerByUUID(sender);
        if (speaker != null) {
            ChatBubbles.heard(speaker.getId(), speaker.getScoreboardName(), line.getString(),
                    Math.sqrt(client.getCameraEntity().distanceToSqr(speaker)));
        }
    }
}
