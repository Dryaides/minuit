import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Hit3D;
import dev.dryaides.minuit.Mesh3D;
import dev.dryaides.minuit.Scene3DComponent;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;

import java.awt.image.BufferedImage;

import java.io.File;

/**
 * The "globe" scene: a Scene3DComponent with a textured planet lit by a sun from the front left, an orbit round it in
 * the theme's first series colour, three markers on the ground, and a small moon, in a dark and a light theme. The
 * map is made here (continents from a few sine waves), so no art file is needed. It also prints the rectangles the
 * picture took and what a click at the centre picks. Each theme is drawn twice: as rectangles (no image source,
 * coarsened to the rectangle budget) and as one baked texture through an image source the bench installs.
 *
 * <pre>
 *   java -cp "build/testbench;core classes;minecraft.jar" GlobeBench [out folder]
 * </pre>
 * Run by {@code testbench/run.sh}, into {@code <shots folder>/globe}.
 */
public final class GlobeBench {

    private static final int MAP_W = 256;
    private static final int MAP_H = 128;

    private GlobeBench() {
    }

    public static void main(String[] args) {
        File dir = new File(args.length > 0 ? args[0] : "out/globe");
        dir.mkdirs();
        int[] map = planet(MAP_W, MAP_H);
        shot(dir, "globe-slate-dark-rects", Themes.SLATE, map, false);
        shot(dir, "globe-vanilla-light-rects", Themes.VANILLA, map, false);
        // The game's image source, as the bench's: a baked buffer becomes a texture the mock draw can blit.
        ImageFamily.install(new ImageSource() {
            public ImageSource.Pixels read(String id) {
                return null;
            }

            public String bake(String key, ImageSource.Pixels image) {
                BufferedImage img = new BufferedImage(image.w(), image.h(), BufferedImage.TYPE_INT_ARGB);
                img.setRGB(0, 0, image.w(), image.h(), image.argb(), 0, image.w());
                String id = "bench:" + key;
                BenchMock.DYNAMIC.put(id, img);
                return id;
            }

            public void drop(String texture) {
                BenchMock.DYNAMIC.remove(texture);
            }
        });
        shot(dir, "globe-slate-dark-texture", Themes.SLATE, map, true);
        shot(dir, "globe-vanilla-light-texture", Themes.VANILLA, map, true);
        ImageFamily.install(null);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    static void shot(File dir, String name, Theme theme, int[] map, boolean texture) {
        int w = 240;
        int h = 170;
        Mesh3D planet = new Mesh3D()
                .texture(map, MAP_W, MAP_H)
                .texturedSphere(0, 0, 0, 1)
                .circle(0, 0, 0, 1.7F, 0.25F, 1F, 0F, 96, Mesh3D.series(0))
                .marker(0, 0, 0, 1, 48.8F, 2.3F, 3, Mesh3D.tone(Mesh3D.Tone.ACCENT))
                .marker(0, 0, 0, 1, -22.9F, -43.2F, 3, Mesh3D.series(1))
                .marker(0, 0, 0, 1, 35.7F, 139.7F, 3, Mesh3D.tone(Mesh3D.Tone.WARN));
        Mesh3D moon = new Mesh3D().sphere(2.3F, 0.5F, -0.9F, 0.27F, Mesh3D.tone(Mesh3D.Tone.RAISED));
        Scene3DComponent scene = new Scene3DComponent(new Box("globe", 10, 10, w - 20, h - 20))
                .mesh(planet)
                .addMesh(moon)
                .target(0, 0, 0)
                .orbit(-20F, 18F)
                .sun(-0.6F, 0.3F, 0.75F, 0.12F)
                .texturePicture(texture);
        scene.distance(scene.distance() * 0.85F);
        BenchMock.MockDraw d = new BenchMock.MockDraw(new BenchMock.McFont(), w, h);
        d.backdrop();
        scene.draw(d, theme, -1, -1, 0F);
        d.save(new File(dir, name + ".png"));
        Hit3D hit = scene.pick(w / 2.0, h / 2.0);
        System.out.println(name + ": picked at the centre " + (hit == null ? "nothing"
                : "lat " + Math.round(hit.latitude()) + ", lon " + Math.round(hit.longitude()) + ", distance " + hit.distance()));
    }

    /** An equirectangular map: seas, two greens, sand, ice at the poles. */
    static int[] planet(int w, int h) {
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double u = 2 * Math.PI * x / w;
                double v = (double) y / h;
                double n = Math.sin(3 * u + 1) * Math.cos(7 * v) + 0.6 * Math.sin(7 * u + 9 * v) + 0.4 * Math.sin(13 * u - 5 * v + 2)
                        + 0.25 * Math.sin(29 * u + 17 * v);
                double ice = Math.abs(v - 0.5) * 2;
                px[y * w + x] = ice > 0.9 ? 0xFFE8F0F4 : n > 0.5 ? (n > 1.1 ? 0xFF5E7B3A : 0xFF6FA04A)
                        : n > 0.35 ? 0xFFD8C98A : n > -0.4 ? 0xFF2F5FA8 : 0xFF244A8C;
            }
        }
        return px;
    }
}
