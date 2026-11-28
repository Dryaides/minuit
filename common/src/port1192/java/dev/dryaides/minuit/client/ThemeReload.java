package dev.dryaides.minuit.client;

import java.util.concurrent.ConcurrentHashMap;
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
import java.util.Map;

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
        Map<ResourceLocation, Resource> found = manager.listResources(ThemeFiles.ROOT, id -> id.getPath().endsWith(".json"));
        List<ThemeFiles.Entry> entries = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Resource> e : found.entrySet()) {
            String source = e.getKey() + " (" + e.getValue().sourcePackId() + ")";
            String path = e.getKey().getPath().substring(ThemeFiles.ROOT.length() + 1);
            try (InputStream in = e.getValue().open()) {
                entries.add(new ThemeFiles.Entry(source, e.getKey().getNamespace(), path,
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
        return Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open();
    }

    /** The bytes of {@code id} in the topmost pack other than {@code skip}, or null when no other pack holds it. */
    public static byte[] under(ResourceManager manager, ResourceLocation id, String skip) {
        List<Resource> stack = manager.getResourceStack(id);
        for (int i = stack.size() - 1; i >= 0; i--) {
            Resource r = stack.get(i);
            if (skip.equals(r.sourcePackId())) {
                continue;
            }
            try (InputStream in = r.open()) {
                return in.readAllBytes();
            } catch (IOException e) {
                return null;
            }
        }
        return null;
    }

    /** Whether the loaded packs hold {@code texture}, looked up once per texture between two reloads. */
    public static boolean hasTexture(String texture) {
        return TEXTURES.computeIfAbsent(texture, ThemeReload::lookUp);
    }

    private static boolean lookUp(String texture) {
        try {
            return Minecraft.getInstance().getResourceManager().getResource(GameIds.id(texture)).isPresent();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
