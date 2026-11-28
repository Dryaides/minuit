package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.TableComponent;
import java.util.List;
import java.util.Map;

/** TableComponent.rowWidgets: a Take button on each row of a shared chest, following sort and scroll. */
public final class TableRowWidgetsDemo implements Demo {
    private static final Map<String, Integer> CHEST = Map.of("minecraft:diamond", 3, "minecraft:iron_ingot", 24,
            "minecraft:oak_log", 64, "minecraft:redstone", 18, "minecraft:bread", 9);

    private static TableComponent<String> chest(int[] taken) {
        TableComponent<String> t = new TableComponent<String>(new Box("t", 6, 6, 228, 112), TableComponent.ITEM_ROW)
                .itemColumn("Item", ItemView::of)
                .column("Count", c -> c.text(n -> String.valueOf(CHEST.get(n))).fixed(40).align(TableComponent.Align.RIGHT))
                .column("", c -> c.fixed(44))
                .rowWidgets((item, index, row) -> List.<BaseComponent>of(
                        new ButtonComponent(new Box("take" + index, row.x() + row.w() - 42, row.y() + 1, 38, row.h() - 2),
                                "Take", () -> taken[0]++)));
        t.setItems(List.of("minecraft:diamond", "minecraft:iron_ingot", "minecraft:oak_log", "minecraft:redstone",
                "minecraft:bread"));
        return t;
    }

    @Override
    public void states(Stage stage) {
        stage.state("a button per row", 240, 124, s -> s.add(chest(new int[1])));
        stage.state("hover a row button", 240, 124, s -> {
            s.add(chest(new int[1]));
            s.move(206, 30);
        });
    }
}
