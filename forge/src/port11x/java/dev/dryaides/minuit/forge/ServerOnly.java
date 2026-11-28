package dev.dryaides.minuit.forge;

import net.minecraftforge.network.NetworkConstants;

/** The display test value that marks the mod as optional on the other side; Forge moved it in 1.20.1. */
final class ServerOnly {
    static final String DISPLAY_VERSION = NetworkConstants.IGNORESERVERONLY;

    private ServerOnly() {
    }
}
