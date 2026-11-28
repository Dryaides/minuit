package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;

/**
 * Button relief from flat to the family's full plate: a row at rest, the flat button with the faint outline the
 * ghost wore in 2.1 drafts, a disabled row, and a half-relief button under the mouse.
 */
public final class ReliefDemo implements Demo {
    private static final float[] STEPS = {0F, 0.25F, 0.5F, 0.75F, 1F};
    private static final String[] NAMES = {"0", "0.25", "0.5", "0.75", "1"};

    @Override
    public void states(Stage stage) {
        stage.state("relief", 320, 92, s -> {
            for (int i = 0; i < STEPS.length; i++) {
                int x = 8 + i * 62;
                s.add(new ButtonComponent(new Box("r" + i, x, 8, 56, 20), NAMES[i], () -> { }).relief(STEPS[i]));
                s.add(new ButtonComponent(new Box("d" + i, x, 62, 56, 20), NAMES[i], () -> { })
                        .relief(STEPS[i]).active(false));
            }
            s.add(new ButtonComponent(new Box("o2", 70, 35, 56, 20), "0", () -> { }).relief(0F));
        });
        stage.state("hover 0.5", 140, 36, s -> {
            s.add(new ButtonComponent(new Box("a", 8, 8, 56, 20), "0.5", () -> { }).relief(0.5F));
            s.add(new ButtonComponent(new Box("b", 72, 8, 56, 20), "0.5 hov", () -> { }).relief(0.5F));
            s.move(100, 18);
        });
    }
}
