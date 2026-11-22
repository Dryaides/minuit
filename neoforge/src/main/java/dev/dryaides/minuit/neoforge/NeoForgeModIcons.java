package dev.dryaides.minuit.neoforge;

import dev.dryaides.minuit.client.ModIcons;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;

import java.util.Optional;

/** A mod's file and the {@code logoFile} of its {@code neoforge.mods.toml}, for {@link ModIcons}. */
final class NeoForgeModIcons {

    private NeoForgeModIcons() {
    }

    static ModIcons.ModFile file(String modId) {
        Optional<? extends ModContainer> mod = ModList.get().getModContainerById(modId);
        if (!mod.isPresent()) {
            return null;
        }
        IModInfo info = mod.get().getModInfo();
        return ModIcons.ModFile.at(info.getOwningFile().getFile().getFilePath(), info.getLogoFile().orElse(null));
    }
}
