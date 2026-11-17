package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.DialogueComponent;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.ItemView;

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

    @Override
    public void states(Stage stage) {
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
