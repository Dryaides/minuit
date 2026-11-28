package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

import java.nio.file.Path;
import java.util.Optional;

/** The whole-game pack's entry in the client pack list on 1.21.1: required, on top, read from {@code dir}. */
final class WholeGamePack {

    private WholeGamePack() {
    }

    static Pack create(Path dir) {
        PackLocationInfo info = new PackLocationInfo(WholeGame.PACK_ID, Component.translatableWithFallback("minuit.picker.whole_game", "Theme the whole game"), PackSource.BUILT_IN,
                Optional.empty());
        return Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(dir),
                PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));
    }
}
