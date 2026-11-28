package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.RepositorySource;

import java.util.function.Consumer;

/**
 * The client pack list's source for the whole-game pack, added when the game builds the list, before minuit's client
 * start: it asks the version's source ({@link WholeGame#source}) at each scan, and offers nothing where there is none.
 */
public final class WholeGameSource implements RepositorySource {

    @Override
    public void loadPacks(Consumer<Pack> onLoad, Pack.PackConstructor constructor) {
        Object port = WholeGame.source();
        if (port instanceof RepositorySource) {
            ((RepositorySource) port).loadPacks(onLoad, constructor);
        }
    }
}
