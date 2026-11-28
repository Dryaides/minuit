package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.ContextMenuComponent.Item;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.widget.MenuComponent;
import java.util.ArrayList;
import java.util.List;

/** The menu button: three lines that open a list, driven by scripted input. */
public final class MenuDemo implements Demo {
    private static final int W = 200;
    private static final int H = 130;

    private static MenuComponent menu(Scene s, List<String> log, int x) {
        MenuComponent m = s.add(new MenuComponent(new Box("menu", x, 6, 20, 18), s.panel())
                .items(Item.action("Open", () -> log.add("open")).icon(Icon.FOLDER),
                        Item.action("Save", () -> log.add("save")).icon(Icon.PLUS),
                        Item.separator(),
                        Item.submenu("Recent", Item.action("Survival", () -> log.add("survival")), Item.action("Creative", () -> log.add("creative"))),
                        Item.check("Grid", true, on -> log.add("grid=" + on)),
                        Item.action("Quit", () -> log.add("quit")).icon(Icon.EXIT)));
        m.menu().disabled("Save", true);
        s.fixture(new ButtonComponent(new Box("behind", 120, 70, 60, 20), "Done", () -> log.add("behind")));
        s.caption(() -> String.join(" ", log));
        s.keepHeight();
        return m;
    }

    @Override
    public void states(Stage stage) {
        stage.state("closed", W, H, s -> menu(s, new ArrayList<>(), 6));
        stage.state("hover", W, H, s -> {
            menu(s, new ArrayList<>(), 6);
            s.move(16, 15);
        });
        stage.state("open", W, H, s -> {
            menu(s, new ArrayList<>(), 6);
            s.click(16, 15);
            s.waitMs(150);
        });
        stage.state("item_runs_and_closes", W, H, s -> {
            menu(s, new ArrayList<>(), 6);
            s.click(16, 15);
            s.waitMs(150);
            s.click(30, 36);
        });
        stage.state("submenu", W, H, s -> {
            menu(s, new ArrayList<>(), 6);
            s.click(16, 15);
            s.waitMs(150);
            s.move(30, 70);
            s.waitMs(220);
        });
        stage.state("keys", W, H, s -> {
            menu(s, new ArrayList<>(), 6);
            s.key(InputKey.TAB);
            s.key(InputKey.ENTER);
            s.waitMs(150);
            s.key(InputKey.DOWN);
            s.key(InputKey.DOWN);
        });
        stage.state("click_outside_presses_nothing", W, H, s -> {
            menu(s, new ArrayList<>(), 6);
            s.click(16, 15);
            s.click(150, 80);
        });
        stage.state("disabled", W, H, s -> {
            MenuComponent m = menu(s, new ArrayList<>(), 6);
            m.active(false);
            s.click(16, 15);
        });
        stage.state("menu_stays_in_screen", W, H, s -> {
            menu(s, new ArrayList<>(), 174);
            s.click(184, 15);
            s.waitMs(150);
        });
    }
}
