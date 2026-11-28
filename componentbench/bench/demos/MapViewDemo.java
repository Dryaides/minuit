package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.MapSource;
import dev.dryaides.minuit.widget.MapViewComponent;
import java.util.List;

/** A map of any size with the mod's own layer: a trail, the player, a home pin, a readout; zoom, follow, click. */
public final class MapViewDemo implements Demo {
    private static final int W = 136;
    private static final int H = 136;
    private static final MapSource SOURCE = MapSource.of(MapSource.MapData.ofColors(MapDemo.terrain(false), List.of()));
    private static final float[] TRAIL_X = {20, 30, 42, 50, 58, 70, 78, 84};
    private static final float[] TRAIL_Y = {100, 92, 88, 76, 70, 66, 58, 50};

    private static MapViewComponent map(String[] picked) {
        return new MapViewComponent(new Box("map", 8, 8, 120, 120), SOURCE, 0)
                .onClick((x, y) -> picked[0] = "Waypoint at " + Math.round(x) + ", " + Math.round(y))
                .layer(o -> {
                    o.track(TRAIL_X, TRAIL_Y, TRAIL_X.length).fade(0.15F);
                    o.marker("player", 84, 50).shape(MapViewComponent.Shape.ARROW).heading(35).label("Alex")
                            .tooltip("Alex", "Walking north-east");
                    o.pin("home", 24, 104).label("Home");
                    o.cross("death", 104, 30).tooltip("Died here", "Fell from a high place");
                    o.readout(MapViewComponent.Corner.BOTTOM_LEFT, "X 84  Z 50");
                });
    }

    @Override
    public void states(Stage stage) {
        stage.state("whole map with the layer", W, H, s -> s.add(map(new String[1])));
        stage.state("zoomed on the player", W, H, s -> {
            MapViewComponent m = s.add(map(new String[1]));
            m.jumpTo(3, 84, 50);
        });
        stage.state("following the player", W, H, s -> {
            MapViewComponent m = s.add(map(new String[1]).zoomLimits(1, 8));
            m.jumpTo(2, 64, 64);
            m.follow("player");
            s.waitMs(800);
        });
        stage.state("marker tip on hover", W + 90, H, s -> {
            MapViewComponent m = s.add(map(new String[1]));
            s.move(1, 1);
            s.move(Math.round(m.toScreenX(104)), Math.round(m.toScreenY(30)));
            s.settle(800);
        });
        stage.state("click sets a waypoint", W, H + 16, s -> {
            String[] picked = {"Click the map"};
            MapViewComponent m = s.add(map(picked));
            s.caption(() -> picked[0]);
            s.move(1, 1);
            s.click(Math.round(m.toScreenX(60)), Math.round(m.toScreenY(40)));
        });
    }
}
