import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.widget.MapViewComponent;
import dev.dryaides.minuit.draw.Picture;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * MapViewComponent over a generated planet map (256 x 128, equirectangular), in slate/teal dark and vanilla light:
 * the whole map, zoom 3 on the ship with the selected marker, and a wrapped view whose centre sits on the east edge
 * so the track and the markers cross it. Each scene has a fading track, a ship arrow, a station ring, a target pin, a
 * cross and corner readouts.
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" MapViewBench build/testbench-shots/mapview
 * </pre>
 * Run from the repository root, compiled with the other benches (add testbench/MapViewBench.java to run.sh's javac).
 */
public final class MapViewBench {

    private static final int MAP_W = 256;
    private static final int MAP_H = 128;
    private static long now = 100_000L;

    private MapViewBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/mapview");
        dir.mkdirs();
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        HostState.clock(() -> now);
        BenchDraw.McFont font = new BenchDraw.McFont();
        Theme dark = Themes.resolve(Themes.SLATE, new ThemeChoice("slate", "teal", ThemeChoice.Variant.DARK));
        Theme light = Themes.resolve(Themes.SLATE, new ThemeChoice("vanilla", "vanilla", ThemeChoice.Variant.LIGHT));
        Picture planet = Picture.of(new Planet(MAP_W, MAP_H));
        for (Theme theme : List.of(dark, light)) {
            String tag = theme == dark ? "dark" : "light";
            scene(font, theme, planet, 1F, 128F, 64F, false, false, new File(dir, "map-fit-" + tag + ".png"));
            scene(font, theme, planet, 3F, 40F, 60F, false, false, new File(dir, "map-zoom3-" + tag + ".png"));
            scene(font, theme, planet, 2F, 250F, 64F, true, false, new File(dir, "map-wrap-" + tag + ".png"));
            scene(font, theme, planet, 3F, 128F, 64F, true, true, new File(dir, "map-follow-" + tag + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    private static void scene(BenchDraw.McFont font, Theme theme, Picture planet, float zoom, float cx, float cy,
                              boolean wrap, boolean follow, File out) {
        int w = 300;
        int h = 170;
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, w, h);
        d.backdrop();
        theme.frame().panel(d, theme.palette(), 0, 0, w, h);
        // a ship flying east along a wave, crossing the east edge into the west
        int n = 40;
        float[] tx = new float[n];
        float[] ty = new float[n];
        for (int i = 0; i < n; i++) {
            tx[i] = MapViewComponent.wrapX(140F + i * 3.4F, MAP_W);
            ty[i] = 64F - 18F * (float) Math.sin(i / 6.0);
        }
        float shipX = tx[n - 1];
        float shipY = ty[n - 1];
        MapViewComponent map = new MapViewComponent(new Box("map", 8, 8, w - 16, h - 16), planet)
                .wrap(wrap)
                .layer(o -> {
                    o.track(tx, ty, n).fade(0.1F).width(1);
                    o.marker("ship", shipX, shipY).shape(MapViewComponent.Shape.ARROW).heading(78F).label("Ship")
                            .selected(zoom > 2F);
                    o.marker("station", 60F, 40F).shape(MapViewComponent.Shape.RING).label("Station");
                    o.pin("target", 44F, 76F).label("Target");
                    o.cross("impact", 30F, 48F);
                    o.readout(MapViewComponent.Corner.TOP_LEFT, "LAT 12.4 N");
                    o.readout(MapViewComponent.Corner.TOP_LEFT, "LON 81.0 W");
                    o.readout(MapViewComponent.Corner.BOTTOM_LEFT, "ALT 4.2 km");
                    o.readout(MapViewComponent.Corner.BOTTOM_RIGHT, "SPD 310 m/s");
                });
        map.jumpTo(zoom, cx, cy);
        if (follow) {
            // the first frame starts the glide to the ship, the second is drawn once it has arrived
            map.follow("ship");
            map.draw(d, theme, -1, -1, 0F);
            now += 1000;
            d = new BenchDraw.MockDraw(font, w, h);
            d.backdrop();
            theme.frame().panel(d, theme.palette(), 0, 0, w, h);
        }
        map.draw(d, theme, -1, -1, 0F);
        d.save(out);
    }

    /** A made-up planet: seas, coasts, two greens and ice caps, as rows of runs. */
    private static final class Planet implements IconArt {
        private final int w;
        private final int h;
        private final int[] colors;

        Planet(int w, int h) {
            this.w = w;
            this.h = h;
            this.colors = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    double u = 2 * Math.PI * x / w;
                    double v = (double) y / h;
                    double n = Math.sin(3 * u + 1) * Math.cos(7 * v) + 0.6 * Math.sin(7 * u + 9 * v)
                            + 0.4 * Math.sin(13 * u - 5 * v + 2) + 0.25 * Math.sin(29 * u + 17 * v);
                    double ice = Math.abs(v - 0.5) * 2;
                    colors[x + y * w] = ice > 0.9 ? 0xFFE8F0F4 : n > 0.5 ? (n > 1.1 ? 0xFF5E7B3A : 0xFF6FA04A)
                            : n > 0.35 ? 0xFFD8C98A : n > -0.4 ? 0xFF2F5FA8 : 0xFF244A8C;
                }
            }
        }

        @Override
        public int width() {
            return w;
        }

        @Override
        public int height() {
            return h;
        }

        @Override
        public void draw(Draw d, int x, int y, int color, float alpha) {
            for (int row = 0; row < h; row++) {
                int col = 0;
                while (col < w) {
                    int c = colors[col + row * w];
                    int end = col + 1;
                    while (end < w && colors[end + row * w] == c) {
                        end++;
                    }
                    d.fill(x + col, y + row, x + end, y + row + 1, c);
                    col = end;
                }
            }
        }
    }
}
