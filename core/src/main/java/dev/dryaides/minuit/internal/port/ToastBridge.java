package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.widget.ToastSpec;

public interface ToastBridge {

    ToastBridge NONE = (modId, spec) -> {
    };

    /** On the client thread: adds {@code spec}, or replaces the text of the one on screen with its key. */
    void show(String modId, ToastSpec spec);
}
