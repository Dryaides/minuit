package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.CheckboxComponent;
import dev.dryaides.minuit.widget.CoordinatesFieldComponent;
import dev.dryaides.minuit.widget.DescriptionListComponent;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.PageStackComponent;
import dev.dryaides.minuit.draw.Picture;
import dev.dryaides.minuit.widget.PictureComponent;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.widget.SliderComponent;
import dev.dryaides.minuit.widget.StatusBarComponent;
import dev.dryaides.minuit.widget.TextComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import java.util.List;

/**
 * A phone on the bench: a spawn app (entity field with inline completion, amount slider, name field, coordinates,
 * action row), an entity list, a result page and a settings page in a page stack, with back, home and forward on
 * the phone's chin. The phone body is drawn here on purpose, as decor each mod draws; the status bar is a
 * StatusBarComponent.
 */
public final class PhoneDemo implements Demo {
    private static final int W = 164;
    private static final int H = 252;
    private static final int SX = 16;
    private static final int SW = 132;
    private static final int ROW = 18;
    private static final int GREEN = 0xFF6FA64A;
    private static final int BODY = 0xFF141414;
    private static final int SCREEN = 0xFF3A3A3A;

    private static final List<String> ENTITIES = List.of("Piglin", "Pig", "Pillager", "Phantom", "Parrot", "Panda",
            "Creeper", "Zombie", "Skeleton", "Villager");

    private static final class Phone {
        final Scene s;
        final PageStackComponent pages;

        TextFieldComponent entity;
        SliderComponent amount;
        TextFieldComponent name;
        CoordinatesFieldComponent coords;
        DescriptionListComponent facts;
        TextComponent resultTitle;

        Phone(Scene s) {
            this.s = s;
            s.paint(Phone::body);
            pages = s.add(new PageStackComponent(new Box("screen", 14, 34, W - 28, 182)));
            spawnPage();
            listPage();
            resultPage();
            settingsPage();
            chin();
            s.add(new StatusBarComponent(new Box("status", 14, 24, W - 28, 10))
                    .left(StatusBarComponent.icon(Icon.SIGNAL))
                    .center("14:00")
                    .right(StatusBarComponent.icon(Icon.TERMINAL), StatusBarComponent.meter(() -> 0.8))
                    .ink(0xFFFFFFFF).meterFill(GREEN));
        }

        /** Body and screen. A few drawn lines: the phone frame is decor, not a kit component. */
        static void body(dev.dryaides.minuit.draw.Draw d, dev.dryaides.minuit.theme.Theme th) {
            Shapes.rounded(d, 4, 4, W - 8, H - 8, 12, 0xFF000000);
            Shapes.rounded(d, 6, 6, W - 12, H - 12, 10, BODY);
            Shapes.rounded(d, 104, 9, 30, 6, 3, 0xFF000000);
            Shapes.rounded(d, 12, 22, W - 24, 196, 2, 0xFF000000);
            d.fill(14, 24, W - 14, 216, SCREEN);
        }

        TextComponent plate(String page, String text, int y) {
            return pages.add(page, new TextComponent(new Box("plate", SX, y, SW, 16), text).plate(GREEN));
        }

        <C extends BaseComponent> C on(String page, C widget) {
            return pages.add(page, widget);
        }

        void spawnPage() {
            plate("spawn", "Entity to spawn:", 38);
            entity = on("spawn", new TextFieldComponent(new Box("entity", SX, 58, SW, ROW), "Piglin", t -> { })
                    .placeholder("Entity").completions(() -> ENTITIES));
            on("spawn", new ButtonComponent(new Box("list", SX, 80, 54, 16), "List", () -> pages.show("list")).tint(GREEN)
                    .icon(Icon.CARET));
            amount = on("spawn", new SliderComponent(new Box("amount", SX, 99, SW, 14 + SliderComponent.ABOVE), 1, 64, 1,
                    v -> { }).label(v -> "Amount: " + v).labelAbove(true));
            plate("spawn", "Entity info:", 128);
            name = on("spawn", new TextFieldComponent(new Box("name", SX, 150, SW, ROW), "", t -> { }).placeholder("Name"));
            coords = on("spawn", new CoordinatesFieldComponent(new Box("pos", SX, 172, SW - 20, 16), v -> { })
                    .yRange(-64, 320));
            coords.value(new CoordinatesFieldComponent.Value(-45, 64, -125, false));
            on("spawn", new PictureComponent(new Box("world", SX + SW - 18, 172, 18, 16),
                    Picture.of(Shots.image("maps/estuary.png", 320, 180)).size(18, 16)));
            Icon[] glyphs = {Icon.TARGET, Icon.PIN, Icon.GLOBE, Icon.EYE};
            for (int i = 0; i < glyphs.length; i++) {
                on("spawn", new ButtonComponent(new Box("tool" + i, SX + i * 20, 192, 18, 18), "", () -> { })
                        .role(ButtonComponent.Role.SECONDARY).icon(glyphs[i]));
            }
            on("spawn", new ButtonComponent(new Box("spawn", SX + 82, 192, SW - 82, 18), "Spawn", this::spawn).tint(GREEN));
        }

        /** The entity list as a page of its own: a pick fills the field and goes back. */
        void listPage() {
            plate("list", "Pick an entity", 38);
            for (int i = 0; i < 8; i++) {
                String who = ENTITIES.get(i);
                on("list", new ButtonComponent(new Box("pick" + i, SX, 58 + i * 19, SW, 17), who, () -> {
                    entity.setText(who);
                    pages.back();
                }));
            }
        }

        void resultPage() {
            resultTitle = on("result", new TextComponent(new Box("done", SX, 42, SW, 12), "Spawned")
                    .heading(dev.dryaides.minuit.theme.Heading.SECTION));
            facts = on("result", new DescriptionListComponent(new Box("facts", SX, 60, SW, 0)));
            on("result", new ButtonComponent(new Box("again", SX, 192, SW, 18), "Spawn another", pages::home).tint(GREEN));
        }

        void settingsPage() {
            plate("settings", "Settings", 38);
            on("settings", new SliderComponent(new Box("bright", SX, 60, SW, 14 + SliderComponent.ABOVE), 0, 100, 80,
                    v -> { }).step(5).label(v -> "Brightness: " + v + "%").labelAbove(true));
            on("settings", new CheckboxComponent(new Box("silent", SX, 92, SW, 14), "Silent mode", true, on -> { }));
            on("settings", new CheckboxComponent(new Box("wifi", SX, 110, SW, 14), "Wi-Fi", true, on -> { }));
            on("settings", new CheckboxComponent(new Box("night", SX, 128, SW, 14), "Night shift", false, on -> { }));
        }

        /** Back and home walk the stack's history; forward opens the settings, as the reference's right key does. */
        void chin() {
            s.add(new ButtonComponent(new Box("back", 52, 224, 18, 18), "", pages::back)
                    .role(ButtonComponent.Role.SECONDARY).icon(Icon.PREV));
            s.add(new ButtonComponent(new Box("home", 73, 224, 18, 18), "", pages::home)
                    .role(ButtonComponent.Role.SECONDARY).icon(Icon.DOT));
            s.add(new ButtonComponent(new Box("forward", 94, 224, 18, 18), "", () -> pages.show("settings"))
                    .role(ButtonComponent.Role.SECONDARY).icon(Icon.NEXT));
        }

        void spawn() {
            String who = entity.text().isEmpty() ? "Piglin" : entity.text();
            facts.row("Entity", who).row("Amount", String.valueOf(amount.value()))
                    .row("Name", name.text().isEmpty() ? "none" : name.text())
                    .row("At", coords.value().command());
            facts.h(facts.naturalHeight());
            pages.show("result");
        }
    }

    @Override
    public void states(Stage stage) {
        stage.state("spawn app", W, H, s -> {
            Phone p = new Phone(s);
            p.entity.setText("Pi");
            s.focus(p.pages);
            p.entity.focused(true);
            s.waitMs(200);
        });

        stage.state("entity list open", W, H, s -> {
            Phone p = new Phone(s);
            p.pages.show("list");
            s.waitMs(200);
        });

        stage.state("amount dragged", W, H, s -> {
            Phone p = new Phone(s);
            int ty = p.amount.y() + SliderComponent.ABOVE + 7;
            s.move(0, 0);
            s.press(p.amount.x() + p.amount.w() * 2 / 3, ty);
            s.release(p.amount.x() + p.amount.w() * 2 / 3, ty);
            s.waitMs(200);
        });

        stage.state("spawned page", W, H, s -> {
            Phone p = new Phone(s);
            s.focus(p.pages);
            p.name.focused(true);
            s.type("Bob");
            p.spawn();
            s.waitMs(200);
        });

        stage.state("settings page", W, H, s -> {
            Phone p = new Phone(s);
            p.pages.show("settings");
            s.waitMs(200);
        });

        stage.state("back from settings", W, H, s -> {
            Phone p = new Phone(s);
            p.pages.show("settings");
            p.pages.back();
            s.waitMs(200);
        });
    }
}
