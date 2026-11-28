package dev.dryaides.minuit.fabric;

import dev.dryaides.minuit.internal.FeatureAsks;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;

import java.util.ArrayList;
import java.util.List;

/**
 * What minuit reads from the mod list at init: the mod that bundles it ({@link FabricBundling}), and the features each
 * mod asks for with {@code "custom": {"minuit_features": ["theme_tab"]}} in its fabric.mod.json. Same API on every version.
 */
final class FabricMods {

    private FabricMods() {
    }

    static void read() {
        FabricBundling.check();
        dev.dryaides.minuit.client.ModIcons.source(FabricModIcons::file);
        dev.dryaides.minuit.internal.GameFacts.record(version("minecraft"), "Fabric Loader " + version("fabricloader"));
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            CustomValue value = mod.getMetadata().getCustomValue(FeatureAsks.METADATA_KEY);
            if (value != null) {
                FeatureAsks.name(mod.getMetadata().getId(), mod.getMetadata().getName());
                FeatureAsks.fromMetadata(mod.getMetadata().getId(), plain(value));
                mod.getMetadata().getIconPath(64).ifPresent(icon -> dev.dryaides.minuit.internal.ModIcons.reader(
                        mod.getMetadata().getId(), () -> mod.findPath(icon)
                                .map(path -> {
                                    try {
                                        return java.nio.file.Files.readAllBytes(path);
                                    } catch (java.io.IOException e) {
                                        return null;
                                    }
                                }).orElse(null)));
            }
        }
    }

    private static String version(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse(null);
    }

    private static Object plain(CustomValue value) {
        if (value.getType() == CustomValue.CvType.ARRAY) {
            List<String> names = new ArrayList<>();
            for (CustomValue v : value.getAsArray()) {
                if (v.getType() == CustomValue.CvType.STRING) {
                    names.add(v.getAsString());
                }
            }
            return names;
        }
        return value.getType() == CustomValue.CvType.STRING ? value.getAsString() : null;
    }
}
