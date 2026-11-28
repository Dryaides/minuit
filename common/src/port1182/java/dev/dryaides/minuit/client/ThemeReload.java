package dev.dryaides.minuit.client;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import dev.dryaides.minuit.port.mc.GameIds;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.internal.ThemeFiles;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the theme files of every mod and resource pack on each resource reload and hands the
 * entries to {@link ThemeFiles#reload}. The loader entry points register it as a client reload listener.
 */
@Internal
public final class ThemeReload implements ResourceManagerReloadListener {

    /** The listener's id, {@code minuit:themes}. */
    public static final String ID = "themes";

    private static final Logger LOG = LoggerFactory.getLogger("minuit");

    private static final Map<String, Boolean> TEXTURES = new ConcurrentHashMap<>();

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        TEXTURES.clear();
        HostState.feed(Minecraft.getInstance().getLanguageManager().getSelected().getCode(), () -> Minecraft.getInstance().isPaused());
        List<ThemeFiles.Entry> entries = new ArrayList<>();
        for (ResourceLocation id : manager.listResources(ThemeFiles.ROOT, path -> path.endsWith(".json"))) {
            String path = id.getPath().substring(ThemeFiles.ROOT.length() + 1);
            String source = id.toString();
            try (Resource resource = manager.getResource(id); InputStream in = resource.getInputStream()) {
                source = id + " (" + resource.getSourceName() + ")";
                entries.add(new ThemeFiles.Entry(source, id.getNamespace(), path,
                        new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            } catch (IOException ex) {
                LOG.warn("minuit theme file {} skipped: {}", source, ex.getMessage());
            }
        }
        LOG.info(ThemeFiles.reload(entries, LOG::warn));
        WholeGame.reloaded(manager);
        dev.dryaides.minuit.internal.MenuLook.checkContrast(t -> open(GameIds.id(t)), LOG::warn);
    }

    /** A file of the loaded resource packs, for the image families' sprites. */
    public static InputStream open(ResourceLocation id) throws IOException {
        return Minecraft.getInstance().getResourceManager().getResource(id).getInputStream();
    }

    /** The bytes of {@code id} in the topmost pack other than {@code skip}, or null when no other pack holds it. */
    public static byte[] under(ResourceManager manager, ResourceLocation id, String skip) {
        List<Resource> stack;
        try {
            stack = manager.getResources(id);
        } catch (IOException e) {
            return null;
        }
        byte[] out = null;
        try {
            for (int i = stack.size() - 1; i >= 0 && out == null; i--) {
                Resource r = stack.get(i);
                if (!skip.equals(r.getSourceName())) {
                    out = r.getInputStream().readAllBytes();
                }
            }
        } catch (IOException e) {
            out = null;
        } finally {
            for (Resource r : stack) {
                try {
                    r.close();
                } catch (IOException ignored) {
                }
            }
        }
        return out;
    }

    /** Whether the loaded packs hold {@code texture}, looked up once per texture between two reloads. */
    public static boolean hasTexture(String texture) {
        return TEXTURES.computeIfAbsent(texture, ThemeReload::lookUp);
    }

    private static boolean lookUp(String texture) {
        try {
            return Minecraft.getInstance().getResourceManager().hasResource(GameIds.id(texture));
        } catch (RuntimeException e) {
            return false;
        }
    }
}
