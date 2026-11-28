package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.AlertComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.SliderComponent;
import dev.dryaides.minuit.widget.ToggleComponent;
import dev.dryaides.minuit.widget.WindowComponent;
import dev.dryaides.minuit.internal.showcase.SiteScenes;
import java.util.List;

/** WindowComponent's banner, its row of trailing widgets on the tab strip, and moving it from empty space. */
public final class WindowBannerDemo implements Demo {
    private static final int W = 240;
    private static final int H = 150;
    private static int keys;

    private static PanelComponent page(Scene s, int index) {
        return new SiteScenes.Plain(s.theme(), 0, 0, 180, 64, null) {
            {
                if (index == 0) {
                    add(new ToggleComponent(new Box("ready", 6, 8, 160, 12), "Ready", false, v -> { }));
                    add(new SliderComponent(new Box("size", 6, 28, 160, 14), 2, 8, 4, v -> { }));
                } else {
                    add(new ToggleComponent(new Box("pvp", 6, 8, 160, 12), "Friendly fire", false, v -> { }));
                    add(new ToggleComponent(new Box("keep", 6, 26, 160, 12), "Keep inventory", true, v -> { }));
                }
            }
        };
    }

    private static WindowComponent window(Scene s) {
        WindowComponent win = new WindowComponent("minuit_demo:window_banner/" + keys++, page(s, 0), new Box("w", 8, 8, 0, 0))
                .title("Room");
        win.tabs(List.of("Lobby", "Rules"), 0, i -> page(s, i));
        return win;
    }

    @Override
    public void states(Stage stage) {
        stage.state("banner with a button", W, H, s -> {
            WindowComponent win = window(s);
            win.banner(AlertComponent.Variant.INFO, "You are in room Alpha",
                    new ButtonComponent(new Box("leave", 0, 0, 0, 12), "Leave", () -> { }));
            s.add(win);
        });
        stage.state("title colour and icon", W, H, s -> {
            WindowComponent win = window(s);
            win.banner(AlertComponent.Variant.WARNING, "Server restarts in 5 minutes");
            win.bannerTitleColour(0xFFE0A030).bannerIcon(dev.dryaides.minuit.draw.IconArt.item("minecraft:clock"));
            s.add(win);
        });
        stage.state("invitation, two buttons", W, H, s -> {
            WindowComponent win = window(s);
            win.banner(AlertComponent.Variant.SUCCESS, "Invitation from Steve to his realm",
                    new ButtonComponent(new Box("yes", 0, 0, 0, 12), "Accept", () -> { }),
                    new ButtonComponent(new Box("no", 0, 0, 0, 12), "Decline", () -> { }));
            s.add(win);
        });
        stage.state("help and share on the tab row", W, H, s -> {
            WindowComponent win = window(s);
            win.tabTrailingRow(
                    new ButtonComponent(new Box("help", 0, 0, 14, 12), "?", () -> { }).tooltip("Help"),
                    new ButtonComponent(new Box("share", 0, 0, 14, 12), "", () -> { }).icon(Icon.SHARE).tooltip("Share the room code"));
            s.add(win);
        });
        stage.state("dragged from empty space", W, H, s -> {
            WindowComponent win = window(s).dragAnywhere(true);
            s.add(win);
            s.drag(170, 90, 196, 110);
        });
    }
}
