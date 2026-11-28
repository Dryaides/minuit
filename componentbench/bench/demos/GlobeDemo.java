package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Mesh3D;
import dev.dryaides.minuit.widget.Scene3DComponent;
import dev.dryaides.minuit.internal.showcase.KitScenes;

/** Scene3DComponent's 2.2 parts: a textured globe lit by a sun, an orbit, a marker, a grid, picking. */
public final class GlobeDemo implements Demo {
    private static final int W = 200;
    private static final int H = 160;

    @Override
    public void states(Stage stage) {
        stage.state("lit globe with an orbit", W, H, s -> s.add(KitScenes.globe(new Box("g", 8, 8, W - 16, H - 16), null)));
        stage.state("grid lines, soft light", W, H, s -> {
            Mesh3D world = new Mesh3D().texture(KitScenes.planet(128, 64), 128, 64).texturedSphere(0, 0, 0, 1)
                    .graticule(0, 0, 0, 1.01F, 30, Mesh3D.tone(Mesh3D.Tone.GRID));
            s.add(new Scene3DComponent(new Box("g", 8, 8, W - 16, H - 16)).mesh(world).softLight().distance(3.6F));
        });
        stage.state("click picks a place", W, H + 16, s -> {
            String[] picked = {"Click the globe"};
            s.add(KitScenes.globe(new Box("g", 8, 8, W - 16, H - 16), hit -> picked[0] =
                    "Latitude " + Math.round(hit.latitude()) + ", longitude " + Math.round(hit.longitude())));
            s.caption(() -> picked[0]);
            s.click(W / 2 + 10, H / 2 - 12);
        });
        stage.state("turned and zoomed", W, H, s -> {
            Scene3DComponent g = s.add(KitScenes.globe(new Box("g", 8, 8, W - 16, H - 16), null));
            g.orbit(120, 25);
            g.distance(3F);
        });
    }
}
