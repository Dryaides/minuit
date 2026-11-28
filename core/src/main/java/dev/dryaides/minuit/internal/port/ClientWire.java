package dev.dryaides.minuit.internal.port;

public interface ClientWire {

    ClientWire NONE = (channel, bytes) -> {
    };

    void send(String channel, byte[] bytes);
}
