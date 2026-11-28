package dev.dryaides.minuit.neoforge;

import dev.dryaides.minuit.internal.Bundling;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** NeoForge 20.4 jarJar: FML 2 keeps no parent link, so the parent is the mod file whose metadata.json lists this jar. */
final class NeoForgeBundling {

    private NeoForgeBundling() {
    }

    static void check() {
        IModFileInfo self = ModList.get().getModFileById("minuit");
        if (self == null || self.getFile().getFilePath().getFileSystem() == FileSystems.getDefault()) {
            return;
        }
        List<IModFileInfo> files = ModList.get().getModFiles();
        List<Path> metadata = new ArrayList<>();
        for (IModFileInfo file : files) {
            metadata.add(file == self ? null : file.getFile().findResource("META-INF/jarjar/metadata.json"));
        }
        int parent = Bundling.jarJarParent(self.getFile().getFileName(), metadata);
        Bundling.found(parent < 0 || files.get(parent).getMods().isEmpty() ? null
                : files.get(parent).getMods().get(0).getDisplayName() + " (" + files.get(parent).getMods().get(0).getModId() + ")");
    }
}
