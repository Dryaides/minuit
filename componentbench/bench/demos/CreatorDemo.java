package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.OverlaySource;
import dev.dryaides.minuit.studio.CreatorPanel;
import dev.dryaides.minuit.studio.FamilyEditor;

/** The family creator: a base style only, then slate seeded into sprites with one inset changed, then the metrics. */
public final class CreatorDemo implements Demo {

    @Override
    public void states(Stage stage) {
        // the bench is the host here: the creator's unsaved sprites read through an overlay on its image source
        if (!(ImageFamily.source() instanceof OverlaySource)) {
            ImageFamily.install(new OverlaySource(ImageFamily.source()));
        }
        stage.state("base style only", CreatorPanel.W, CreatorPanel.H, s -> {
            FamilyEditor ed = new FamilyEditor();
            CreatorPanel panel = new CreatorPanel(ed, s.theme(), s.words(), 0, 0);
            s.noSurface();
            s.paint((d, t) -> panel.draw(d, -1, -1, 0F));
        });
        stage.state("slate seeded, panel inset 5", CreatorPanel.W, CreatorPanel.H, s -> {
            FamilyEditor ed = new FamilyEditor();
            ed.call("seed", "{}");
            ed.call("inset", "{\"part\":\"panel\",\"top\":5}");
            CreatorPanel panel = new CreatorPanel(ed, s.theme(), s.words(), 0, 0);
            s.noSurface();
            s.paint((d, t) -> panel.draw(d, -1, -1, 0F));
        });
        stage.state("metrics", CreatorPanel.W, CreatorPanel.H, s -> {
            FamilyEditor ed = new FamilyEditor();
            ed.call("select", "{\"part\":\"metrics\"}");
            ed.call("metric", "{\"key\":\"corner\",\"value\":3}");
            CreatorPanel panel = new CreatorPanel(ed, s.theme(), s.words(), 0, 0);
            s.noSurface();
            s.paint((d, t) -> panel.draw(d, -1, -1, 0F));
        });
    }
}
