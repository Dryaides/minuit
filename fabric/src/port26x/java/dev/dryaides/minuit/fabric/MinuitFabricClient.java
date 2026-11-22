package dev.dryaides.minuit.fabric;

import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitTooltip;
import dev.dryaides.minuit.client.ThemeReload;
import dev.dryaides.minuit.port.mc.Bridges;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import dev.dryaides.minuit.port.mc.HudFeed;
import dev.dryaides.minuit.client.form.FormScreen;
import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.port.mc.WirePayload;
import dev.dryaides.minuit.port.mc.WholeGamePacks;
import dev.dryaides.minuit.internal.port.Platform;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import dev.dryaides.minuit.client.ThemeKey;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ServerboundPlayChannelEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/**
 * Reads the player's theme choice before any screen asks for a theme, and the theme files on each
 * reload. Sends the hello once the server accepts {@code minuit:hello}, and shows the forms it sends.
 * Draws the speech bubbles over entities under the chat, and the mods' HUD parts over them.
 */
public final class MinuitFabricClient implements ClientModInitializer {

    // Fabric fires the channel REGISTER event for the channels it learnt in login or configuration while the
    // connection is still in that phase, where a play packet ends the join; the hello waits for JOIN.
    private static volatile boolean joined;

    @Override
    public void onInitializeClient() {
        // No tooltip event on Fabric: the item tip mixins carry declared item tips.
        dev.dryaides.minuit.client.ItemTipHook.mixinPath = true;
        Bridges.install();
        dev.dryaides.minuit.client.ModIcons.source(FabricModIcons::file);
        WholeGamePacks.install();
        Platform.development(FabricLoader.getInstance().isDevelopmentEnvironment());
        KeyMapping.Category.register(ThemeKey.KEY.getCategory().id());
        KeyMappingHelper.registerKeyMapping(ThemeKey.KEY);
        ClientTickEvents.END_CLIENT_TICK.register(client -> ThemeKey.tick());
        MinuitClient.themeChoices();
        ClientTooltipComponentCallback.EVENT.register(data -> data instanceof MinuitTooltip own ? own.client() : null);
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                Identifier.fromNamespaceAndPath("minuit", ThemeReload.ID), new ThemeReload());
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("minuit", "bubbles"), BubbleLayer::render);
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> BubbleLayer.surfaces(context.poseStack(),
                context.submitNodeCollector(), context.levelState().cameraRenderState));
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("minuit", "hud"), HudFeed::render);

        ClientPlayNetworking.registerGlobalReceiver(WirePayload.HELLO,
                (payload, context) -> ClientPlayNetworking.send(hello()));
        ClientForms.connect((channel, bytes) -> ClientPlayNetworking.send(WirePayload.of(channel, bytes)), FormScreen.HOST);
        ClientPlayNetworking.registerGlobalReceiver(WirePayload.SCREEN,
                (payload, context) -> context.client().execute(() -> ClientForms.screen(payload.bytes())));
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.CHAT.register(
                (message, signed, sender, params, received) -> chatBubble(sender == null ? null : sender.id(), message));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            joined = false;
            client.execute(ClientForms::left);
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            joined = true;
            if (ClientPlayNetworking.canSend(WirePayload.HELLO)) {
                sender.sendPacket(hello());
            }
        });
        ServerboundPlayChannelEvents.REGISTER.register((handler, sender, client, channels) -> {
            if (joined && channels.contains(WirePayload.HELLO.id())) {
                sender.sendPacket(hello());
            }
        });
    }

    private static WirePayload hello() {
        return new WirePayload(WirePayload.HELLO, Handshakes.clientHello());
    }

    /** A player's chat line, past the game's own hide list, to minuit's chat bubble over that player. */
    private static void chatBubble(java.util.UUID sender, net.minecraft.network.chat.Component line) {
        net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
        if (sender == null || client.level == null || client.getCameraEntity() == null
                || client.getPlayerSocialManager().shouldHideMessageFrom(sender)) {
            return;
        }
        net.minecraft.world.entity.player.Player speaker = client.level.getPlayerByUUID(sender);
        if (speaker != null) {
            dev.dryaides.minuit.internal.ChatBubbles.heard(speaker.getId(), speaker.getScoreboardName(), line.getString(),
                    Math.sqrt(client.getCameraEntity().distanceToSqr(speaker)));
        }
    }
}
