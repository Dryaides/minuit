package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.dryaides.minuit.client.ThemeReload;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.FolderPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Consumer;

/**
 * The whole-game pack's port on 1.16.5 to 1.19.2 ({@link WholeGame}): offers the folder to the client pack list,
 * required and on top, reads the game's textures from the packs under it, reloads. The folder pack answers to
 * {@link WholeGame#PACK_ID} so the stack read can step over it.
 */
public final class WholeGamePacks implements RepositorySource, WholeGame.Port {

    private WholeGamePacks() {
    }

    /** At client start, after {@code Bridges.install}. */
    public static void install() {
        WholeGamePacks port = new WholeGamePacks();
        WholeGame.install(port, port);
    }

    @Override
    public void loadPacks(Consumer<Pack> onLoad, Pack.PackConstructor constructor) {
        String key = WholeGame.offer();
        if (key == null) {
            return;
        }
        Pack pack = Pack.create(WholeGame.PACK_ID, true, () -> new FolderPackResources(WholeGame.dir().toFile()) {
            @Override
            public String getName() {
                return WholeGame.PACK_ID;
            }
        }, constructor, Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack != null) {
            WholeGame.offered(key);
            onLoad.accept(pack);
        }
    }

    @Override
    public Object resources() {
        return Minecraft.getInstance().getResourceManager();
    }

    @Override
    public ImageSource.Pixels below(Object resources, String path) {
        byte[] png = ThemeReload.under((ResourceManager) resources, GameIds.of("minecraft", "textures/" + path),
                WholeGame.PACK_ID);
        if (png == null) {
            return null;
        }
        try (InputStream in = new ByteArrayInputStream(png); NativeImage img = NativeImage.read(NativeImage.Format.RGBA, in)) {
            int w = img.getWidth();
            int h = img.getHeight();
            int[] argb = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = img.getPixelRGBA(x, y);
                    argb[y * w + x] = c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16;
                }
            }
            return new ImageSource.Pixels(w, h, argb);
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public void reload() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(mc::reloadResourcePacks);
    }
}
