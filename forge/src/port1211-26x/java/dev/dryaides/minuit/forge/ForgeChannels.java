package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.internal.formui.ClientForms;
import dev.dryaides.minuit.internal.game.ServerForms;
import dev.dryaides.minuit.port.mc.WirePayload;
import dev.dryaides.minuit.wire.Channels;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.EventNetworkChannel;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The three minuit channels as raw event channels on Forge 1.21.1 and 26.x, all optional so a vanilla client or
 * server still connects. The whole payload is the message, as on the other loaders.
 */
final class ForgeChannels {

    private static final Logger LOG = LoggerFactory.getLogger("minuit");

    static final EventNetworkChannel HELLO = channel(WirePayload.HELLO);
    static final EventNetworkChannel SCREEN = channel(WirePayload.SCREEN);
    static final EventNetworkChannel HUD = channel(WirePayload.HUD);
    static final EventNetworkChannel INPUT = channel(WirePayload.INPUT);

    private ForgeChannels() {
    }

    private static EventNetworkChannel channel(CustomPacketPayload.Type<WirePayload> type) {
        return ChannelBuilder.named(type.id()).networkProtocolVersion(1).optional().eventNetworkChannel();
    }

    static void listen() {
        HELLO.addListener(ForgeChannels::hello);
        SCREEN.addListener(ForgeChannels::screen);
        HUD.addListener(ForgeChannels::hud);
        INPUT.addListener(ForgeChannels::input);
        ServerForms.sender((player, bytes) -> SCREEN.send(buf(bytes), PacketDistributor.PLAYER.with(player)));
        ServerForms.hudSender((player, bytes) -> HUD.send(buf(bytes), PacketDistributor.PLAYER.with(player)));
    }

    /** Client side: one of {@link Channels}' paths to the server. */
    static void toServer(String channel, byte[] bytes) {
        EventNetworkChannel target = switch (channel) {
            case Channels.HELLO -> HELLO;
            case Channels.INPUT -> INPUT;
            default -> throw new IllegalArgumentException("not a serverbound minuit channel: " + channel);
        };
        target.send(buf(bytes), PacketDistributor.SERVER.noArg());
    }

    static void sendHello() {
        toServer(Channels.HELLO, Handshakes.clientHello());
    }

    private static FriendlyByteBuf buf(byte[] bytes) {
        return new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes));
    }

    private static byte[] read(CustomPayloadEvent event) {
        FriendlyByteBuf buf = event.getPayload();
        byte[] bytes = new byte[buf == null ? 0 : buf.readableBytes()];
        if (buf != null) {
            buf.readBytes(bytes);
        }
        return bytes;
    }

    private static void hello(CustomPayloadEvent event) {
        CustomPayloadEvent.Context context = event.getSource();
        ServerPlayer player = context.getSender();
        if (player != null) {
            byte[] bytes = read(event);
            context.enqueueWork(() -> {
                Handshakes.received(player.getUUID(), bytes, LOG::warn);
                ServerForms.hello(player);
            });
        } else {
            context.enqueueWork(ForgeChannels::sendHello);
        }
        context.setPacketHandled(true);
    }

    private static void screen(CustomPayloadEvent event) {
        CustomPayloadEvent.Context context = event.getSource();
        if (context.getSender() == null) {
            byte[] bytes = read(event);
            context.enqueueWork(() -> ClientForms.screen(bytes));
            context.setPacketHandled(true);
        }
    }

    private static void hud(CustomPayloadEvent event) {
        CustomPayloadEvent.Context context = event.getSource();
        if (context.getSender() == null) {
            byte[] bytes = read(event);
            context.enqueueWork(() -> ClientForms.hud(bytes));
            context.setPacketHandled(true);
        }
    }

    private static void input(CustomPayloadEvent event) {
        CustomPayloadEvent.Context context = event.getSource();
        ServerPlayer player = context.getSender();
        if (player != null) {
            byte[] bytes = read(event);
            context.enqueueWork(() -> ServerForms.input(player, bytes));
            context.setPacketHandled(true);
        }
    }
}
