package bench.demos;

import bench.api.Demo;
import bench.api.Stage;

/** Draw.line and Draw.polyline: a minecart route between stations and a day of mob kills as a plot. */
public final class DrawLinesDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("route between stations", 200, 110, s -> s.paint((d, t) -> {
            int[] xs = {16, 52, 70, 118, 150, 184};
            int[] ys = {90, 70, 34, 30, 62, 20};
            d.polyline(xs, ys, xs.length, false, 2, 0xFFB0703A);
            d.line(16, 90, 184, 90, 1, t.palette().textFaint());
            for (int i = 0; i < xs.length; i++) {
                d.fill(xs[i] - 2, ys[i] - 2, xs[i] + 2, ys[i] + 2, t.palette().accent());
            }
            d.text("Spawn", 8, 96, t.palette().textSoft());
            d.text("Mesa outpost", 120, 8, t.palette().textSoft());
        }));
        stage.state("closed outline and widths", 200, 110, s -> s.paint((d, t) -> {
            int[] xs = {30, 90, 110, 60, 20};
            int[] ys = {20, 14, 60, 96, 70};
            d.polyline(xs, ys, xs.length, true, 1, t.palette().text());
            for (int w = 1; w <= 4; w++) {
                d.line(130, 10 + w * 18, 190, 30 + w * 18, w, t.palette().accent());
            }
            d.text("Base claim", 34, 50, t.palette().textSoft());
        }));
        stage.state("kills per hour", 200, 110, s -> s.paint((d, t) -> {
            int[] kills = {2, 5, 4, 9, 14, 11, 6, 3, 8, 12};
            int[] xs = new int[kills.length];
            int[] ys = new int[kills.length];
            for (int i = 0; i < kills.length; i++) {
                xs[i] = 14 + i * 19;
                ys[i] = 96 - kills[i] * 5;
            }
            d.line(12, 98, 190, 98, 1, t.palette().textFaint());
            d.polyline(xs, ys, kills.length, false, 1, t.palette().good());
            d.text("Mob kills, last 10 hours", 12, 6, t.palette().textSoft());
        }));
    }
}
