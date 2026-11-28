package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import bench.api.Scene;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.FootprintGridComponent;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.Rarity;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;

import java.util.Map;

/** The Savaru reference: an 8 column by 9 row grid, an axe and a pickaxe 1x2, a sword 2x3. */
public final class FootprintGridDemo implements Demo {
    private static final Map<String, Size> SIZES = Map.of(
            "minecraft:iron_axe", new Size(1, 2), "minecraft:iron_pickaxe", new Size(1, 2),
            "minecraft:netherite_sword", new Size(2, 3), "minecraft:shield", new Size(2, 2),
            "minecraft:bow", new Size(3, 2));
    private static final int GX = 8;
    private static final int GY = 8;

    private static int cx(int col) { return GX + col * 18 + 9; }
    private static int cy(int row) { return GY + row * 18 + 9; }

    private static FootprintGridComponent grid(Scene s) {
        FootprintGridComponent g = new FootprintGridComponent(new Box("g", GX, GY, 144, 162), 8, 9)
                .rules(new FootprintRules<ItemView>() {
                    @Override public Size size(ItemView i) { return SIZES.getOrDefault(i.id(), Size.ONE); }
                    @Override public boolean stacks(ItemView a, ItemView b) { return a.id().equals(b.id()); }
                })
                .rarity(i -> switch (i.id()) {
                    case "minecraft:iron_axe" -> Rarity.UNCOMMON;
                    case "minecraft:iron_pickaxe" -> Rarity.LEGENDARY;
                    case "minecraft:netherite_sword" -> Rarity.EPIC;
                    default -> null;
                });
        g.place(ItemView.of("minecraft:iron_axe"), 0, 0, false);
        g.place(ItemView.of("minecraft:iron_pickaxe"), 1, 0, false);
        g.place(ItemView.of("minecraft:netherite_sword"), 2, 0, false);
        g.place(ItemView.of("minecraft:shield"), 5, 6, false);
        g.place(ItemView.of("minecraft:bow"), 0, 5, false);
        g.place(ItemView.of("minecraft:arrow", 64), 4, 8, false);
        s.add(g);
        return g;
    }

    @Override
    public void states(Stage stage) {
        stage.state("idle", 160, 178, s -> grid(s));
        stage.state("hover a piece", 160, 178, s -> {
            grid(s);
            s.move(cx(2), cy(1));
        });
        stage.state("carry the bow, fits", 160, 178, s -> {
            grid(s);
            s.press(cx(1), cy(5));
            s.move(cx(6), cy(2));
        });
        stage.state("carry the shield, swaps the sword", 160, 178, s -> {
            grid(s);
            s.press(cx(5), cy(6));
            s.move(cx(3), cy(2));
        });
        stage.state("carry the shield, blocked", 160, 178, s -> {
            grid(s);
            s.press(cx(5), cy(6));
            s.move(cx(1), cy(1));
        });
        stage.state("keys: two steps right reach the sword", 160, 178, s -> {
            grid(s); s.key(InputKey.TAB);
            s.key(InputKey.RIGHT);
            s.key(InputKey.RIGHT);
        });
        stage.state("keys: one more step clears the 2x3 sword", 160, 178, s -> {
            grid(s); s.key(InputKey.TAB);
            s.key(InputKey.RIGHT);
            s.key(InputKey.RIGHT);
            s.key(InputKey.RIGHT);
        });
    }
}
