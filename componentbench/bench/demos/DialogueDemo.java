package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.DialogueComponent;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.ItemView;

/** An NPC talking: the text typing in, then answers to pick, one seen, one locked. */
public final class DialogueDemo implements Demo {
    private static final int W = 260;
    private static final int H = 120;

    private static DialogueComponent smith(Box box) {
        return new DialogueComponent(box).speaker("Sunny").skin(Mc.skin("Sunny"))
                .text("The mine collapsed last night.\nIf you bring me 12 iron ingots, I can shore it up before the next storm.");
    }

    private static DialogueComponent withAnswers(Box box) {
        return smith(box).reveal(0)
                .choice(ItemView.of("minecraft:iron_ingot"), "I will bring the iron.", () -> { })
                .choice("What happened down there?", () -> { })
                .choice("Can I pay in emeralds instead?", () -> { })
                .seen(1, true)
                .disabled(2, true, "You have no emeralds");
    }

    /** Turns the pages as a player's clicks would, up to the last one, where the answers show. */
    static DialogueComponent toAnswers(DialogueComponent d) {
        for (int i = 0; i < 8 && !d.choosing() && d.advance(); i++) {
            // each advance shows the whole page or turns to the next
        }
        return d;
    }


    private static final String LONG = "La mine s'est effondrée cette nuit, juste sous la forge.\n"
            + "Apporte-moi douze lingots de fer et du bois de chêne, et je pourrai étayer les galeries avant "
            + "la prochaine tempête. Fais vite.";

    private static final int SHORT_H = 76;

    private static void pageOf(Stage stage, int keep, int page) {
        stage.state("keepLines " + keep + ", page " + page, W, SHORT_H, s -> {
            DialogueComponent d = s.add(new DialogueComponent(new Box("d", 8, 8, W - 16, SHORT_H - 16)).speaker("Sunny")
                    .skin(Mc.skin("Sunny")).keepLines(keep).text(LONG).reveal(0));
            for (int i = 1; i < page; i++) {
                d.advance();
            }
        });
    }

    /** The same words with the author's page break after the first sentence. */
    private static final String BROKEN = "La mine s'est effondrée cette nuit, juste sous la forge.\f"
            + "Apporte-moi douze lingots de fer et du bois de chêne, et je pourrai étayer les galeries avant "
            + "la prochaine tempête. Fais vite.";

    /** The words after {@code clicks} clicks; a click turns a page, or with fixed pages first scrolls a view. */
    private static void clicked(Stage stage, String name, boolean fixed, int clicks) {
        stage.state(name, W, SHORT_H, s -> {
            DialogueComponent d = s.add(new DialogueComponent(new Box("d", 8, 8, W - 16, SHORT_H - 16)).speaker("Sunny")
                    .skin(Mc.skin("Sunny")).fixedPages(fixed).text(BROKEN).reveal(0).onContinue(() -> { }));
            for (int i = 0; i < clicks; i++) {
                d.advance();
            }
        });
    }

    @Override
    public void states(Stage stage) {
        for (int keep = 1; keep <= 2; keep++) {
            for (int page = 1; page <= keep + 1; page++) {
                pageOf(stage, keep, page);
            }
        }
        clicked(stage, "manual break, page 1", false, 0);
        clicked(stage, "manual break, page 2", false, 1);
        clicked(stage, "fixed pages, long page 2 at its top", true, 1);
        clicked(stage, "fixed pages, long page 2 scrolled to its end", true, 2);
        stage.state("text typing in", W, H, s -> {
            s.add(smith(new Box("d", 8, 8, W - 16, H - 16)).reveal(30));
            s.settle(700);
        });
        stage.state("answers", W, H, s -> toAnswers(s.add(withAnswers(new Box("d", 8, 8, W - 16, H - 16)))));
        stage.state("cursor on the next answer", W, H, s -> {
            DialogueComponent d = toAnswers(s.add(withAnswers(new Box("d", 8, 8, W - 16, H - 16))));
            s.focus(d);
            s.key(InputKey.DOWN);
        });
    }
}
