package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.AccordionComponent;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.CardComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.DrawerComponent;
import dev.dryaides.minuit.widget.Effect;
import dev.dryaides.minuit.widget.Effects;
import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.widget.GridComponent;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.widget.On;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.ScrollComponent;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.widget.SlotComponent;
import dev.dryaides.minuit.widget.SurfaceSide;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.WindowComponent;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.showcase.SiteScenes;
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

    private static int windowKeys;

    /** A drawer open on a card as its content; the pointer is on the card, or in the corner. */
    private static void drawerCard(Scene s, boolean hovered) {
        CardComponent c = new CardComponent(new Box("c", 0, 0, 0, 40)).title("Hover me").text("It rises two pixels.");
        DrawerComponent d = s.add(new DrawerComponent(new Box("area", 0, 0, W, 110), SurfaceSide.RIGHT, 150).title("Details").content(c));
        d.open(s.panel());
        s.waitMs(300);
        if (hovered) {
            s.move(c.x() + 20, c.y() + 10);
        } else {
            s.move(4, 4);
        }
        s.waitMs(200);
    }

    /** An open accordion block whose card starts at the top edge of the block's clip, hovered or not. */
    private static void accordionCard(Scene s, boolean hovered) {
        CardComponent c = new CardComponent(new Box("c", 0, 0, 150, 30)).title("Hover me").text("It rises.");
        AccordionComponent a = s.add(new AccordionComponent(new Box("a", 8, 8, 184, 70), AccordionComponent.Mode.MULTIPLE));
        a.item("Flush card", "").add(c, 0, -3);
        a.setOpen(0, true);
        s.waitMs(300);
        if (hovered) {
            s.move(c.x() + 20, c.y() + 10);
        } else {
            s.move(4, 80);
        }
        s.waitMs(200);
    }

    /**
     * A window whose second page (a card filling it) glides in, so the content clip is open, 100 ms into the 170 ms
     * glide with the lift done. The card box equals the page, so it is flush with the clip on every side.
     */
    private static void windowCard(Scene s, float scale, boolean hovered) {
        PanelComponent first = new SiteScenes.Plain(s.theme(), 0, 0, 120, 50, null);
        PanelComponent next = new SiteScenes.Plain(s.theme(), 0, 0, 120, 50, null) {
            {
                add(new CardComponent(new Box("c", 0, 0, 120, 50)).title("Hover me").text("It rises."));
            }
        };
        WindowComponent win = new WindowComponent("minuit_demo:effects/" + windowKeys++, first, new Box("w", 8, 8, 0, 0))
                .title("Room").defaultScale(scale);
        s.add(win);
        s.move(215, 125);
        win.page(next, Slide.RIGHT);
        s.move(hovered ? win.x() + win.w() / 2 : 215, hovered ? win.y() + win.h() / 2 : 125);
        s.waitMs(100);
        s.settle(0);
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

        stage.state("custom widget hover outline", W, 50, s -> {
            s.add(tile("Outlined on hover")).effect(On.HOVER, Effects.outline(1));
            s.move(40, 24);
            s.waitMs(200);
        });

        stage.state("custom widget hover outline in the accent colour", W, 50, s -> {
            s.add(tile("Accent outline")).effect(On.HOVER, Effects.outline(2).color(Palette.Role.ACCENT));
            s.move(40, 24);
            s.waitMs(200);
        });

        stage.state("outline half way at 16 ms", W, 50, s -> {
            s.add(tile("Fading in")).effect(On.HOVER, Effects.outline(1));
            s.move(40, 24);
            s.settle(16);
        });

        stage.state("custom widget hover glow", W, 50, s -> {
            s.add(tile("Glows on hover")).effect(On.HOVER, Effects.glow(3));
            s.move(40, 24);
            s.waitMs(200);
        });

        stage.state("button hover glow", W, 40, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 10, 100, 20), "Glows", () -> { })).effect(On.HOVER, Effects.glow(2));
            s.move(40, 20);
            s.waitMs(200);
        });

        stage.state("glowing widget at the left of a scroll box not cut", W, 70, s -> {
            ScrollComponent box = s.add(new ScrollComponent(new Box("sc", 8, 10, 184, 52)));
            box.add(new Tile(new Box("t", 8, 10, 150, 24), "Glows past the edge")).effect(On.HOVER, Effects.glow(3));
            box.add(new Tile(new Box("u", 8, 40, 150, 24), "Below"));
            s.move(40, 22);
            s.waitMs(200);
        });

        stage.state("card hover grow", W, 70, s -> {
            s.add(new CardComponent(new Box("c", 12, 14, 176, 40)).title("Grows").text("Its words stay put."))
                    .effect(On.HOVER, Effects.grow(2));
            s.move(40, 30);
            s.waitMs(200);
        });

        stage.state("card grow at 16 ms", W, 70, s -> {
            s.add(new CardComponent(new Box("c", 12, 14, 176, 40)).title("Grows").text("Its words stay put."))
                    .effect(On.HOVER, Effects.grow(2));
            s.move(40, 30);
            s.settle(16);
        });

        stage.state("bouncy lift past its end at 112 ms", W, 62, s -> {
            s.add(card()).motionStyle(MotionStyle.BOUNCY);
            s.move(40, 30);
            s.settle(112);
        });

        stage.state("bouncy lift settled", W, 62, s -> {
            s.add(card()).motionStyle(MotionStyle.BOUNCY);
            s.move(40, 30);
            s.waitMs(300);
        });

        stage.state("bouncy grow past its end at 112 ms", W, 70, s -> {
            s.add(new CardComponent(new Box("c", 12, 14, 176, 40)).title("Grows").text("Its words stay put."))
                    .effect(On.HOVER, Effects.grow(2)).motionStyle(MotionStyle.BOUNCY);
            s.move(40, 30);
            s.settle(112);
        });

        stage.state("grid with the hovered cell outlined", W, 82, s -> {
            s.add(new GridComponent<String>(new Box("g", 8, 10, 184, 0), 3, 30, 4, 4,
                    List.of("Lake", "Ridge", "Dune", "Mesa", "Fjord", "Delta"),
                    (d, t, item, c, hov, sel) -> cell(d, t, item, c), (String x) -> { }))
                    .cellEffect(On.HOVER, Effects.outline(1));
            s.move(100, 24);
            s.waitMs(200);
        });

        stage.state("shake at 30 ms", W, 50, s -> {
            s.add(tile("Wrong code")).fire(Effects.shake(2));
            s.move(150, 40);
            s.settle(30);
        });

        stage.state("shake at 90 ms", W, 50, s -> {
            s.add(tile("Wrong code")).fire(Effects.shake(2));
            s.move(150, 40);
            s.settle(90);
        });

        stage.state("shake reduced motion", W, 50, s -> {
            Tile t = s.add(tile("Wrong code"));
            t.motionStyle(MotionStyle.NONE);
            t.fire(Effects.shake(2));
            s.move(150, 40);
            s.settle(30);
        });

        stage.state("pulse at 200 ms", W, 50, s -> {
            s.add(tile("Saved")).fire(Effects.pulse(4));
            s.move(150, 40);
            s.settle(200);
        });

        stage.state("fired glow at 45 ms", W, 50, s -> {
            s.add(tile("New")).fire(Effects.glow(3).ms(180));
            s.move(150, 40);
            s.settle(45);
        });

        stage.state("card inside a drawer, inset by its padding, hovered", W, 110, s -> drawerCard(s, true));
        stage.state("card inside a drawer, inset by its padding, not hovered", W, 110, s -> drawerCard(s, false));

        stage.state("card flush with an open accordion block top hovered", W, 86, s -> accordionCard(s, true));
        stage.state("card flush with an open accordion block top not hovered", W, 86, s -> accordionCard(s, false));

        stage.state("card flush with a window page edge hovered mid glide", 220, 130, s -> windowCard(s, 1F, true));
        stage.state("card flush with a window page edge not hovered mid glide", 220, 130, s -> windowCard(s, 1F, false));
        stage.state("card flush with a window page edge hovered mid glide at scale 1.5", 220, 130, s -> windowCard(s, 1.5F, true));
        stage.state("card flush with a window page edge not hovered mid glide at scale 1.5", 220, 130, s -> windowCard(s, 1.5F, false));

        stage.state("bouncy card hover at 120 ms flush with a scroll box top", W, 70, s -> {
            ScrollComponent box = s.add(new ScrollComponent(new Box("sc", 8, 10, 184, 52)));
            box.add(new CardComponent(new Box("c", 12, 10, 150, 40)).title("Hover me").text("It rises."))
                    .motionStyle(MotionStyle.BOUNCY);
            s.move(40, 22);
            s.settle(120);
        });

        stage.state("no effects", W, 50, s -> {
            s.add(new Tile(new Box("t", 8, 10, 120, 28), "Stays still"));
            s.move(40, 24);
            s.waitMs(200);
        });
    }
}
