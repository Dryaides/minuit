package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BadgeComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.ItemView;

/** BadgeComponent.icon: an item or a glyph fitted to the badge's height. */
public final class BadgeIconDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("items and glyphs", 200, 52, s -> {
            s.add(new BadgeComponent(new Box("a", 8, 8, 56, 14), "Rare").icon(ItemView.of("minecraft:diamond")));
            s.add(new BadgeComponent(new Box("b", 70, 8, 56, 14), "Fire").icon(ItemView.of("minecraft:blaze_powder")));
            s.add(new BadgeComponent(new Box("c", 132, 8, 60, 14), "Locked").icon(Icon.LOCK.glyph()));
            s.add(new BadgeComponent(new Box("d", 8, 28, 70, 18), "Nether").icon(ItemView.of("minecraft:netherrack")));
            s.add(new BadgeComponent(new Box("e", 84, 28, 30, 18)).icon(ItemView.of("minecraft:golden_apple")));
        });
    }
}
