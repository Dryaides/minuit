package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.widget.RowItemStrip;
import java.util.ArrayList;
import java.util.List;

/** Rows of a list. */
public final class ListRowsDemo implements Demo {
    private static final String[] NAMES = {"BOOTS", "CHESTPLATE", "fish_items", "HANGING_SIGN", "HELMET", "LEGGINGS",
            "PISTONS", "SPECIAL_BLOCKS", "stew_items", "THROW_GROUP"};
    private static final int[] SIZES = {6, 7, 6, 14, 7, 6, 2, 83, 4, 8};
    private static final String[] ICONS = {"minecraft:diamond_boots", "minecraft:iron_chestplate",
            "minecraft:cod", "minecraft:oak_hanging_sign", "minecraft:golden_helmet", "minecraft:chainmail_leggings",
            "minecraft:piston", "minecraft:chest", "minecraft:mushroom_stew", "minecraft:egg"};

    @Override
    public void states(Stage stage) {
        stage.state("rows ending with an item strip", 300, 220, s -> {
            List<RowItemStrip> rows = new ArrayList<>();
            for (int i = 0; i < NAMES.length; i++) {
                List<ItemView> icons = new ArrayList<>();
                for (int k = 0; k < Math.min(SIZES[i], 6); k++) {
                    icons.add(ItemView.of(ICONS[(i + k) % ICONS.length]));
                }
                rows.add(new RowItemStrip(NAMES[i]).tag("pack").items(icons).maxIcons(4).count(SIZES[i] + " items"));
            }
            ListComponent<RowItemStrip> list = new ListComponent<>(new Box("rows", 8, 8, 284, 204), 20,
                    RowItemStrip.renderer(row -> row), row -> { });
            list.setItems(rows);
            list.selected(rows.get(0));
            s.add(list);
        });
    }
}
