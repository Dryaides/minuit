package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.EmptyStateComponent;
import dev.dryaides.minuit.widget.FullScreen;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.widget.RowCard;
import dev.dryaides.minuit.draw.RoundShapes;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.widget.TitleCountComponent;
import dev.dryaides.minuit.widget.ToggleGroupComponent;
import dev.dryaides.minuit.widget.ToggleGroupComponent.Mode;
import java.util.List;
import java.util.Set;

/**
 * Just Replay's replay list and pause-menu buttons rebuilt from minuit components with made-up replays, to show
 * his screens under the smooth "justreplay" theme and under any other theme a player picks. The screens sit on a
 * stand-in for the blurred world under minuit's full-screen dim, as {@link FullScreen.Look#blur} draws in game.
 */
public final class JustReplayDemo implements Demo {
    private static final int W = 320;
    private static final int H = 232;

    private record Replay(String name, String date, String length, String size) { }

    private static final List<Replay> REPLAYS = List.of(
            new Replay("Castle build, day 3", "2026-11-17 21:04", "12:40", "38.2 MB"),
            new Replay("Ender dragon fight", "2026-11-15 18:22", "6:05", "21.7 MB"),
            new Replay("Nether highway", "2026-11-12 14:51", "3:12", "9.4 MB"),
            new Replay("Server event, spleef", "2026-11-09 20:30", "25:58", "77.0 MB"));

    @Override
    public void states(Stage stage) {
        stage.state("replay list, one selected", W, H, s -> list(s, REPLAYS));
        stage.state("replay list, empty", W, H, s -> list(s, List.of()));
        stage.state("pause-menu buttons", 260, 36, s -> {
            world(s, 260, 36);
            s.add(new ButtonComponent(new Box("rec", 8, 8, 118, 20), "Start recording", () -> { })
                    .icon(Icon.DOT).role(ButtonComponent.Role.DESTRUCTIVE));
            s.add(new ButtonComponent(new Box("save", 134, 8, 118, 20), "Save last 5 min", () -> { })
                    .icon(Icon.SAVE));
        });
    }

    /** Soft sky, foliage and grass blobs under the full-screen dim: what the blurred world reads as behind a screen. */
    private static void world(Scene s, int w, int h) {
        s.noSurface();
        s.keepHeight();
        s.paint((d, t) -> {
            for (int y = 0; y < h; y++) {
                float k = y / (float) Math.max(1, h - 1);
                d.fill(0, y, w, y + 1, mix(0xFF7FA8D6, 0xFF4F7A45, k));
            }
            RoundShapes.fill(d, -w / 8, -h / 6, w / 2, h / 2, h / 4F, 0x90D9A3C8);
            RoundShapes.fill(d, w * 5 / 8, -h / 8, w / 2, h * 3 / 5, h / 4F, 0x80C892B8);
            RoundShapes.fill(d, w / 4, h * 2 / 3, w / 2, h / 2, h / 4F, 0x703F2E24);
            int dim = Math.round(FullScreen.DIM_DEFAULT * 2.55F);
            d.fill(0, 0, w, h, dim << 24 | 0x060A10);
        });
    }

    private static int mix(int a, int b, float k) {
        int out = 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int ca = a >> shift & 0xFF;
            int cb = b >> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * k) << shift;
        }
        return out;
    }

    private static void list(Scene s, List<Replay> replays) {
        world(s, W, H);
        s.add(new TitleCountComponent(new Box("title", 8, 6, 200, 12), "Replays")
                .icon(Icon.FILM).count(replays.size() + " replays").onScreen(true));

        s.add(new ToggleGroupComponent(new Box("sort", 8, 22, 120, 18),
                List.of("Date", "Name", "Size"), Mode.SINGLE, Set.of(0), on -> { }));
        s.add(new TextFieldComponent(new Box("search", 136, 22, W - 144, 18), "", t -> { })
                .placeholder("Search replays").leadingIcon(Icon.SEARCH));

        Box area = new Box("rows", 8, 46, W - 16, H - 46 - 32);
        boolean empty = replays.isEmpty();
        if (empty) {
            s.add(new EmptyStateComponent(area, "")
                    .text("No replay yet. Press F8 in game to record one.")
                    .icon(Icon.FILM).card(true));
        } else {
            ListComponent<Replay> rows = new ListComponent<>(area, 24,
                    RowCard.renderer(r -> new RowCard(r.name()).icon(Icon.FILM)
                            .subtitle(r.date() + "  " + r.length()).badge(r.size())),
                    r -> { });
            rows.setItems(replays);
            rows.selected(replays.get(0));
            s.add(rows);
        }

        ButtonComponent open = new ButtonComponent(new Box("open", 0, 0, 0, 0), "Open", () -> { })
                .icon(Icon.PLAY).role(ButtonComponent.Role.PRIMARY).disabled(empty, "Pick a replay");
        ButtonComponent rename = new ButtonComponent(new Box("rename", 0, 0, 0, 0), "Rename", () -> { })
                .icon(Icon.PENCIL).disabled(empty, "Pick a replay");
        ButtonComponent delete = new ButtonComponent(new Box("delete", 0, 0, 0, 0), "Delete", () -> { })
                .icon(Icon.TRASH).role(ButtonComponent.Role.DESTRUCTIVE).disabled(empty, "Pick a replay");
        ButtonComponent folder = new ButtonComponent(new Box("folder", 0, 0, 0, 0), "Open folder", () -> { })
                .icon(Icon.FOLDER);
        ButtonComponent back = new ButtonComponent(new Box("back", 0, 0, 0, 0), "Back", () -> { }).icon(Icon.BACK);
        ButtonComponent.fitRow(new Box("buttons", 8, H - 26, W - 16, 20), 4, open, rename, delete, folder, back);
        for (ButtonComponent b : List.of(open, rename, delete, folder, back)) {
            s.add(b);
        }
    }
}
