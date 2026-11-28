package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.wire.Channels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The body of a message on one of the minuit channels, kept as raw bytes: the protocol module
 * decodes them, so this side holds no format. 1.20.4 payloads write themselves and name their channel.
 */
public record WirePayload(ResourceLocation id, byte[] bytes) implements CustomPacketPayload {

    public static final ResourceLocation HELLO = id(Channels.HELLO);
    public static final ResourceLocation SCREEN = id(Channels.SCREEN);
    public static final ResourceLocation INPUT = id(Channels.INPUT);
    public static final ResourceLocation HUD = id(Channels.HUD);

    /** The payload of {@code bytes} on {@code channel}, one of {@code Channels}' paths. */
    public static WirePayload of(String channel, byte[] bytes) {
        ResourceLocation id = switch (channel) {
            case Channels.HELLO -> HELLO;
            case Channels.SCREEN -> SCREEN;
            case Channels.INPUT -> INPUT;
            default -> throw new IllegalArgumentException("not a minuit channel: " + channel);
        };
        return new WirePayload(id, bytes);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(Channels.NAMESPACE, path);
    }

    /** The reader of one channel: the whole buffer is the message. */
    public static FriendlyByteBuf.Reader<WirePayload> reader(ResourceLocation channel) {
        return buf -> {
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return new WirePayload(channel, bytes);
        };
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeBytes(this.bytes);
    }
}
