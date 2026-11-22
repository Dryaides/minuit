package dev.dryaides.minuit.neoforge;

import dev.dryaides.minuit.client.ItemTipHook;
import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.internal.ContainerTab;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitTooltip;
import dev.dryaides.minuit.client.TipPipe;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import dev.dryaides.minuit.client.ThemeKey;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/**
 * Reads the player's theme choice before any screen asks for a theme, and the theme files on each
 * reload. Sends the hello at join when the server accepts {@code minuit:hello}, and the form input.
 * Draws the speech bubbles over entities under the chat, and the mods' HUD parts over them.
 */
@Mod(value = "minuit", dist = Dist.CLIENT)
public final class MinuitNeoForgeClient {

    public MinuitNeoForgeClient(IEventBus modBus, ModContainer container) {
        Bridges.install();
        dev.dryaides.minuit.client.ModIcons.source(NeoForgeModIcons::file);
        TipPipe.install((g, font, elements, stack, mx, my, style) ->
                g.setComponentTooltipFromElementsForNextFrame(font, elements, mx, my, stack, style));
        WholeGamePacks.install();
        dev.dryaides.minuit.client.MinuitKeys.modifiers(new NeoForgeKeys());
        Platform.development(!FMLLoader.getCurrent().isProduction());
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(ThemeKey.KEY.getCategory());
            event.register(ThemeKey.KEY);
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false,
                net.neoforged.neoforge.client.event.ClientChatReceivedEvent.class, event -> {
                    if (!event.isSystem()) {
                        chatBubble(event.getSender(), event.getMessage());
                    }
                });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> ThemeKey.tick());
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ThemeScreen(parent, ContainerTab.THEME_ID));
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork((Runnable) MinuitClient::themeChoices));
        modBus.addListener(RegisterClientTooltipComponentFactoriesEvent.class,
                event -> event.register(MinuitTooltip.class, MinuitTooltip::client));
        modBus.addListener(AddClientReloadListenersEvent.class, event -> event.addListener(
                Identifier.fromNamespaceAndPath("minuit", ThemeReload.ID), new ThemeReload()));
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelow(VanillaGuiLayers.CHAT,
                Identifier.fromNamespaceAndPath("minuit", "bubbles"), BubbleLayer::render));
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelow(VanillaGuiLayers.CHAT,
                Identifier.fromNamespaceAndPath("minuit", "hud"), HudFeed::render));
        modBus.addListener(RegisterClientPayloadHandlersEvent.class, event -> event.register(WirePayload.HELLO,
                (payload, context) -> context.reply(new WirePayload(WirePayload.HELLO, Handshakes.clientHello()))));
        NeoForge.EVENT_BUS.addListener(SubmitCustomGeometryEvent.class, event -> BubbleLayer.surfaces(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState));
        ClientForms.connect((channel, bytes) -> ClientPacketDistributor.sendToServer(WirePayload.of(channel, bytes)), FormScreen.HOST);
        // Lowest, so a REPLACE tip clears the lines other mods added too.
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,
                net.neoforged.neoforge.client.event.RenderTooltipEvent.GatherComponents.class,
                event -> ItemTipHook.gather(event.getItemStack(), event.getTooltipElements()));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class,
                event -> Minecraft.getInstance().execute(ClientForms::left));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null && connection.hasChannel(WirePayload.HELLO)) {
                ClientPacketDistributor.sendToServer(new WirePayload(WirePayload.HELLO, Handshakes.clientHello()));
            }
        });
    }

    /** A player's chat line, past the game's own hide list, to minuit's chat bubble over that player. */
    private static void chatBubble(java.util.UUID sender, net.minecraft.network.chat.Component line) {
        Minecraft client = Minecraft.getInstance();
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
