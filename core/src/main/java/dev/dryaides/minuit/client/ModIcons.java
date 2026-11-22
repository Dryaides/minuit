package dev.dryaides.minuit.client;

import dev.dryaides.minuit.AsyncImage;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.IconArt;
import dev.dryaides.minuit.Picture;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The icon each mod's jar declares (Fabric's {@code icon}, Forge and NeoForge's {@code logoFile}), as a texture
 * uploaded once per game session and kept: reopening a screen draws the same one. The loader's client entry plugs in
 * {@link #source}; without one, or for a mod that declares none, there is no icon. Client only; not API.
 */
public final class ModIcons {

    /** A declared icon is skipped past this size: a logo, not a photo album. */
    private static final int MOST_BYTES = 4 << 20;

    private static volatile Function<String, ModFile> source = id -> null;
    private static final Map<String, AsyncImage> LOADED = new HashMap<>();

    private ModIcons() {
    }

    /**
     * A mod's own file as its loader sees it: the icon its metadata declares, or null, and a way to read a path in
     * that file only (never a jar it sits in or ships).
     */
    public interface ModFile {
        String declared();

        /** The bytes at {@code path} in the mod's file, or null. */
        byte[] open(String path);

        /** A mod whose file is the jar or folder at {@code root}. */
        static ModFile at(Path root, String declared) {
            return new ModFile() {
                @Override
                public String declared() {
                    return declared;
                }

                @Override
                public byte[] open(String path) {
                    return read(root, path);
                }
            };
        }
    }

    /** The loader's lookup: a mod id to its {@link ModFile}, or null for a mod not loaded. */
    public static void source(Function<String, ModFile> files) {
        source = files == null ? id -> null : files;
    }

    /**
     * The icon's bytes: the declared one, else the first of the names mods use without declaring them. Only the mod's
     * own file is read.
     */
    static byte[] find(String modId, ModFile file) {
        if (file == null) {
            return null;
        }
        String declared = file.declared();
        if (declared != null && !declared.trim().isEmpty()) {
            byte[] png = file.open(declared);
            if (png != null) {
                return png;
            }
        }
        String[] usual = {"icon.png", "logo.png", modId + ".png", modId + "_logo.png", modId + "_icon.png",
                "pack.png", "assets/" + modId + "/icon.png", "assets/" + modId + "/logo.png"};
        for (String name : usual) {
            byte[] png = file.open(name);
            if (png != null) {
                return png;
            }
        }
        return null;
    }

    /**
     * {@code modId}'s icon fitted in a square {@code size} wide, or null when it declares none or it cannot be read.
     * Until the upload lands, and if it fails, the icon is 0 wide, so a row keeps no gap for it.
     */
    public static IconArt square(String modId, int size) {
        return fitted(modId, size, size);
    }

    /** {@code modId}'s icon fitted in {@code width} x {@code height}, keeping its aspect; see {@link #square}. */
    public static IconArt fitted(String modId, int width, int height) {
        AsyncImage image = image(modId);
        return image == null ? null : new Fitted(image, width, height);
    }

    private static AsyncImage image(String modId) {
        if (modId == null || modId.isEmpty()) {
            return null;
        }
        synchronized (LOADED) {
            if (LOADED.containsKey(modId)) {
                return LOADED.get(modId);
            }
            byte[] png;
            try {
                png = find(modId, source.apply(modId));
            } catch (RuntimeException | LinkageError e) {
                png = null;
            }
            AsyncImage image = null;
            if (png != null && png.length > 0) {
                image = AsyncImage.pending();
                AsyncImages.fill(image, "modicon/" + modId, png);
            }
            LOADED.put(modId, image);
            return image;
        }
    }

    /**
     * The bytes of {@code entry} in a mod's files at {@code root}: a jar, or a folder in a development run. A leading
     * slash (1.12.2's {@code mcmod.info} writes one) is ignored. Null when absent, too big or unreadable.
     */
    public static byte[] read(Path root, String entry) {
        if (root == null || entry == null || entry.trim().isEmpty()) {
            return null;
        }
        String name = entry.trim();
        while (name.startsWith("/")) {
            name = name.substring(1);
        }
        try {
            if (Files.isDirectory(root)) {
                Path file = root.resolve(name);
                return Files.isRegularFile(file) && Files.size(file) <= MOST_BYTES ? Files.readAllBytes(file) : null;
            }
            if (!Files.isRegularFile(root)) {
                return null;
            }
            try (ZipFile zip = new ZipFile(root.toFile())) {
                ZipEntry found = zip.getEntry(name);
                if (found == null || found.isDirectory() || found.getSize() > MOST_BYTES) {
                    return null;
                }
                try (InputStream in = zip.getInputStream(found)) {
                    return bytes(in);
                }
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** The bytes of {@code in}, closed by the caller; null past {@link #MOST_BYTES}. */
    public static byte[] bytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > MOST_BYTES) {
                return null;
            }
        }
        return out.toByteArray();
    }

    /**
     * An icon drawn inside a box, keeping its aspect: whole-pixel steps for small pixel art that fits, a smoothed
     * shrink for a big picture. It reports the width it draws at, 0 until it is loaded.
     */
    private static final class Fitted implements IconArt {
        private final AsyncImage image;
        private final int boxW;
        private final int boxH;

        Fitted(AsyncImage image, int boxW, int boxH) {
            this.image = image;
            this.boxW = boxW;
            this.boxH = boxH;
        }

        private boolean ready() {
            return this.image.state() == AsyncImage.State.READY && this.image.width() > 0 && this.image.height() > 0;
        }

        /** The drawn size: whole-pixel steps for art that fits the box, else fitted in it keeping the aspect. */
        private int[] size() {
            int w = this.image.width();
            int h = this.image.height();
            if (w <= this.boxW && h <= this.boxH) {
                int k = Math.min(this.boxW / w, this.boxH / h);
                return new int[]{w * k, h * k};
            }
            return w * this.boxH >= h * this.boxW
                    ? new int[]{this.boxW, Math.max(1, h * this.boxW / w)}
                    : new int[]{Math.max(1, w * this.boxH / h), this.boxH};
        }

        @Override
        public int width() {
            return ready() ? size()[0] : 0;
        }

        @Override
        public int height() {
            return ready() ? size()[1] : 0;
        }

        @Override
        public void draw(Draw d, int x, int y, int color, float alpha) {
            if (!ready()) {
                return;
            }
            int[] size = size();
            boolean pixelArt = this.image.width() <= size[0];
            Picture.of(this.image).size(size[0], size[1]).letterbox(0).fit(Picture.Fit.STRETCH).smooth(!pixelArt)
                    .draw(d, x, y, color, alpha);
        }
    }
}
