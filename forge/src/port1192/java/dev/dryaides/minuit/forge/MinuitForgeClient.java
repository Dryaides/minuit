package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.client.ItemTipHook;
import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.internal.ContainerTab;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.client.ConfigScreenHandler;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitTooltip;
import dev.dryaides.minuit.client.TipPipe;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import dev.dryaides.minuit.client.ThemeReload;
import dev.dryaides.minuit.client.form.FormScreen;
import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.port.mc.Bridges;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import dev.dryaides.minuit.port.mc.HudFeed;
import dev.dryaides.minuit.port.mc.WirePayload;
import dev.dryaides.minuit.wire.Channels;
import dev.dryaides.minuit.internal.port.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import dev.dryaides.minuit.client.ThemeKey;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Reads the player's theme choice before any screen asks for a theme, and the theme files on each
 * reload. Sends the hello at join when the server has the {@code minuit:hello} channel, and the form
 * input. Draws the speech bubbles over entities under the chat.
 */
final class MinuitForgeClient {

    private MinuitForgeClient() {
    }

    static void init(IEventBus modBus) {
        Bridges.install();
        dev.dryaides.minuit.client.ModIcons.source(id -> net.minecraftforge.fml.ModList.get().getModContainerById(id).map(c -> c.getModInfo())
                .map(info -> dev.dryaides.minuit.client.ModIcons.ModFile.at(info.getOwningFile().getFile().getFilePath(),
                        info.getLogoFile().orElse(null))).orElse(null));
        TipPipe.install(new ForgeTips());
        dev.dryaides.minuit.client.MinuitKeys.modifiers(new ForgeKeys());
        Platform.development(!FMLEnvironment.production);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () ->
                new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new ThemeScreen(parent, ContainerTab.THEME_ID)));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(MinuitClient::themeChoices));
        modBus.addListener((RegisterKeyMappingsEvent event) -> ThemeKey.KEYS.forEach(event::register));
        // Lowest, so the roll read is the one every other mod left.
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles.class,
                event -> dev.dryaides.minuit.internal.port.CameraRoll.degrees(event.getRoll()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                ThemeKey.tick();
            }
        });
        modBus.addListener((RegisterClientTooltipComponentFactoriesEvent event) ->
                event.register(MinuitTooltip.class, MinuitTooltip::client));
        modBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(new ThemeReload()));
        modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerBelow(VanillaGuiOverlay.CHAT_PANEL.id(),
                "bubbles", (gui, pose, partial, width, height) -> BubbleLayer.render(pose, partial)));
        modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerBelow(VanillaGuiOverlay.CHAT_PANEL.id(),
                "hud", (gui, pose, partial, width, height) -> HudFeed.render(pose, partial)));
        ClientForms.connect(MinuitForgeClient::send, FormScreen.HOST);
        // Lowest, so a REPLACE tip clears the lines other mods added too.
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                net.minecraftforge.client.event.RenderTooltipEvent.GatherComponents.class,
                event -> ItemTipHook.gather(event.getItemStack(), event.getTooltipElements()));
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                net.minecraftforge.client.event.ClientChatReceivedEvent.class, event -> {
                    if (!event.isSystem()) {
                        dev.dryaides.minuit.client.ChatBubbleHook.heard(event.getMessageSigner().profileId(), event.getMessage());
                    }
                });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                Minecraft.getInstance().execute(ClientForms::left));
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            if (MinuitForge.HELLO.isRemotePresent(event.getConnection())) {
                sendHello();
            }
        });
    }

    static void sendHello() {
        send(Channels.HELLO, Handshakes.clientHello());
    }

    private static void send(String channel, byte[] bytes) {
        WirePayload payload = WirePayload.of(channel, bytes);
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            connection.send(new ServerboundCustomPayloadPacket(payload.channel(), payload.buf()));
        }
    }
}
