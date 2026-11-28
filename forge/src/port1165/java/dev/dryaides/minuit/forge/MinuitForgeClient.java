package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.client.GameTooltips;
import dev.dryaides.minuit.client.ItemTipDraw;
import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.internal.ContainerTab;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.ExtensionPoint;
import dev.dryaides.minuit.client.MinuitClient;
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
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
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
        // 1.16.5 keeps the logo off IModInfo, on the loader's ModInfo
        dev.dryaides.minuit.client.ModIcons.source(id -> net.minecraftforge.fml.ModList.get().getModContainerById(id)
                .map(c -> c.getModInfo()).filter(i -> i instanceof net.minecraftforge.fml.loading.moddiscovery.ModInfo)
                .map(i -> (net.minecraftforge.fml.loading.moddiscovery.ModInfo) i)
                .map(info -> dev.dryaides.minuit.client.ModIcons.ModFile.at(
                        ((net.minecraftforge.fml.loading.moddiscovery.ModFileInfo) info.getOwningFile()).getFile().getFilePath(),
                        info.getLogoFile().orElse(null))).orElse(null));
        dev.dryaides.minuit.client.MinuitKeys.modifiers(new ForgeKeys());
        Platform.development(!FMLEnvironment.production);
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,
                () -> (minecraft, parent) -> new ThemeScreen(parent, ContainerTab.THEME_ID));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(MinuitClient::themeChoices));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ThemeKey.KEYS.forEach(ClientRegistry::registerKeyBinding)));
        // Lowest, so the roll read is the one every other mod left.
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                net.minecraftforge.client.event.EntityViewRenderEvent.CameraSetup.class,
                event -> dev.dryaides.minuit.internal.port.CameraRoll.degrees(event.getRoll()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                ThemeKey.tick();
            }
        });
        // Forge 36 has no client reload listener event: the resource manager exists once mods are constructed.
        ((ReloadableResourceManager) Minecraft.getInstance().getResourceManager()).registerReloadListener(new ThemeReload());
        // Under the chat: drawn as the chat's turn begins.
        MinecraftForge.EVENT_BUS.addListener((RenderGameOverlayEvent.Pre event) -> {
            if (event.getType() == RenderGameOverlayEvent.ElementType.CHAT) {
                BubbleLayer.render(event.getMatrixStack(), event.getPartialTicks());
                HudFeed.render(event.getMatrixStack(), event.getPartialTicks());
            }
        });
        ClientForms.connect(MinuitForgeClient::send, FormScreen.HOST);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderTooltipEvent.Pre event) -> {
            if (ItemTipDraw.draw(event.getMatrixStack(), event.getStack(), event.getX(), event.getY())) {
                event.setCanceled(true);
            }
        });
        // Item tooltips on Forge 1.16.5 go through Forge's own drawing: the theme clears its colours, draws the frame
        // once the box is laid, then the lines in its inks in place of Forge's white ones.
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                net.minecraftforge.client.event.RenderTooltipEvent.Color.class, event -> {
                    boolean gameBox = event.getBackground() == GameTooltips.GAME_BACKGROUND
                            && event.getBackground() == event.getOriginalBackground()
                            && event.getBorderStart() == event.getOriginalBorderStart()
                            && event.getBorderEnd() == event.getOriginalBorderEnd();
                    if (GameTooltips.open(event.getX(), event.getY(), 0, 0, gameBox) != null) {
                        event.setBackground(0);
                        event.setBorderStart(0);
                        event.setBorderEnd(0);
                    }
                });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderTooltipEvent.PostBackground event) -> {
            ItemTipLook look = ItemTipLook.current();
            if (look != null) {
                ItemTipLook.box(event.getX(), event.getY(), event.getWidth(), event.getHeight());
                GameTooltips.frame(event.getMatrixStack(), look, event.getX(), event.getY(), event.getWidth(),
                        event.getHeight(), GameTooltips.DEPTH);
                GameTooltips.text(event.getMatrixStack(), event.getFontRenderer(), event.getLines(), event.getX(),
                        event.getY(), event.getHeight());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderTooltipEvent.PostText event) -> {
            GameTooltips.restore();
            if (ItemTipLook.current() != null) {
                ItemTipLook.end();
            }
        });
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                net.minecraftforge.client.event.ClientChatReceivedEvent.class, event -> {
                    if (event.getType() == net.minecraft.network.chat.ChatType.CHAT) {
                        dev.dryaides.minuit.client.ChatBubbleHook.heard(event.getSenderUUID(), event.getMessage());
                    }
                });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggedOutEvent event) ->
                Minecraft.getInstance().execute(ClientForms::left));
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggedInEvent event) -> {
            if (MinuitForge.HELLO.isRemotePresent(event.getNetworkManager())) {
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
