package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.client.ChatBubbleHook;
import dev.dryaides.minuit.client.GameTooltips;
import dev.dryaides.minuit.client.ItemTipHook;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitKeys;
import dev.dryaides.minuit.client.MinuitTooltip;
import dev.dryaides.minuit.client.ModIcons;
import dev.dryaides.minuit.client.ThemeKey;
import dev.dryaides.minuit.client.ThemeReload;
import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.client.TipPipe;
import dev.dryaides.minuit.client.form.FormScreen;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.port.CameraRoll;
import dev.dryaides.minuit.internal.port.Platform;
import dev.dryaides.minuit.port.mc.Bridges;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import dev.dryaides.minuit.port.mc.GameIds;
import dev.dryaides.minuit.port.mc.HudFeed;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Reads the player's theme choice before any screen asks for a theme, and the theme files on each
 * reload. Sends the hello at join when the server has the {@code minuit:hello} channel, and the form
 * input. Draws the speech bubbles over entities under the chat, and the tooltip box in the player's theme when
 * they chose so.
 */
final class MinuitForgeClient {

    private static final TipPipe.Loader TIPS = new TipPipe.Loader() {
        @Override
        public List<ClientTooltipComponent> gather(ItemStack stack, List<Component> lines,
                                                   Optional<TooltipComponent> image, int mx, int screenW, int screenH,
                                                   Font font) {
            return ForgeHooksClient.gatherTooltipComponents(stack, lines, image, mx, screenW, screenH, font);
        }

        @Override
        public void item(GuiGraphics g, Font font, List<Component> lines, Optional<TooltipComponent> image,
                         ItemStack stack, int mx, int my) {
            g.renderTooltip(font, lines, image, stack, mx, my);
        }
    };

    private MinuitForgeClient() {
    }

    static void init(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        Bridges.install();
        ModIcons.source(id -> ModList.get().getModContainerById(id).map(c -> c.getModInfo())
                .map(info -> ModIcons.ModFile.at(info.getOwningFile().getFile().getFilePath(),
                        info.getLogoFile().orElse(null))).orElse(null));
        TipPipe.install(TIPS);
        MinuitKeys.modifiers(new ForgeKeys());
        Platform.development(!FMLEnvironment.production);
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () ->
                new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new ThemeScreen(parent, ContainerTab.THEME_ID)));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(MinuitClient::themeChoices));
        modBus.addListener((RegisterKeyMappingsEvent event) -> ThemeKey.KEYS.forEach(event::register));
        modBus.addListener((RegisterClientTooltipComponentFactoriesEvent event) ->
                event.register(MinuitTooltip.class, MinuitTooltip::client));
        modBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(new ThemeReload()));
        modBus.addListener((AddGuiOverlayLayersEvent event) -> event.getLayeredDraw()
                .addBelow(ForgeLayeredDraw.POST_SLEEP_STACK, GameIds.of("minuit", "bubbles"),
                        ForgeLayeredDraw.CHAT_OVERLAY, BubbleLayer::render)
                .addBelow(ForgeLayeredDraw.POST_SLEEP_STACK, GameIds.of("minuit", "hud"),
                        ForgeLayeredDraw.CHAT_OVERLAY,
                        (graphics, delta) -> HudFeed.render(graphics, delta.getGameTimeDeltaPartialTick(false))));
        // Lowest, so the roll read is the one every other mod left.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ViewportEvent.ComputeCameraAngles.class,
                event -> CameraRoll.degrees(event.getRoll()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> ThemeKey.tick());
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
                BubbleLayer.surfaces(event.getCamera().getPosition());
            }
        });
        ClientForms.connect(ForgeChannels::toServer, FormScreen.HOST);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, RenderTooltipEvent.Color.class,
                MinuitForgeClient::themedTooltip);
        // Lowest, so a REPLACE tip clears the lines other mods added too.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, RenderTooltipEvent.GatherComponents.class,
                event -> ItemTipHook.gather(event.getItemStack(), event.getTooltipElements()));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ClientChatReceivedEvent.class, event -> {
            if (!event.isSystem()) {
                ChatBubbleHook.heard(event.getSender(), event.getMessage());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                Minecraft.getInstance().execute(ClientForms::left));
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            if (ForgeChannels.HELLO.isRemotePresent(event.getConnection())) {
                ForgeChannels.sendHello();
            }
        });
    }

    /**
     * Forge draws the tooltip box through the colour overload, after this event: the theme's frame goes first and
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
}
