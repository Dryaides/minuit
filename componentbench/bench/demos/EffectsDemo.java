package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.ButtonComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.CardComponent;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Effect;
import dev.dryaides.minuit.Effects;
import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.GridComponent;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.ListComponent;
import dev.dryaides.minuit.On;
import dev.dryaides.minuit.ScrollComponent;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.SlotComponent;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.internal.HostState;
import java.util.List;

/**
 * Hover effects through {@link BaseComponent#effect}. The bench steps 16 ms a frame: a lift of 2 px over 90 ms
 * ease-out cubic is 0 px at 0 ms, 1 px at 16 ms (0.89) and 2 px at 48 ms (1.80); falling, 1 px at 32 ms (0.54).
 * The appear and disappear states run a linear fade over 160 ms, so half way is 80 ms at half opacity.
 */
public final class EffectsDemo implements Demo {
    private static final int W = 200;

    /** A mod's own widget: a panel and a word. It writes no draw code for its effect. */
    private static final class Tile extends BaseComponent {
        private final String label;

        Tile(Box box, String label) {
            super(box);
            this.label = label;
        }

        @Override
        protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
            t.frame().panel(d, t.palette(), x, y, w, h);
            d.text(label, x + 6, y + (h - 8) / 2, t.palette().text());
        }
    }

    /** The same tile rising 2 px on hover by its own drawing, with no bleed declared: the clip cuts it. */
    private static final class SelfLiftTile extends BaseComponent {
        SelfLiftTile(Box box) {
            super(box);
        }

        @Override
        protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
            int top = hovered ? y - 2 : y;
            t.frame().panel(d, t.palette(), x, top, w, h);
            d.text("No bleed declared", x + 6, top + (h - 8) / 2, t.palette().text());
        }
    }

    /** A fade over 160 ms, linear: opacity 0.5 at 80 ms. */
    private static Effect halfAt80() {
        return Effects.fade().ms(160).easing(Glide.Easing.LINEAR);
    }

    private static Tile tile(String label) {
        return new Tile(new Box("t", 8, 10, 120, 28), label);
    }

    private static void cell(Draw d, Theme t, String item, Box cell) {
        t.frame().section(d, t.palette(), cell.x(), cell.y(), cell.w(), cell.h());
        d.text(item, cell.x() + 4, cell.y() + (cell.h() - 8) / 2, t.palette().text());
    }

    private static CardComponent card() {
        return new CardComponent(new Box("c", 8, 10, 184, 44)).title("Hover me").text("It rises two pixels.");
    }

    @Override
    public void states(Stage stage) {
        stage.state("lift at 0 ms", W, 62, s -> {
            s.add(card());
            s.move(40, 30);
            s.settle(0);
        });

        stage.state("lift at 16 ms", W, 62, s -> {
            s.add(card());
            s.move(40, 30);
            s.settle(16);
        });

        stage.state("lift at 48 ms", W, 62, s -> {
            s.add(card());
            s.move(40, 30);
            s.settle(48);
        });

        stage.state("lift out at 32 ms", W, 62, s -> {
            s.add(card());
            s.move(40, 30);
            s.waitMs(200);
            s.move(40, 4);
            s.settle(32);
        });

        stage.state("pressed card drops", W, 62, s -> {
            s.add(card().onClick(() -> { }));
            s.move(40, 30);
            s.waitMs(200);
            s.press(40, 30);
            s.settle(200);
        });

        stage.state("card effect removed", W, 62, s -> {
            s.add(card().effect(On.HOVER));
            s.move(40, 30);
            s.waitMs(200);
        });

        stage.state("custom widget hover lift", W, 50, s -> {
            s.add(new Tile(new Box("t", 8, 10, 120, 28), "Lifts by one call")).effect(On.HOVER, Effects.lift(2));
            s.move(40, 24);
            s.waitMs(200);
        });

        stage.state("button hover lift", W, 40, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 10, 100, 20), "Lifts", () -> { })).effect(On.HOVER, Effects.lift(1));
            s.move(40, 20);
            s.waitMs(200);
        });

        stage.state("button pressed", W, 40, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 10, 100, 20), "Held", () -> { }))
                    .effect(On.HOVER, Effects.lift(1)).effect(On.PRESS, Effects.tint(0.8F).ms(0));
            s.move(40, 20);
            s.waitMs(200);
            s.press(40, 20);
            s.settle(200);
        });

        stage.state("slot hover lift", W, 40, s -> {
            s.add(new SlotComponent(new Box("s", 8, 10, 18, 18)).item(ItemView.of("minecraft:sand", 3)))
                    .effect(On.HOVER, Effects.lift(1));
            s.move(16, 18);
            s.waitMs(200);
        });

        stage.state("slot selected", W, 40, s -> {
            s.add(new SlotComponent(new Box("s", 8, 10, 18, 18)).item(ItemView.of("minecraft:sand", 3)).marked(true))
                    .effect(On.SELECTED, Effects.lift(1), Effects.tint(0.5F));
            s.move(150, 30);
            s.waitMs(200);
        });

        stage.state("lifted widget at the top of a scroll box not cut", W, 70, s -> {
            ScrollComponent box = s.add(new ScrollComponent(new Box("sc", 8, 10, 184, 52)));
            box.add(new Tile(new Box("t", 12, 10, 150, 24), "Lifts past the edge")).effect(On.HOVER, Effects.lift(2));
            box.add(new Tile(new Box("u", 12, 40, 150, 24), "Below"));
            s.move(40, 22);
            s.waitMs(200);
        });

        stage.state("lifted widget at the top of a scroll box with no bleed declared", W, 70, s -> {
            ScrollComponent box = s.add(new ScrollComponent(new Box("sc", 8, 10, 184, 52)));
            box.add(new SelfLiftTile(new Box("t", 12, 10, 150, 24)));
            box.add(new Tile(new Box("u", 12, 40, 150, 24), "Below"));
            s.move(40, 22);
            s.waitMs(200);
        });

        stage.state("cards filling a scroll box show no scrollbar", W, 80, s -> {
            ScrollComponent box = s.add(new ScrollComponent(new Box("sc", 8, 10, 184, 60)));
            box.add(new CardComponent(new Box("c1", 8, 10, 184, 30)).title("First card"));
            box.add(new CardComponent(new Box("c2", 8, 40, 184, 30)).title("Last card, flush with the bottom"));
            s.move(4, 76);
            s.waitMs(200);
        });

        stage.state("appear at 0 ms", W, 50, s -> {
            s.add(tile("Fades in")).effect(On.APPEAR, halfAt80());
            s.move(150, 40);
            s.settle(0);
        });

        stage.state("appear half way", W, 50, s -> {
            s.add(tile("Fades in")).effect(On.APPEAR, halfAt80());
            s.move(150, 40);
            s.settle(80);
        });

        stage.state("appear ended", W, 50, s -> {
            s.add(tile("Fades in")).effect(On.APPEAR, halfAt80());
            s.move(150, 40);
            s.settle(200);
        });

        stage.state("appear slide half way", W, 50, s -> {
            s.add(tile("Slides up 8 px")).effect(On.APPEAR, halfAt80(),
                    Effects.slide(Slide.DOWN, 8).ms(160).easing(Glide.Easing.LINEAR));
            s.move(150, 40);
            s.settle(80);
        });

        stage.state("appear reduced motion", W, 50, s -> {
            HostState.reducedMotion(true);
            try {
                s.add(tile("At once")).effect(On.APPEAR, halfAt80());
                s.move(150, 40);
            } finally {
                HostState.reducedMotion(false);
            }
            s.settle(0);
        });

        stage.state("disappear half way", W, 50, s -> {
            Tile t = s.add(tile("Fades out"));
            t.effect(On.DISAPPEAR, halfAt80());
            s.move(150, 40);
            s.waitMs(48);
            t.visible(false);
            s.settle(80);
        });

        stage.state("removed after its effect", W, 50, s -> {
            Tile t = s.add(tile("Gone"));
            t.effect(On.DISAPPEAR, halfAt80());
            s.add(new Tile(new Box("u", 136, 10, 56, 28), "Stays"));
            s.move(150, 46);
            s.waitMs(48);
            s.remove(t);
            s.settle(200);
        });

        stage.state("grid with the hovered cell lifted", W, 82, s -> {
            s.add(new GridComponent<String>(new Box("g", 8, 10, 184, 0), 3, 30, 4, 4,
                    List.of("Lake", "Ridge", "Dune", "Mesa", "Fjord", "Delta"),
                    (d, t, item, c, hov, sel) -> cell(d, t, item, c), (String x) -> { }))
                    .cellEffect(On.HOVER, Effects.lift(1));
            s.move(100, 24);
            s.waitMs(200);
        });

        stage.state("list with the hovered row tinted", W, 70, s -> {
            ListComponent<String> l = s.add(new ListComponent<String>(new Box("l", 8, 8, 184, 56), 16,
                    (d, t, item, row, hov, sel) -> d.text(item, row.x() + 4, row.y() + 4, t.palette().text()),
                    (String x) -> { }));
            l.setItems(List.of("Lake", "Ridge", "Dune"));
            l.cellEffect(On.HOVER, Effects.tint(0.5F));
            s.move(60, 30);
            s.waitMs(200);
        });

        stage.state("hovered cell at the top row of a scrolled grid not cut", W, 80, s -> {
            ScrollComponent box = s.add(new ScrollComponent(new Box("sc", 8, 10, 184, 64)));
            box.add(new GridComponent<String>(new Box("g", 12, 10, 184 - ScrollComponent.BAR - 8, 0), 3, 30, 4, 4,
                    List.of("Lake", "Ridge", "Dune", "Mesa", "Fjord", "Delta", "Cove", "Peak", "Moor"),
                    (d, t, item, c, hov, sel) -> cell(d, t, item, c), (String x) -> { }))
                    .cellEffect(On.HOVER, Effects.lift(1));
            s.move(4, 76);
            box.setScroll(34);
            s.move(40, 24);
            s.waitMs(200);
        });

        stage.state("no effects", W, 50, s -> {
            s.add(new Tile(new Box("t", 8, 10, 120, 28), "Stays still"));
            s.move(40, 24);
            s.waitMs(200);
        });
    }
}
