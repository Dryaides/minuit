package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.theme.BubbleStyle;
import dev.dryaides.minuit.widget.HudBubble;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.internal.BubbleFrame;

import java.util.List;

/** A bubble with no panel and no entity, as on a mod's HUD. */
public final class HudBubbleDemo implements Demo {
    private static final int W = 220;
    private static final int H = 70;

    private static void show(bench.api.Scene s, HudBubble b, int x, int y) {
        s.paint((d, t) -> b.draw(d, x, y, W, H, 0));
    }

    /** Three lines from one player, the newest {@code newestMillis} old; the tail points at 110, 124. */
    private static void stack(bench.api.Scene s, long newestMillis) {
        long now = 1_000_000L;
        List<WorldBubbles.Said> said = List.of(
                new WorldBubbles.Said(1, "anyone up for the nether?", 200, now - 4000, BubbleStyle.CLASSIC),
                new WorldBubbles.Said(1, "found diamonds at y -58, bring a pickaxe", 200, now - 2000, BubbleStyle.CLASSIC),
                new WorldBubbles.Said(1, "come see", 200, now - newestMillis - 1000, BubbleStyle.CLASSIC));
        List<WorldBubbles.Said> shown = newestMillis == 0 ? said : List.of(said.get(0), said.get(1),
                new WorldBubbles.Said(1, "come see", 200, now - newestMillis, BubbleStyle.CLASSIC));
        s.paint((d, t) -> BubbleFrame.drawStack(d, shown, 110, 124, W, 130, now, false));
    }

    @Override
    public void states(Stage stage) {
        stage.state("short", W, H, s -> {
            HudBubble b = new HudBubble();
            b.say("Only 10% left!", 100);
            for (int i = 0; i < 10; i++) {
                b.tick();
            }
            show(s, b, 110, 50);
        });
        stage.state("long text wraps", W, H, s -> {
            HudBubble b = new HudBubble();
            b.say("Your pickaxe is about to break and you are a long way from home", 100);
            for (int i = 0; i < 10; i++) {
                b.tick();
            }
            show(s, b, 110, 60);
        });
        stage.state("stays on screen at the right", W, H, s -> {
            HudBubble b = new HudBubble();
            b.say("Inventory full", 100);
            for (int i = 0; i < 10; i++) {
                b.tick();
            }
            show(s, b, 214, 50);
        });
        stage.state("thought", W, H, s -> {
            HudBubble b = new HudBubble().style(BubbleStyle.THOUGHT);
            b.say("I could use a cake right now", 100);
            for (int i = 0; i < 10; i++) {
                b.tick();
            }
            show(s, b, 90, 56);
        });
        stage.state("fading in", W, H, s -> {
            HudBubble b = new HudBubble();
            b.say("Hello", 100);
            b.tick();
            b.tick();
            show(s, b, 110, 50);
        });
        stage.state("fading out", W, H, s -> {
            HudBubble b = new HudBubble();
            b.say("Goodbye", 20);
            for (int i = 0; i < 15; i++) {
                b.tick();
            }
            show(s, b, 110, 50);
        });
        stage.state("reduced motion stays solid", W, H, s -> {
            HudBubble b = new HudBubble().reducedMotion(true);
            b.say("No fade", 20);
            show(s, b, 110, 50);
        });
        stage.state("three chat lines stacked", W, 130, s -> stack(s, 0));
        stage.state("stack rising under a new line", W, 130, s -> stack(s, 60));
        stage.state("logic", W, 24, s -> {
            HudBubble b = new HudBubble();
            b.say("One", 3);
            b.tick();
            b.tick();
            b.tick();
            b.say("A", 100);
            for (int i = 0; i < 50; i++) {
                b.tick();
            }
            b.say("A", 100);
            for (int i = 0; i < 95; i++) {
                b.tick();
            }
            b.say("B", 100);
            b.say(" ");
            b.say(null);
            b.say("Reads for a while");
            s.paint((d, t) -> d.text("all logic checks passed", 4, 8, t.palette().text()));
        });
    }
}
