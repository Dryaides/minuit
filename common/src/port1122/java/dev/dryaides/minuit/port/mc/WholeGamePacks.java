package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.FolderResourcePack;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import org.apache.commons.io.IOUtils;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

/**
 * The whole-game pack's port on 1.12.2 ({@link WholeGame}). The game has no pack source to hook: the folder goes in
 * as the last selected resource pack, so it sits on top, put back or taken out before each reload minuit asks for.
 * The player sees it in the pack screen and may take it out there until the next reload.
 */
public final class WholeGamePacks implements WholeGame.Port {

    private static volatile boolean due;

    private WholeGamePacks() {
    }

    /** At client start, from {@code Bridges.install}. */
    public static void install() {
        WholeGamePacks port = new WholeGamePacks();
        WholeGame.install(port, port);
    }

    /** Brings the selected packs to the switch: the pack on top when {@link WholeGame#offer} gives a look, else none. */
    private static void sync() {
        ResourcePackRepository repo = Minecraft.getMinecraft().getResourcePackRepository();
        List<ResourcePackRepository.Entry> list = new ArrayList<>();
        for (ResourcePackRepository.Entry e : repo.getRepositoryEntries()) {
            if (!WholeGame.PACK_ID.equals(e.getResourcePackName())) {
                list.add(e);
            }
        }
        String key = WholeGame.offer();
        if (key != null) {
            ResourcePackRepository.Entry entry = entry(repo);
            if (entry != null) {
                WholeGame.offered(key);
                list.add(entry);
            }
        }
        repo.setRepositories(list);
    }

    /** An entry for the folder; its constructor is private, and constructors keep no name to obfuscate. */
    private static ResourcePackRepository.Entry entry(ResourcePackRepository repo) {
        IResourcePack pack = new FolderResourcePack(WholeGame.dir().toFile()) {
            @Override
            public String getPackName() {
                return WholeGame.PACK_ID;
            }
        };
        try {
            Constructor<ResourcePackRepository.Entry> make = ResourcePackRepository.Entry.class
                    .getDeclaredConstructor(ResourcePackRepository.class, IResourcePack.class);
            make.setAccessible(true);
            ResourcePackRepository.Entry entry = make.newInstance(repo, pack);
            entry.updateResourcePack();
            return entry;
        } catch (ReflectiveOperationException | IOException e) {
            return null;
        }
    }

    @Override
    public Object resources() {
        return Minecraft.getMinecraft().getResourceManager();
    }

    @Override
    public ImageSource.Pixels below(Object resources, String path) {
        List<IResource> stack;
        try {
            stack = ((IResourceManager) resources).getAllResources(GameIds.of("minecraft", "textures/" + path));
        } catch (IOException | RuntimeException e) {
            return null;
        }
        try {
            for (int i = stack.size() - 1; i >= 0; i--) {
                IResource r = stack.get(i);
                if (WholeGame.PACK_ID.equals(r.getResourcePackName())) {
                    continue;
                }
                BufferedImage img = TextureUtil.readBufferedImage(r.getInputStream());
                int w = img.getWidth();
                int h = img.getHeight();
                int[] argb = img.getRGB(0, 0, w, h, null, 0, w);
                return new ImageSource.Pixels(w, h, argb);
            }
            return null;
        } catch (IOException | RuntimeException e) {
            return null;
        } finally {
            for (IResource r : stack) {
                IOUtils.closeQuietly(r);
            }
        }
    }

    /** Asked from the reload listener too, so the reload waits for the next client tick ({@link #tick}). */
    @Override
    public void reload() {
        due = true;
    }

    /** On each client tick end: runs the reload asked since the last tick. */
    public static void tick() {
        if (due) {
            due = false;
            sync();
            Minecraft.getMinecraft().refreshResources();
        }
    }
}
