package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.CountdownComponent;
import dev.dryaides.minuit.widget.FillPattern;
import dev.dryaides.minuit.widget.ProgressComponent;
import dev.dryaides.minuit.widget.ZoneGaugeComponent;

/** A locked range: the part of a bar the value cannot reach, patterned over the empty track. */
public final class ProgressLockedDemo implements Demo {

    @Override
    public void states(Stage stage) {
        stage.state("locked range, hatched", 180, 40, s -> {
            s.add(new ProgressComponent(new Box("small", 10, 10, 160, 6)).fraction(0.4F).locked(0.7F, 1F));
            s.add(new ProgressComponent(new Box("tall", 10, 22, 160, 10)).fraction(0.9F).locked(0.7F, 1F));
        });
        stage.state("the four patterns", 180, 72, s -> {
            FillPattern[] patterns = {FillPattern.HATCH, FillPattern.CROSS_HATCH, FillPattern.DOTS, FillPattern.CHECKER};
            for (int i = 0; i < patterns.length; i++) {
                s.add(new ProgressComponent(new Box("p" + i, 10, 10 + i * 14, 160, 8)).fraction(0F).locked(0F, 1F)
                        .lockedPattern(patterns[i]));
            }
        });
        stage.state("segmented bar with a locked range", 180, 40, s -> {
            s.add(new ProgressComponent(new Box("five", 10, 10, 160, 8)).segments(5).fraction(0.5F).locked(0.7F, 1F));
            s.add(new ProgressComponent(new Box("twelve", 10, 24, 160, 6)).segments(12, 1).fraction(0.9F).locked(0.5F, 0.75F));
        });
        stage.state("other bars with a locked range", 180, 70, s -> {
            s.add(new CountdownComponent(new Box("cd", 10, 8, 160, 14), 30_000).bar(true).locked(0.7F, 1F));
            s.add(new ZoneGaugeComponent(new Box("zg", 10, 30, 160, 30)).fill(0.4F).locked(0.6F, 1F));
        });
        stage.state("darker track", 180, 100, s -> {
            for (int dark = 0; dark < 2; dark++) {
                float shade = dark == 0 ? 0F : 0.35F;
                int y = 10 + dark * 46;
                s.add(new ProgressComponent(new Box("plain" + dark, 10, y, 160, 8)).fraction(0.4F).trackShade(shade));
                s.add(new ProgressComponent(new Box("seg" + dark, 10, y + 12, 160, 8)).segments(5).fraction(0.5F).trackShade(shade));
                s.add(new ProgressComponent(new Box("lock" + dark, 10, y + 24, 160, 8)).fraction(0.4F).locked(0.7F, 1F).trackShade(shade));
            }
        });
    }
}
