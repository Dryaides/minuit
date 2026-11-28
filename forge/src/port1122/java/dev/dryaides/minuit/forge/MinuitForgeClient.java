package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.widget.PlayerListOverlay;
import dev.dryaides.minuit.client.ContainerTabs;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitMenuScreens;
import dev.dryaides.minuit.client.ThemeReload;
import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.KeyCategory;
import dev.dryaides.minuit.client.form.FormScreen;
import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.internal.port.Platform;
import dev.dryaides.minuit.port.mc.Bridges;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import dev.dryaides.minuit.port.mc.GamePlayers;
import dev.dryaides.minuit.port.mc.GameWorldView;
import dev.dryaides.minuit.port.mc.HudFeed;
import dev.dryaides.minuit.port.mc.WirePayload;
import dev.dryaides.minuit.wire.Channels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

/**
 * Hands core the game, reads the player's theme choice before any screen asks for a theme and the theme
 * files on each reload, swaps container screens as they open, puts the theme tab on the game's container
 * screens, draws the speech bubbles under the chat,
 * and carries the client end of the wire.
 *
 * <p>The hello goes out on the first client tick with a player after a connect, never from the connect
 * event itself, which FML posts on the netty thread during the login handshake.
 */
final class MinuitForgeClient {

    private static volatile boolean helloDue;
    private static boolean fovSeen;
    private static final KeyBinding THEME_KEY = new KeyBinding("key.minuit.themes", 0, KeyCategory.LANG_KEY);
    private static final KeyBinding EDIT_HUD_KEY = new KeyBinding("key.minuit.edit_hud", 0, KeyCategory.LANG_KEY);

    private MinuitForgeClient() {
    }

    static void preInit() {
        Bridges.install();
        dev.dryaides.minuit.client.ModIcons.source(id -> {
            net.minecraftforge.fml.common.ModContainer mod = net.minecraftforge.fml.common.Loader.instance().getIndexedModList().get(id);
            return mod == null || mod.getMetadata() == null || mod.getSource() == null ? null
                    : dev.dryaides.minuit.client.ModIcons.ModFile.at(mod.getSource().toPath(), mod.getMetadata().logoFile);
        });
        Platform.development(Boolean.TRUE.equals(Launch.blackboard.get("fml.deobfuscatedEnvironment")));
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(new ThemeReload());
        ClientForms.connect(MinuitForgeClient::send, FormScreen.HOST);
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    static void init() {
        MinuitClient.themeChoices();
        ClientRegistry.registerKeyBinding(THEME_KEY);
        ClientRegistry.registerKeyBinding(EDIT_HUD_KEY);
    }

    /** A message from the server, on the netty thread. */
    static void received(String channel, byte[] bytes) {
        Minecraft mc = Minecraft.getMinecraft();
        if (WirePayload.SCREEN.equals(channel)) {
            mc.addScheduledTask(() -> ClientForms.screen(bytes));
        } else if (WirePayload.HUD.equals(channel)) {
            mc.addScheduledTask(() -> ClientForms.hud(bytes));
        } else if (WirePayload.HELLO.equals(channel)) {
            mc.addScheduledTask(MinuitForgeClient::sendHello);
        }
    }

    private static void sendHello() {
        send(Channels.HELLO, Handshakes.clientHello());
    }

    private static void send(String channel, byte[] bytes) {
        if (Minecraft.getMinecraft().getConnection() == null) {
            return;
        }
        String name = WirePayload.name(channel);
        MinuitForge.channel(name).sendToServer(WirePayload.packet(name, bytes));
    }

    public static final class Events {

        // Lowest, so the roll read is the one every other mod left.
        @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
        public void onCameraAngles(EntityViewRenderEvent.CameraSetup event) {
            dev.dryaides.minuit.internal.port.CameraRoll.degrees(event.getRoll());
        }

        @SubscribeEvent
        public void onTooltip(net.minecraftforge.client.event.RenderTooltipEvent.Pre event) {
            if (dev.dryaides.minuit.client.ItemTipDraw.draw(event.getStack(), event.getX(), event.getY())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
        public void onTooltipColours(net.minecraftforge.client.event.RenderTooltipEvent.Color event) {
            boolean gameBox = event.getBackground() == dev.dryaides.minuit.client.GameTooltips.GAME_BACKGROUND
                    && event.getBackground() == event.getOriginalBackground()
                    && event.getBorderStart() == event.getOriginalBorderStart()
                    && event.getBorderEnd() == event.getOriginalBorderEnd();
            if (dev.dryaides.minuit.client.GameTooltips.colours(event.getX(), event.getY(), gameBox)) {
                event.setBackground(0);
                event.setBorderStart(0);
                event.setBorderEnd(0);
            }
        }

        @SubscribeEvent
        public void onTooltipBox(net.minecraftforge.client.event.RenderTooltipEvent.PostBackground event) {
            dev.dryaides.minuit.client.GameTooltips.box(event.getX(), event.getY(), event.getWidth(), event.getHeight(),
                    event.getLines(), event.getFontRenderer());
        }

        @SubscribeEvent
        public void onTooltipText(net.minecraftforge.client.event.RenderTooltipEvent.PostText event) {
            dev.dryaides.minuit.client.GameTooltips.text();
        }

        @SubscribeEvent
        public void onOpen(GuiOpenEvent event) {
            MinuitMenuScreens.onOpen(event);
        }

        @SubscribeEvent
        public void onBackground(GuiScreenEvent.BackgroundDrawnEvent event) {
            ContainerTabs.background(event);
            dev.dryaides.minuit.client.MenuLooks.background(event);
        }

        @SubscribeEvent
        public void onDrawn(GuiScreenEvent.DrawScreenEvent.Post event) {
            dev.dryaides.minuit.client.MenuLooks.drawn(event);
            ContainerTabs.drawn(event);
        }

        @SubscribeEvent
        public void onInit(GuiScreenEvent.InitGuiEvent.Post event) {
            ContainerTabs.initialised(event);
            dev.dryaides.minuit.client.ButtonInk.initialised(event);
        }

        @SubscribeEvent
        public void onDraw(GuiScreenEvent.DrawScreenEvent.Pre event) {
            dev.dryaides.minuit.client.ButtonInk.draw(event);
            dev.dryaides.minuit.client.MenuLooks.draw(event);
        }

        @SubscribeEvent
        public void onMouse(GuiScreenEvent.MouseInputEvent.Pre event) {
            ContainerTabs.mouse(event);
        }

        /** 1.12.2 chat carries no sender id: the name comes from the vanilla line, the player from the world by name. */
        @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
        public void onChat(net.minecraftforge.client.event.ClientChatReceivedEvent event) {
            if (event.getType() != net.minecraft.util.text.ChatType.CHAT) {
                return;
            }
            String line = event.getMessage().getUnformattedText();
            String name = dev.dryaides.minuit.internal.ChatBubbles.senderOf(line);
            Minecraft client = Minecraft.getMinecraft();
            net.minecraft.entity.Entity camera = client.getRenderViewEntity();
            net.minecraft.entity.player.EntityPlayer speaker = name == null || client.world == null
                    ? null : client.world.getPlayerEntityByName(name);
            if (speaker != null && camera != null) {
                dev.dryaides.minuit.internal.ChatBubbles.heard(speaker.getEntityId(), name, line, camera.getDistance(speaker));
            }
        }

        /** Surface tags flat on their faces, after the world. */
        @SubscribeEvent
        public void onWorldLast(net.minecraftforge.client.event.RenderWorldLastEvent event) {
            BubbleLayer.surfaces(event.getPartialTicks());
        }

        /**
         * In the world, a click or a wheel turn on an aimed world tag is the tag's: the game's attack, use or hotbar
         * change does not happen.
         */
        @SubscribeEvent
        public void onWorldMouse(net.minecraftforge.client.event.MouseEvent event) {
            Minecraft client = Minecraft.getMinecraft();
            if (client.currentScreen != null || client.player == null) {
                return;
            }
            boolean took = false;
            if (event.getDwheel() != 0) {
                took = dev.dryaides.minuit.client.WorldTags.scroll(Math.signum(event.getDwheel()));
            } else if (event.isButtonstate() && event.getButton() == 0) {
                took = dev.dryaides.minuit.client.WorldTags.attack();
            } else if (event.isButtonstate() && event.getButton() == 1) {
                took = dev.dryaides.minuit.client.WorldTags.use();
            }
            if (took) {
                event.setCanceled(true);
            }
        }

        /** Under the chat: drawn as the chat's turn begins. */
        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Pre event) {
            if (event.getType() == RenderGameOverlayEvent.ElementType.CHAT) {
                BubbleLayer.render(event.getPartialTicks());
                HudFeed.render(event.getPartialTicks());
            } else if (event.getType() == RenderGameOverlayEvent.ElementType.PLAYER_LIST
                    && MinuitClient.on(Feature.PLAYER_LIST)) {
                GuiPlayerTabOverlay list = Minecraft.getMinecraft().ingameGUI.getTabList();
                if (PlayerListOverlay.drawInPlace(new GuiDraw(), event.getResolution().getScaledWidth(),
                        () -> GamePlayers.tabLines(list, true), () -> GamePlayers.tabLines(list, false))) {
                    event.setCanceled(true);
                }
            }
        }

        @SubscribeEvent
        public void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
            helloDue = true;
        }

        @SubscribeEvent
        public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            helloDue = false;
            Minecraft.getMinecraft().addScheduledTask(ClientForms::left);
        }

        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                GameWorldView.tick();
                dev.dryaides.minuit.port.mc.WholeGamePacks.tick();
                Minecraft minecraft = Minecraft.getMinecraft();
                while (THEME_KEY.isPressed()) {
                    if (minecraft.currentScreen == null) {
                        minecraft.displayGuiScreen(new ThemeScreen(null, ContainerTab.THEME_ID));
                    }
                }
                while (EDIT_HUD_KEY.isPressed()) {
                    if (minecraft.currentScreen == null) {
                        minecraft.displayGuiScreen(new dev.dryaides.minuit.client.HudEditScreen(null));
                    }
                }
            }
            if (event.phase == TickEvent.Phase.END && helloDue && Minecraft.getMinecraft().player != null) {
                helloDue = false;
                sendHello();
            }
        }

        /** A frame starts: the next FOV event is the world pass's, which comes before the hand's. */
        @SubscribeEvent
        public void onFrame(TickEvent.RenderTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                fovSeen = false;
                dev.dryaides.minuit.port.mc.AdvancementToasts.swap();
            }
        }

        @SubscribeEvent
        public void onFov(EntityViewRenderEvent.FOVModifier event) {
            if (!fovSeen) {
                fovSeen = true;
                GameWorldView.renderFov = event.getFOV();
            }
        }
    }
}
