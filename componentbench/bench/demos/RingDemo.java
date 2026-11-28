package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;

/** Draw.ring and Draw.ringDashed: whole pixel rings of several sizes, arcs, a dial, dashes. */
public final class RingDemo implements Demo {
    private interface Paint {
        void paint(Draw d, Theme t, int x, int y);
    }

    private static final class Sheet extends BaseComponent {
        private final Paint paint;

        Sheet(Box box, Paint paint) {
            super(box);
            this.paint = paint;
        }

        @Override
        protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
            paint.paint(d, t, x, y);
        }
    }

    @Override
    public void states(Stage stage) {
        stage.state("whole rings, radius 3 to 40", 220, 100, s -> s.add(new Sheet(new Box("r", 0, 0, 220, 100), (d, t, x, y) -> {
            int ink = t.palette().text();
            int[] radii = {3, 4, 5, 8, 12, 20, 40};
            int at = x + 4;
            for (int r : radii) {
                d.ring(at + r, y + 4 + r, r, 1, 0, 360, ink);
                at += 2 * r + 4;
            }
        })));

        stage.state("thickness 1, 2, 4 and 8 at radius 16", 160, 40, s -> s.add(new Sheet(new Box("r", 0, 0, 160, 40), (d, t, x, y) -> {
            int[] thick = {1, 2, 4, 8};
            for (int i = 0; i < thick.length; i++) {
                d.ring(x + 4 + 16 + i * 38, y + 4 + 16, 16, thick[i], 0, 360, t.palette().text());
            }
        })));

        stage.state("arcs, a quarter in each corner and a clockwise 270", 130, 70, s -> s.add(new Sheet(new Box("r", 0, 0, 130, 70), (d, t, x, y) -> {
            int ink = t.palette().text();
            for (int q = 0; q < 4; q++) {
                d.ring(x + 4 + 16, y + 4 + 16, 16, 3, q * 90, 90, ink);
                d.ring(x + 4 + 16, y + 4 + 16, 10, 1, q * 90 + 45, 90, t.palette().primary());
            }
            d.ring(x + 90, y + 36, 28, 4, -135, 270, t.palette().primary());
        })));

        stage.state("dial: track, fill and a negative sweep", 120, 70, s -> s.add(new Sheet(new Box("r", 0, 0, 120, 70), (d, t, x, y) -> {
            d.ring(x + 34, y + 36, 30, 3, -135, 270, t.palette().text());
            d.ring(x + 34, y + 36, 30, 3, -135, 270 * 0.6, t.palette().primary());
            d.ring(x + 94, y + 36, 20, 2, 0, -200, t.palette().primary());
        })));

        stage.state("dashed rings and a dashed half", 150, 60, s -> s.add(new Sheet(new Box("r", 0, 0, 150, 60), (d, t, x, y) -> {
            int ink = t.palette().text();
            d.ringDashed(x + 4 + 12, y + 4 + 12, 12, 1, 0, 360, 3, 2, ink);
            d.ringDashed(x + 40 + 20, y + 4 + 20, 20, 2, 0, 360, 4, 4, ink);
            d.ringDashed(x + 100 + 20, y + 4 + 20, 20, 1, -90, 180, 2, 3, ink);
        })));

        stage.state("translucent ring, no overlap seams", 60, 60, s -> s.add(new Sheet(new Box("r", 0, 0, 60, 60), (d, t, x, y) ->
                d.ring(x + 30, y + 30, 24, 6, 0, 360, 0x80FFFFFF))));
    }
}
