package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

import java.nio.file.Path;

/** The whole-game pack's entry in the client pack list on 1.20.4: required, on top, read from {@code dir}. */
final class WholeGamePack {

    private WholeGamePack() {
    }

    static Pack create(Path dir) {
        return Pack.readMetaAndCreate(WholeGame.PACK_ID, Component.translatableWithFallback("minuit.picker.whole_game", "Theme the whole game"), true,
                new PathPackResources.PathResourcesSupplier(dir, true), PackType.CLIENT_RESOURCES, Pack.Position.TOP,
                PackSource.BUILT_IN);
    }
}
