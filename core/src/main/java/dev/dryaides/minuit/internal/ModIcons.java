package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.PictureBytes;
import dev.dryaides.minuit.client.AsyncImages;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

// The first draw reads the icon off the render thread, shrinks it and uploads it once; a resource reload frees them all.
public final class ModIcons {
    static final int SIZE = 32;

    private static final Map<String, Callable<byte[]>> READERS = new ConcurrentHashMap<>();
    private static final Map<String, AsyncImage> LOADED = new ConcurrentHashMap<>();
    /** Icons a reload caught still loading: their upload lands later, on a texture no row draws, so it is freed then. */
    private static final java.util.Set<AsyncImage> STALE = ConcurrentHashMap.newKeySet();
    private static volatile int generation;

    private ModIcons() {
    }

    public static void reader(String modId, Callable<byte[]> png) {
        if (png != null) {
            READERS.put(modId, png);
        }
    }

    public static Callable<byte[]> inArchive(java.nio.file.Path file, String entry) {
        if (file == null || entry == null || entry.isBlank()) {
            return null;
        }
        String inside = entry.startsWith("/") ? entry.substring(1) : entry;
        return () -> {
            if (java.nio.file.Files.isDirectory(file)) {
                java.nio.file.Path at = file.resolve(inside);
                return java.nio.file.Files.isRegularFile(at) ? java.nio.file.Files.readAllBytes(at) : null;
            }
            if (file.getFileSystem() != java.nio.file.FileSystems.getDefault()) {
                try (java.nio.file.FileSystem fs = java.nio.file.FileSystems.newFileSystem(file, (ClassLoader) null)) {
                    java.nio.file.Path at = fs.getPath(inside);
                    return java.nio.file.Files.isRegularFile(at) ? java.nio.file.Files.readAllBytes(at) : null;
                }
            }
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(file.toFile())) {
                java.util.zip.ZipEntry e = zip.getEntry(inside);
                if (e == null) {
                    return null;
                }
                try (java.io.InputStream in = zip.getInputStream(e)) {
                    return in.readAllBytes();
                }
            }
        };
    }

    public static AsyncImage of(String modId) {
        if (!STALE.isEmpty()) {
            sweep();
        }
        return LOADED.computeIfAbsent(modId, ModIcons::load);
    }

    private static AsyncImage load(String modId) {
        AsyncImage image = AsyncImage.pending();
        Callable<byte[]> reader = READERS.get(modId);
        int asked = generation;
        CompletableFuture.runAsync(() -> {
            byte[] png;
            try {
                png = reader == null ? null : reader.call();
            } catch (Exception e) {
                png = null;
            }
            byte[] small;
            try {
                if (png == null) {
                    png = dev.dryaides.minuit.client.ModIcons.png(modId);
                }
                small = png == null ? null : PictureBytes.shrink(png, SIZE, SIZE);
            } catch (Throwable e) {
                small = null;
            }
            if (small == null || asked != generation) {
                image.failed();
            } else {
                AsyncImages.fill(image, "minuit:modicon/" + modId + "/" + asked, small);
            }
        });
        return image;
    }

    private static void sweep() {
        for (AsyncImage image : STALE) {
            if (image.state() != AsyncImage.State.PENDING) {
                AsyncImages.release(image);
                STALE.remove(image);
            }
        }
    }

    static void reloaded() {
        generation++;
        for (AsyncImage image : LOADED.values()) {
            if (image.state() == AsyncImage.State.PENDING) {
                STALE.add(image);
            }
            AsyncImages.release(image);
        }
        LOADED.clear();
    }
}
