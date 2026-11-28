package dev.dryaides.minuit.neoforge;

import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.internal.game.ServerForms;
import dev.dryaides.minuit.port.mc.WirePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.registration.IPayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NeoForge 20.4 entry point: the minuit channels, all optional so a vanilla client or server
 * still connects, each player's hello and their form input on the server side. 20.4 has no client-only
 * {@code @Mod}, so the client half ({@link MinuitNeoForgeClient}) starts from here.
 */
@Mod("minuit")
public final class MinuitNeoForge {

    private static final Logger LOG = LoggerFactory.getLogger("minuit");

    public MinuitNeoForge(IEventBus modBus) {
        NeoForgeBundling.check();
        NeoForgeAsks.read();
        modBus.addListener(RegisterPayloadHandlerEvent.class, MinuitNeoForge::register);
        ServerForms.sender((player, bytes) -> PacketDistributor.PLAYER.with(player).send(new WirePayload(WirePayload.SCREEN, bytes)));
        ServerForms.hudSender((player, bytes) -> PacketDistributor.PLAYER.with(player).send(new WirePayload(WirePayload.HUD, bytes)));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerForms.left(player);
            }
            Handshakes.left(event.getEntity().getUUID());
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinuitNeoForgeClient.init(modBus);
        }
    }

    private static void register(RegisterPayloadHandlerEvent event) {
        IPayloadRegistrar registrar = event.registrar("minuit").versioned("1").optional();
        registrar.play(WirePayload.HELLO, WirePayload.reader(WirePayload.HELLO), handlers -> handlers
                .server((payload, context) -> context.workHandler().execute(() -> context.player().ifPresent(player -> {
                    Handshakes.received(player.getUUID(), payload.bytes(), LOG::warn);
                    ServerForms.hello((ServerPlayer) player);
                })))
                .client((payload, context) -> context.replyHandler().send(new WirePayload(WirePayload.HELLO, Handshakes.clientHello()))));
        registrar.play(WirePayload.SCREEN, WirePayload.reader(WirePayload.SCREEN), handlers -> handlers
                .client((payload, context) -> context.workHandler().execute(() -> ClientForms.screen(payload.bytes()))));
        registrar.play(WirePayload.HUD, WirePayload.reader(WirePayload.HUD), handlers -> handlers
                .client((payload, context) -> context.workHandler().execute(() -> ClientForms.hud(payload.bytes()))));
        registrar.play(WirePayload.INPUT, WirePayload.reader(WirePayload.INPUT), handlers -> handlers
                .server((payload, context) -> context.workHandler().execute(() -> context.player().ifPresent(
                        player -> ServerForms.input((ServerPlayer) player, payload.bytes())))));
    }
}
