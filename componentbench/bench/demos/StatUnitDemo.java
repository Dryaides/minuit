package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.StatComponent;

/** StatComponent's unit and fixed-point decimals, for a speed, a distance or a balance. */
public final class StatUnitDemo implements Demo {
    private static final int H = StatComponent.HEIGHT;

    @Override
    public void states(Stage stage) {
        stage.state("units and decimals", 200, 44, s -> {
            s.add(new StatComponent(new Box("a", 8, 8, 58, H), "Speed", 0).decimals(1).unit("km/h").centred(true)).set(42.6);
            s.add(new StatComponent(new Box("b", 72, 8, 58, H), "Altitude", 0).unit("m").centred(true)).set(214);
            s.add(new StatComponent(new Box("c", 136, 8, 58, H), "Balance", 12345).decimals(2).centred(true));
        });
        stage.state("counting with decimals, 150 ms in", 200, 44, s -> {
            StatComponent st = s.add(new StatComponent(new Box("a", 8, 8, 80, H), "Distance", 0).decimals(2).unit("km"));
            st.value(3.75);
            s.settle(150);
        });
    }
}
