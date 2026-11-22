package dev.dryaides.minuit.fabric;

import dev.dryaides.minuit.client.ModIcons;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** A mod's file and the {@code icon} of its {@code fabric.mod.json}, for {@link ModIcons}. */
final class FabricModIcons {

    private FabricModIcons() {
    }

    static ModIcons.ModFile file(String modId) {
        Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer(modId);
        if (!mod.isPresent()) {
            return null;
        }
        ModContainer container = mod.get();
        String declared = container.getMetadata().getIconPath(64).orElse(null);
        return new ModIcons.ModFile() {
            @Override
            public String declared() {
                return declared;
            }

            @Override
            public byte[] open(String path) {
                // findPath looks in this mod's own roots only, not in a jar that nests it
                Optional<Path> file = container.findPath(path);
                if (!file.isPresent() || !Files.isRegularFile(file.get())) {
                    return null;
                }
                try (InputStream in = Files.newInputStream(file.get())) {
                    return ModIcons.bytes(in);
                } catch (Exception e) {
                    return null;
                }
            }
        };
    }
}
