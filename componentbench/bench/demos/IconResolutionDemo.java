package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.BreadcrumbComponent;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.widget.TabsComponent;
import java.util.List;

/**
 * One picture at 64, 48 and 16 px (the 16 is the 64 cut down) in the same places: tabs with iconSize 16, a thin
 * breadcrumb row (9 px place) and a plain 16 px icon. Render at --scale 4: the 64 and 48 pictures should show
 * their fine lines and checker, the 16 one should not.
 */
public final class IconResolutionDemo implements Demo {
    private static final String[] FILES = {"detail-64.png", "detail-48.png", "detail-16.png"};
    private static final int[] SIDES = {64, 48, 16};
    private static final int[] COLS = {8, 108, 208};

    @Override
    public void states(Stage stage) {
        stage.state("64 - 48 - 16 in the same places", 300, 160, s -> {
            s.paint((d, t) -> {
                int text = t.palette().text();
                for (int i = 0; i < 3; i++) {
                    d.text(SIDES[i] + " px source", COLS[i], 4, text);
                    d.icon(IconArt.texture(Shots.DIR + FILES[i], SIDES[i]), COLS[i], 124, 0xFFFFFFFF);
                }
                d.text("tabs, iconSize 16", COLS[0], 15, text);
                d.text("breadcrumb, 9 px place", COLS[0], 74, text);
                d.text("plain 16 px icon", COLS[0], 112, text);
            });
            for (int i = 0; i < 3; i++) {
                String art = Shots.DIR + FILES[i];
                s.add(new TabsComponent(new Box("tabs" + i, COLS[i], 26, 92, 20), List.of("Tab", "Two"), 0, n -> { })
                        .icon(0, IconArt.texture(art, SIDES[i]))
                        .iconSize(16));
                s.add(new BreadcrumbComponent(new Box("crumb" + i, COLS[i], 86, 92, 14), s.panel(), n -> { })
                        .crumbs(List.of(BreadcrumbComponent.Crumb.of("Home").icon(IconArt.texture(art, SIDES[i])),
                                BreadcrumbComponent.Crumb.of("Shop"))));
            }
        });
    }
}
