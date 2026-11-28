package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.draw.AsyncImage;

import java.util.UUID;

public interface SkinBridge {

    SkinBridge NONE = (target, id, name) -> {
    };

    void fill(AsyncImage target, UUID id, String name);
}
