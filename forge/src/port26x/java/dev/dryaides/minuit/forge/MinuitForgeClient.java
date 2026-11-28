package dev.dryaides.minuit.forge;

import java.util.function.Consumer;
import dev.dryaides.minuit.client.ChatBubbleHook;
import dev.dryaides.minuit.client.ItemTipHook;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitKeys;
import dev.dryaides.minuit.client.MinuitTooltip;
import dev.dryaides.minuit.client.ModIcons;
import dev.dryaides.minuit.client.ThemeKey;
import dev.dryaides.minuit.client.ThemeReload;
import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.client.form.FormScreen;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.port.CameraRoll;
import dev.dryaides.minuit.internal.port.Platform;
import dev.dryaides.minuit.port.mc.Bridges;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import dev.dryaides.minuit.port.mc.HudFeed;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Reads the player's theme choice before any screen asks for a theme, and the theme files on each
 * reload. Sends the hello at join when the server has the {@code minuit:hello} channel, and the form
 * input. Draws the speech bubbles over entities under the chat, and the mods' HUD parts over them.
 */
final class MinuitForgeClient {

    private MinuitForgeClient() {
    }

    static void init(FMLJavaModLoadingContext context) {
        // Forge 26 has no tooltip queue overload that keeps the style id: the item tip mixins carry declared tips, as on Fabric.
        ItemTipHook.mixinPath = true;
        Bridges.install();
        ModIcons.source(id -> ModList.getModContainerById(id).map(c -> c.getModInfo())
                .map(info -> ModIcons.ModFile.at(info.getOwningFile().getFile().getFilePath(),
                        info.getLogoFile().orElse(null))).orElse(null));
        MinuitKeys.modifiers(new ForgeKeys());
        Platform.development(!FMLEnvironment.production);
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () ->
                new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new ThemeScreen(parent, ContainerTab.THEME_ID)));
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(
                event -> event.enqueueWork((Runnable) MinuitClient::themeChoices));
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            // Forge 26 registers no key category of its own: the vanilla list needs minuit's before its keys.
            KeyMapping.Category.register(ThemeKey.KEY.getCategory().id());
            ThemeKey.KEYS.forEach(event::register);
        });
        RegisterClientTooltipComponentFactoriesEvent.BUS.addListener(
                event -> event.register(MinuitTooltip.class, MinuitTooltip::client));
        RegisterClientReloadListenersEvent.BUS.addListener(event -> event.registerReloadListener(new ThemeReload()));
        AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw()
                .addBelow(ForgeLayeredDraw.POST_SLEEP_STACK, Identifier.fromNamespaceAndPath("minuit", "bubbles"),
                        ForgeLayeredDraw.CHAT_OVERLAY, BubbleLayer::render)
                .addBelow(ForgeLayeredDraw.POST_SLEEP_STACK, Identifier.fromNamespaceAndPath("minuit", "hud"),
                        ForgeLayeredDraw.CHAT_OVERLAY, HudFeed::render));
        // Lowest, so the roll read is the one every other mod left.
        ViewportEvent.ComputeCameraAngles.BUS.addListener(Priority.LOWEST, event -> CameraRoll.degrees(event.getRoll()));
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ThemeKey.tick());
        ClientForms.connect(ForgeChannels::toServer, FormScreen.HOST);
        ClientChatReceivedEvent.Player.BUS.addListener(Priority.LOWEST,
                (Consumer<ClientChatReceivedEvent.Player>) event -> ChatBubbleHook.heard(event.getSender(), event.getMessage()));
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> Minecraft.getInstance().execute(ClientForms::left));
        ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(event -> {
            if (ForgeChannels.HELLO.isRemotePresent(event.getConnection())) {
                ForgeChannels.sendHello();
            }
        });
    }
}
