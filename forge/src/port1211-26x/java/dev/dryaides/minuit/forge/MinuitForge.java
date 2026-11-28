package dev.dryaides.minuit.forge;

import dev.dryaides.minuit.internal.Bundling;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.internal.game.ServerForms;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.forgespi.language.IModFileInfo;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Forge 1.21.1 and 26.x entry point: the minuit channels ({@link ForgeChannels}), each player's hello and their form input on
 * the server side. The client half is {@link MinuitForgeClient}.
 */
@Mod("minuit")
public final class MinuitForge {

    public MinuitForge(FMLJavaModLoadingContext context) {
        bundling();
        ForgeAsks.read();
        // Present on one side only: a vanilla client or server shows no mismatch in the server list.
        context.registerDisplayTest(IExtensionPoint.DisplayTest.IGNORESERVERONLY, (remote, server) -> true);
        ForgeChannels.listen();
        ForgeMods.onLogout(left -> {
            if (left instanceof ServerPlayer player) {
                ServerForms.left(player);
            }
            Handshakes.left(left.getUUID());
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinuitForgeClient.init(context);
        }
    }

    /** jarJar: a nested mod file sits in a jij file system; its parent's metadata.json lists it. */
    private static void bundling() {
        IModFileInfo self = ForgeMods.fileById("minuit");
        if (self == null || self.getFile().getFilePath().getFileSystem() == FileSystems.getDefault()) {
            return;
        }
        List<IModFileInfo> files = ForgeMods.files();
        List<Path> metadata = new ArrayList<>();
        for (IModFileInfo file : files) {
            metadata.add(file == self ? null : file.getFile().findResource("META-INF/jarjar/metadata.json"));
        }
        int parent = Bundling.jarJarParent(self.getFile().getFileName(), metadata);
        Bundling.found(parent < 0 || files.get(parent).getMods().isEmpty() ? null
                : files.get(parent).getMods().get(0).getDisplayName() + " (" + files.get(parent).getMods().get(0).getModId() + ")");
    }
}
