package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.AlertComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.NoticeComponent;

/** One line of feedback that fades: a panel's own notice after Save, and a NoticeComponent in each variant. */
public final class NoticeDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("panel notice after Save", 220, 70, s -> {
            s.add(new ButtonComponent(new Box("save", 8, 8, 80, 20), "Save map",
                    () -> s.panel().notice(AlertComponent.Variant.SUCCESS, "Map saved")));
            s.click(40, 18);
            s.waitMs(500);
        });
        stage.state("variants", 220, 64, s -> {
            AlertComponent.Variant[] variants = AlertComponent.Variant.values();
            String[] texts = {"Two players joined", "Backup done", "Disk almost full", "Could not reach the server"};
            for (int i = 0; i < variants.length; i++) {
                s.add(new NoticeComponent(new Box("n" + i, 8, 8 + i * 13, 204, NoticeComponent.HEIGHT)).show(variants[i], texts[i]));
            }
            s.waitMs(500);
        });
        stage.state("faded out after 4 s", 220, 40, s -> {
            s.add(new NoticeComponent(new Box("n", 8, 8, 204, NoticeComponent.HEIGHT))
                    .show(AlertComponent.Variant.INFO, "Two players joined"));
            s.waitMs(NoticeComponent.DEFAULT_MS + NoticeComponent.FADE_MS + 100);
        });
    }
}
