package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The container repaint against the game's own textures, read from the game jars Loom keeps in the repository's
 * {@code .gradle/loom-cache}; skipped on a machine with no cache. No texture of the game is kept in the repository.
 */
class WholeGameVanillaTest {

    private static final int RIM = 4;

    /**
     * Outside the panel's 4-pixel rim, which the theme draws again, the repaint may only move greys: every coloured
     * pixel of the game's texture (arrows, flames, bubbles, glyphs) and every transparent one stays as it was, in a
     * dark and a light theme, for every listed container of every cached version.
     */
    @Test
    void colouredAndTransparentPixelsOfTheGameTexturesSurvive() throws IOException {
        List<Path> jars = gameJars();
        assumeTrue(!jars.isEmpty(), "no game jar in the Loom cache");
        List<String> misses = new ArrayList<>();
        int checked = 0;
        for (Path jar : jars) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                for (String path : WholeGameArt.CONTAINERS) {
                    ZipEntry e = zip.getEntry("assets/minecraft/textures/" + path);
                    if (e == null) {
                        continue;
                    }
                    BufferedImage img;
                    try (InputStream in = zip.getInputStream(e)) {
                        img = ImageIO.read(in);
                    }
                    int w = img.getWidth();
                    int h = img.getHeight();
                    int[] src = img.getRGB(0, 0, w, h, null, 0, w);
                    boolean[] rim = rim(src, w, h);
                    for (Theme theme : List.of(Themes.SLATE, Themes.VANILLA)) {
                        int[] out = WholeGameArt.container(theme, w, h, src.clone());
                        if (out == null) {
                            continue;
                        }
                        checked++;
                        int lost = 0;
                        int first = -1;
                        for (int i = 0; i < src.length; i++) {
                            int c = src[i];
                            boolean keep = (c >>> 24) == 0 ? (out[i] >>> 24) == 0 : !grey(c) && out[i] == c;
                            if (!rim[i] && ((c >>> 24) == 0 || !grey(c)) && !keep) {
                                lost++;
                                first = first < 0 ? i : first;
                            }
                        }
                        if (lost > 0) {
                            misses.add(jar.getParent().getFileName() + " " + path + " " + theme.id() + ": " + lost
                                    + " px, first at " + first % w + "," + first / w);
                        }
                    }
                }
            }
        }
        assumeTrue(checked > 0, "no container texture the repaint takes");
        assertEquals(List.of(), misses, "game pixels the repaint lost");
    }

    /**
     * The pixels within 4 of the panel's edge: the opaque area joined to 4, 4, its bounding box, and the rim of that
     * box, holes and corners included.
     */
    private static boolean[] rim(int[] src, int w, int h) {
        boolean[] seen = new boolean[w * h];
        int[] stack = new int[w * h];
        int top = 0;
        int x0 = w;
        int y0 = h;
        int x1 = -1;
        int y1 = -1;
        if ((src[4 * w + 4] >>> 24) != 0) {
            stack[top++] = 4 * w + 4;
            seen[4 * w + 4] = true;
        }
        while (top > 0) {
            int i = stack[--top];
            int x = i % w;
            int y = i / w;
            x0 = Math.min(x0, x);
            y0 = Math.min(y0, y);
            x1 = Math.max(x1, x);
            y1 = Math.max(y1, y);
            int[] next = {x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, y > 0 ? i - w : -1, y < h - 1 ? i + w : -1};
            for (int n : next) {
                if (n >= 0 && !seen[n] && (src[n] >>> 24) != 0) {
                    seen[n] = true;
                    stack[top++] = n;
                }
            }
        }
        boolean[] rim = new boolean[w * h];
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                rim[y * w + x] = Math.min(Math.min(x - x0, y - y0), Math.min(x1 - x, y1 - y)) < RIM;
            }
        }
        return rim;
    }

    private static boolean grey(int c) {
        int r = c >> 16 & 0xFF;
        return r == (c >> 8 & 0xFF) && r == (c & 0xFF);
    }

    /** The merged game jars of every version in the first Loom cache found above the working directory. */
    private static List<Path> gameJars() throws IOException {
        Path dir = Path.of("").toAbsolutePath();
        for (int up = 0; dir != null && up < 5; up++, dir = dir.getParent()) {
            Path maven = dir.resolve(".gradle/loom-cache/minecraftMaven/net/minecraft");
            if (Files.isDirectory(maven)) {
                try (Stream<Path> files = Files.find(maven, 3,
                        (p, a) -> a.isRegularFile() && p.getFileName().toString().endsWith(".jar"))) {
                    return files.sorted().toList();
                }
            }
        }
        return List.of();
    }
}
