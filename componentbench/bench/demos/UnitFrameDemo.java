package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.UnitFrameComponent;

/** Party frames: leader, selected, hurt, down, offline, and a tamed wolf with a picture. */
public final class UnitFrameDemo implements Demo {
    private static final int FW = 110;
    private static final int FH = 22;

    @Override
    public void states(Stage stage) {
        stage.state("a party of four", 240, 64, s -> {
            s.add(new UnitFrameComponent(new Box("a", 8, 8, FW, FH), "Alex").skin(Mc.skin("Alex")).tag("12")
                    .bar(0, 0.9F).bar(1, 0.6F).leader(true));
            s.add(new UnitFrameComponent(new Box("b", 122, 8, FW, FH), "Steve").skin(Mc.skin("Steve")).tag("9")
                    .bar(0, 0.35F).bar(1, 0.8F).selected(true));
            s.add(new UnitFrameComponent(new Box("c", 8, 34, FW, FH), "Noor").skin(Mc.skin("Noor")).tag("11")
                    .bar(0, 0F).bar(1, 0.2F).down(true));
            s.add(new UnitFrameComponent(new Box("d", 122, 34, FW, FH), "Kai").skin(Mc.skin("Kai")).tag("7")
                    .bar(0, 1F).bar(1, 1F).offline(true));
        });
        stage.state("pet with a picture and its own bar colour", 130, 38, s ->
                s.add(new UnitFrameComponent(new Box("w", 8, 8, FW, FH), "Wolf").picture(ItemView.of("minecraft:bone"))
                        .bar(0, 0.7F).bar(1, 0.45F, 0xFFE0B030)));
    }
}
