package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.TreeComponent;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** TreeComponent's tag, mark and icon role: a quest log with levels, the tracked quest marked, failed ones in red. */
public final class TreeTagsDemo implements Demo {
    private static final Map<String, List<String>> CHILDREN = Map.of(
            "Main story", List.of("Light the beacon", "Find the stronghold", "Defeat the dragon"),
            "Village", List.of("Cure the zombie villager", "Protect the iron farm"));
    private static final Map<String, String> LEVEL = Map.of("Light the beacon", "Lv 8", "Find the stronghold", "Lv 14",
            "Defeat the dragon", "Lv 30", "Cure the zombie villager", "Lv 5", "Protect the iron farm", "Lv 6");
    private static final Set<String> DONE = Set.of("Light the beacon");
    private static final Set<String> FAILED = Set.of("Protect the iron farm");

    private static TreeComponent<String> log(Box box) {
        TreeComponent<String> tree = new TreeComponent<String>(box, List.of("Main story", "Village"),
                n -> CHILDREN.getOrDefault(n, List.of()), n -> n)
                .icon(n -> CHILDREN.containsKey(n) ? Icon.FOLDER : DONE.contains(n) ? Icon.CHECK : FAILED.contains(n) ? Icon.CLOSE : Icon.DOT)
                .iconRole(n -> DONE.contains(n) ? Palette.Role.GOOD : FAILED.contains(n) ? Palette.Role.BAD : null)
                .tag(n -> LEVEL.get(n))
                .marked(n -> n.equals("Find the stronghold"));
        tree.expandAll();
        return tree;
    }

    @Override
    public void states(Stage stage) {
        stage.state("quest log", 220, 100, s -> s.add(log(new Box("t", 6, 6, 208, 88))));
        stage.state("narrow, label cut before the tag", 140, 100, s -> s.add(log(new Box("t", 6, 6, 128, 88))));
    }
}
