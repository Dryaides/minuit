package dev.dryaides.minuit.neoforge;

import dev.dryaides.minuit.internal.FeatureAsks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;

/** {@code minuit_features = ["theme_tab"]} under {@code [modproperties.<modid>]} in each mod's neoforge.mods.toml. */
final class NeoForgeAsks {

    private NeoForgeAsks() {
    }

    private static String version(String modId) {
        return ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getVersion().toString()).orElse(null);
    }

    static void read() {
        dev.dryaides.minuit.internal.GameFacts.record(version("minecraft"), "NeoForge " + version("neoforge"));
        for (IModInfo mod : ModList.get().getMods()) {
            Object value = mod.getModProperties().get(FeatureAsks.METADATA_KEY);
            if (value != null) {
                FeatureAsks.name(mod.getModId(), mod.getDisplayName());
                FeatureAsks.fromMetadata(mod.getModId(), value);
                dev.dryaides.minuit.internal.ModIcons.reader(mod.getModId(), dev.dryaides.minuit.internal.ModIcons.inArchive(
                        mod.getOwningFile().getFile().getFilePath(), mod.getLogoFile().orElse(null)));
            }
        }
    }
}
