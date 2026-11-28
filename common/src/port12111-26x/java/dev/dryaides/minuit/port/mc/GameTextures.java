package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.port.TextureBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** PNG bytes to a game texture, for {@link dev.dryaides.minuit.client.AsyncImages}. */
public final class GameTextures implements TextureBridge, ImageSource {

    private final Set<Identifier> baked = new HashSet<>();

    /**
     * Baked images freed at the next client tick, never at once: 26.x draws the GUI after extracting it, so a texture
     * closed during extraction may still be in a queued draw of the same frame. The tick runs between frames.
     */
    private static final List<Identifier> CLOSING = new ArrayList<>();

    /** Uploads on the render thread. */
    @Override
    public void upload(AsyncImage target, String key, byte[] png) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            try (NativeImage read = NativeImage.read(png)) {
                // The texture closes what it holds, so it gets a copy the read buffer does not share.
                NativeImage owned = new NativeImage(read.getWidth(), read.getHeight(), false);
                owned.copyFrom(read);
                Identifier id = Identifier.fromNamespaceAndPath("minuit", "dynamic/" + key);
                mc.getTextureManager().release(id);
                mc.getTextureManager().register(id, new DynamicTexture(() -> "minuit_image", owned));
                target.ready(id.toString(), owned.getWidth(), owned.getHeight());
            } catch (Exception e) {
                target.failed();
            }
        });
    }

    @Override
    public void release(String texture) {
        Identifier id = GameIds.id(texture);
        if (id != null) {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> mc.getTextureManager().release(id));
        }
    }

    /** A PNG of the loaded resource packs, on the render thread. */
    @Override
    public Pixels read(String id) {
        Identifier rl = GameIds.id(id);
        if (rl == null) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        var found = mc.getResourceManager().getResource(rl);
        if (found.isEmpty()) {
            return null;
        }
        try (InputStream in = found.get().open()) {
            return decode(in);
        } catch (Exception e) {
            return null;
        }
    }

    /** A PNG stream read to ARGB pixels; the studio's family creator opens a pack's sprites with it. */
    public static Pixels decode(InputStream in) throws java.io.IOException {
        try (NativeImage img = NativeImage.read(in)) {
            int[] argb = new int[img.getWidth() * img.getHeight()];
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    argb[y * img.getWidth() + x] = img.getPixel(x, y);
                }
            }
            return new Pixels(img.getWidth(), img.getHeight(), argb);
        }
    }

    /** Called while drawing, so on the render thread: the texture exists before the blit that follows. */
    @Override
    public String bake(String key, Pixels image) {
        Minecraft mc = Minecraft.getInstance();
        Identifier id = Identifier.fromNamespaceAndPath("minuit", "baked/" + key);
        CLOSING.remove(id);
        mc.getTextureManager().release(id);
        NativeImage img = new NativeImage(image.w(), image.h(), false);
        for (int y = 0; y < image.h(); y++) {
            for (int x = 0; x < image.w(); x++) {
                img.setPixel(x, y, image.argb()[y * image.w() + x]);
            }
        }
        mc.getTextureManager().register(id, new DynamicTexture(() -> "minuit_baked", img));
        this.baked.add(id);
        return id.toString();
    }

    /** On the render thread, while drawing. */
    @Override
    public void drop(String texture) {
        Identifier id = GameIds.id(texture);
        if (id != null && this.baked.remove(id)) {
            CLOSING.add(id);
        }
    }

    /** Runs in the reload listener, on the render thread, after the fresh families replaced the ones these served. */
    @Override
    public void reload() {
        CLOSING.addAll(this.baked);
        this.baked.clear();
    }

    /** End of a client tick, on the render thread: frees what {@link #drop} and {@link #reload} let go. */
    public static void closeDropped() {
        if (CLOSING.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        for (Identifier id : CLOSING) {
            mc.getTextureManager().release(id);
        }
        CLOSING.clear();
    }
}
