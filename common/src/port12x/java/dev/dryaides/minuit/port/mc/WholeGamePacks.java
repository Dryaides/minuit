package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.function.Consumer;

/**
 * The whole-game pack's port on 1.20.1 and 1.21.1 ({@link WholeGame}): offers the folder to the client pack list, required and
 * on top, reads the game's container textures from the packs under it, reloads.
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
    public void loadPacks(Consumer<Pack> onLoad) {
        String key = WholeGame.offer();
        if (key == null) {
            return;
        }
        Pack pack = WholeGamePack.create(WholeGame.dir());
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
        List<Resource> stack = ((ResourceManager) resources)
                .getResourceStack(GameIds.of("minecraft", "textures/" + path));
        for (int i = stack.size() - 1; i >= 0; i--) {
            Resource r = stack.get(i);
            if (WholeGame.PACK_ID.equals(r.sourcePackId())) {
                continue;
            }
            try (InputStream in = r.open(); NativeImage img = NativeImage.read(NativeImage.Format.RGBA, in)) {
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
        return null;
    }

    @Override
    public void reload() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(mc::reloadResourcePacks);
    }
}
