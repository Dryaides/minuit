package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.internal.FeatureAsks;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;

/**
 * {@code minuit_features = ["theme_tab"]} under {@code [modproperties.<modid>]} in each mod's mods.toml. Same API from
 * 1.16.5 (whose list holds ModInfo, an IModInfo) to 1.21.1; 26.x made ModList static.
 */
final class ForgeAsks {

    private ForgeAsks() {
    }

    private static String version(String modId) {
        return ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getVersion().toString()).orElse(null);
    }

    /** logoFile from mods.toml; read by name, as IModInfo only declares it from 1.17 (ModInfo has it on 1.16.5). */
    private static String logoFile(IModInfo mod) {
        try {
            Object logo = mod.getClass().getMethod("getLogoFile").invoke(mod);
            return logo instanceof java.util.Optional ? (String) ((java.util.Optional<?>) logo).orElse(null) : null;
        } catch (ReflectiveOperationException | ClassCastException e) {
            return null;
        }
    }

    static void read() {
        dev.dryaides.minuit.internal.GameFacts.record(version("minecraft"), "Forge " + version("forge"));
        for (IModInfo mod : ModList.get().getMods()) {
            Object value = mod.getModProperties().get(FeatureAsks.METADATA_KEY);
            if (value != null) {
                FeatureAsks.name(mod.getModId(), mod.getDisplayName());
                FeatureAsks.fromMetadata(mod.getModId(), value);
                dev.dryaides.minuit.internal.ModIcons.reader(mod.getModId(), dev.dryaides.minuit.internal.ModIcons.inArchive(
                        ModList.get().getModFileById(mod.getModId()).getFile().getFilePath(), logoFile(mod)));
            }
        }
    }
}
