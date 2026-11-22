package dev.dryaides.minuit.mixin.client;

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
 * The game's chat entry on 1.18.2, for Fabric's chat bubbles (Forge's chat event fires before it). equals, not ==:
 * 1.19.2 compiles this with ChatType.CHAT a ResourceKey, has no Gui.handleChat, and require 0 leaves the inject out.
 */
@Mixin(Gui.class)
public abstract class GuiChatMixin {

    @Inject(method = "handleChat", at = @At("HEAD"), require = 0)
    private void minuit$chatBubble(ChatType type, Component line, UUID sender, CallbackInfo ci) {
        if (ChatBubbles.fromGameChat && ChatType.CHAT.equals(type)) {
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
