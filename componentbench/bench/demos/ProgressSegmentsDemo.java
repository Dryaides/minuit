package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.ProgressComponent;

/** A bar cut into segments: a charge of five, a ritual of twelve steps, tall cells. */
public final class ProgressSegmentsDemo implements Demo {

    @Override
    public void states(Stage stage) {
        stage.state("segments", 180, 96, s -> {
            s.add(new ProgressComponent(new Box("five", 10, 10, 160, 8)).segments(5).fraction(0.6F));
            s.add(new ProgressComponent(new Box("part", 10, 26, 160, 8)).segments(5).fraction(0.5F));
            s.add(new ProgressComponent(new Box("twelve", 10, 42, 160, 6)).segments(12, 1).fraction(0.75F));
            s.add(new ProgressComponent(new Box("cells", 10, 58, 100, 14)).segments(4, 3).fraction(0.25F));
            s.add(new ProgressComponent(new Box("plain", 10, 80, 160, 8)).fraction(0.6F));
        });
    }
}
