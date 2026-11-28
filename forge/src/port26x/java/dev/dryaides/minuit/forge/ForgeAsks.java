package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.internal.FeatureAsks;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;

/**
 * {@code minuit_features = ["theme_tab"]} under {@code [modproperties.<modid>]} in each mod's mods.toml.
 */
final class ForgeAsks {

    private ForgeAsks() {
    }

    private static String version(String modId) {
        return ModList.getModContainerById(modId).map(c -> c.getModInfo().getVersion().toString()).orElse(null);
    }

    static void read() {
        dev.dryaides.minuit.internal.GameFacts.record(version("minecraft"), "Forge " + version("forge"));
        for (IModInfo mod : ModList.getMods()) {
            Object value = mod.getModProperties().get(FeatureAsks.METADATA_KEY);
            if (value != null) {
                FeatureAsks.name(mod.getModId(), mod.getDisplayName());
                FeatureAsks.fromMetadata(mod.getModId(), value);
                dev.dryaides.minuit.internal.ModIcons.reader(mod.getModId(), dev.dryaides.minuit.internal.ModIcons.inArchive(
                        ModList.getModFileById(mod.getModId()).getFile().getFilePath(), mod.getLogoFile().orElse(null)));
            }
        }
    }
}
