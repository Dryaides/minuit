package dev.dryaides.minuit.neoforge;

import dev.dryaides.minuit.client.ItemTipHook;
import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.internal.ContainerTab;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import dev.dryaides.minuit.client.GameTooltips;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitTooltip;
import dev.dryaides.minuit.client.TipPipe;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import dev.dryaides.minuit.client.ThemeReload;
import dev.dryaides.minuit.port.mc.Bridges;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import dev.dryaides.minuit.port.mc.HudFeed;
import dev.dryaides.minuit.port.mc.GameIds;
import dev.dryaides.minuit.client.form.FormScreen;
import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.port.mc.WirePayload;
import dev.dryaides.minuit.port.mc.WholeGamePacks;
import dev.dryaides.minuit.internal.port.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import dev.dryaides.minuit.client.ThemeKey;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Reads the player's theme choice before any screen asks for a theme, and the theme files on each
 * reload. Sends the hello at join when the server accepts {@code minuit:hello}, and the form input.
 * Draws the speech bubbles over entities under the chat, and the tooltip box in the player's theme when they chose so.
 */
@Mod(value = "minuit", dist = Dist.CLIENT)
public final class MinuitNeoForgeClient {

    /** The loader's gather event for item lines, and the stack kept for its tooltip events. */
    private static final TipPipe.Loader TIPS = new TipPipe.Loader() {
        @Override
        public List<ClientTooltipComponent> gather(ItemStack stack, List<Component> lines,
                                                   Optional<TooltipComponent> image, int mx, int screenW, int screenH,
                                                   Font font) {
            return ClientHooks.gatherTooltipComponents(stack, lines, image, mx, screenW, screenH, font);
        }

        @Override
        public void item(GuiGraphics g, Font font, List<Component> lines, Optional<TooltipComponent> image,
                         ItemStack stack, int mx, int my) {
            g.renderTooltip(font, lines, image, stack, mx, my);
        }
    };

    public MinuitNeoForgeClient(IEventBus modBus, ModContainer container) {
        Bridges.install();
        dev.dryaides.minuit.client.ModIcons.source(NeoForgeModIcons::file);
        TipPipe.install(TIPS);
        WholeGamePacks.install();
        dev.dryaides.minuit.client.MinuitKeys.modifiers(new NeoForgeKeys());
        Platform.development(!FMLEnvironment.production);
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(ThemeKey.KEY));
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
        modBus.addListener(RegisterClientReloadListenersEvent.class,
                event -> event.registerReloadListener(new ThemeReload()));
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelow(VanillaGuiLayers.CHAT,
                GameIds.of("minuit", "bubbles"), BubbleLayer::render));
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelow(VanillaGuiLayers.CHAT,
                GameIds.of("minuit", "hud"), (graphics, delta) -> HudFeed.render(graphics, delta.getGameTimeDeltaPartialTick(false))));
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, event -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
                BubbleLayer.surfaces(event.getCamera().getPosition());
            }
        });
        ClientForms.connect((channel, bytes) -> PacketDistributor.sendToServer(WirePayload.of(channel, bytes)), FormScreen.HOST);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, RenderTooltipEvent.Color.class,
                MinuitNeoForgeClient::themedTooltip);
        // Lowest, so a REPLACE tip clears the lines other mods added too.
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,
                net.neoforged.neoforge.client.event.RenderTooltipEvent.GatherComponents.class,
                event -> ItemTipHook.gather(event.getItemStack(), event.getTooltipElements()));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class,
                event -> Minecraft.getInstance().execute(ClientForms::left));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null && connection.hasChannel(WirePayload.HELLO)) {
                PacketDistributor.sendToServer(new WirePayload(WirePayload.HELLO, Handshakes.clientHello()));
            }
        });
    }

    /**
     * NeoForge draws the tooltip box through the colour overload, after this event: the theme's frame goes first and
     * the game's fills turn see-through. Colours another mod set keep the game's box in them.
     */
    private static void themedTooltip(RenderTooltipEvent.Color event) {
        boolean gameBox = event.getBackgroundStart() == event.getOriginalBackgroundStart()
                && event.getBackgroundEnd() == event.getOriginalBackgroundEnd()
                && event.getBorderStart() == event.getOriginalBorderStart()
                && event.getBorderEnd() == event.getOriginalBorderEnd();
        if (GameTooltips.frame(event.getGraphics(), event.getX(), event.getY(),
                event.getComponents(), event.getFont(),
                GameTooltips.DEPTH, gameBox)) {
            event.setBackground(0);
            event.setBorderStart(0);
            event.setBorderEnd(0);
        }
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
