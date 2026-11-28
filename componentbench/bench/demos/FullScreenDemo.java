package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.FullScreen;
import dev.dryaides.minuit.widget.FullScreenPanel;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.ScreenBackground;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.Words;

import java.util.List;

/** Full-screen panels in both modes over a striped stand-in for the game: a map filling the body, and two columns of rows. */
public final class FullScreenDemo implements Demo {

    private static final int[][] SIZES = {{480, 270}, {960, 540}, {1280, 720}};

    /** A hand-built screen whose one component takes the whole body. */
    private static final class AtlasPanel extends FullScreenPanel {
        AtlasPanel(FullScreen.Mode mode, Theme theme, Words words, int w, int h) {
            super(mode, theme, words, w, h);
            title("Atlas");
            add(new MapStub(body()));
            hint("{mouse:left}", "Pin").hint("{Esc}", "Close", () -> { });
        }
    }

    /** Three rows at the top of one column and empty face below, so whatever lies under the face shows. */
    private static final class SparsePanel extends FullScreenPanel {
        SparsePanel(FullScreen.Mode mode, Theme theme, Words words, int w, int h) {
            super(mode, theme, words, w, h);
            title("Options");
            Box col = column(340);
            for (int r = 0; r < 3; r++) {
                add(new RowStub(new Box("row", col.x(), col.y() + 6 + r * 25, col.w(), 20), "Row " + (r + 1)));
            }
            hint("{Esc}", "Done", () -> { });
        }
    }

    /** A list laid in FullScreen.columns, as the settings grid lays its rows. */
    private static final class TwoColumnPanel extends FullScreenPanel {
        TwoColumnPanel(FullScreen.Mode mode, Theme theme, Words words, int w, int h) {
            super(mode, theme, words, w, h);
            plaque("Options");
            Box[] columns = columns(280, 340, 2);
            for (int c = 0; c < columns.length; c++) {
                Box col = columns[c];
                for (int r = 0; col.y() + 6 + r * 25 + 20 <= col.bottom(); r++) {
                    add(new RowStub(new Box("row", col.x(), col.y() + 6 + r * 25, col.w(), 20), "Row " + (r * columns.length + c + 1)));
                }
            }
            hint("{Tab}", "Next").hint("{Esc}", "Done", () -> { });
        }
    }

    private static final class MapStub extends BaseComponent {
        MapStub(Box box) {
            super(box);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            Palette p = theme.palette();
            d.fill(x, y, x + w, y + h, 0xFF3A5F2E);
            for (int gx = x; gx < x + w; gx += 32) {
                d.fill(gx, y, gx + 1, y + h, 0x40000000);
            }
            for (int gy = y; gy < y + h; gy += 32) {
                d.fill(x, gy, x + w, gy + 1, 0x40000000);
            }
            d.text("map " + w + " x " + h, x + 4, y + 4, p.text());
        }
    }

    private static final class RowStub extends BaseComponent {
        private final String label;

        RowStub(Box box, String label) {
            super(box);
            this.label = label;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            Palette p = theme.palette();
            theme.frame().well(d, p, x, y, w, h, false);
            d.text(label, x + 6, y + (h - 8) / 2, p.text());
        }
    }

    /** Draws a whole panel inside the scene and hands it the mouse. */
    private static final class Host extends BaseComponent {
        private final FullScreenPanel panel;

        Host(FullScreenPanel panel, int w, int h) {
            super(new Box("host", 0, 0, w, h));
            this.panel = panel;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            panel.draw(d, mx, my, delta);
        }

        @Override public boolean mouseClicked(double mx, double my, int button) { return panel.mouseClicked(mx, my, button); }
        @Override public List<String> tooltipAt(double mx, double my) { return panel.tooltipAt(mx, my); }
    }

    private interface Build {
        FullScreenPanel make(FullScreen.Mode mode, Theme theme, Words words, int w, int h);
    }

    private static void backdrop(Scene s, int w, int h) {
        s.paint((d, t) -> {
            for (int i = 0; i * 24 < w; i++) {
                d.fill(i * 24, 0, Math.min(w, i * 24 + 24), h, i % 2 == 0 ? 0xFFE8E8E8 : 0xFF202020);
            }
        });
    }

    @Override
    public void states(Stage stage) {
        for (FullScreen.Mode mode : FullScreen.Mode.values()) {
            for (int[] size : SIZES) {
                add(stage, "atlas", mode, size, AtlasPanel::new);
                add(stage, "two columns", mode, size, TwoColumnPanel::new);
            }
            add(stage, "bars only", mode, SIZES[1], (m, t, words, w, h) ->
                    new TwoColumnPanel(m, t, words, w, h).look(FullScreen.Look.NONE.barsOnly()));
            int[] size = SIZES[1];
            stage.state("stone background, " + mode.name().toLowerCase().replace('_', ' ') + ", " + size[0] + "x" + size[1],
                    size[0], size[1], s -> {
                s.noSurface();
                backdrop(s, size[0], size[1]);
                s.paint((d, t) -> ScreenBackground.byId("stone").paint(d, t.palette(), size[0], size[1]));
                s.add(new Host(new SparsePanel(mode, s.theme(), s.words(), size[0], size[1])
                        .look(FullScreen.Look.NONE.background("stone")), size[0], size[1]));
            });
        }
    }

    private static void add(Stage stage, String name, FullScreen.Mode mode, int[] size, Build build) {
        int w = size[0];
        int h = size[1];
        stage.state(name + ", " + mode.name().toLowerCase().replace('_', ' ') + ", " + w + "x" + h, w, h, s -> {
            s.noSurface();
            backdrop(s, w, h);
            s.add(new Host(build.make(mode, s.theme(), s.words(), w, h), w, h));
        });
    }
}
