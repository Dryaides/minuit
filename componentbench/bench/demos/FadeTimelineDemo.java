package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.CardComponent;
import dev.dryaides.minuit.widget.Effects;
import dev.dryaides.minuit.widget.On;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.TextComponent;
import java.util.ArrayList;
import java.util.List;

/**
 * The same note and popup card fading in or out over 90, 150 and 300 ms (the default easing), one state per instant,
 * so frames at any rate can be put together. The clock moves by exactly the time in the state name.
 */
public final class FadeTimelineDemo implements Demo {
    private static final int W = 252;
    private static final int H = 102;
    private static final int[] LENGTHS = {90, 150, 300};
    private static final int[] TIMES = {0, 16, 33, 50, 66, 83, 100, 133, 166, 200, 250, 300};

    @Override
    public String name() {
        return "Fade timeline";
    }

    @Override
    public void states(Stage stage) {
        for (int t : TIMES) {
            stage.state(String.format("appear %03d ms", t), W, H, s -> {
                columns(s);
                s.waitExact(t);
                s.settle(0);
            });
        }
        for (int t : TIMES) {
            stage.state(String.format("disappear %03d ms", t), W, H, s -> {
                s.keepHeight();
                List<dev.dryaides.minuit.widget.BaseComponent> fading = columns(s);
                s.waitMs(400);
                for (dev.dryaides.minuit.widget.BaseComponent f : fading) {
                    f.disappear();
                }
                s.waitExact(t);
                s.settle(0);
            });
        }
    }

    private static List<dev.dryaides.minuit.widget.BaseComponent> columns(Scene s) {
        List<dev.dryaides.minuit.widget.BaseComponent> fading = new ArrayList<>();
        for (int i = 0; i < LENGTHS.length; i++) {
            int x = 8 + i * 80;
            int ms = LENGTHS[i];
            s.add(new TextComponent(new Box("l", x, 8, 72, 14), ms + " ms")).align(TextComponent.Align.CENTER);
            TextComponent note = s.add(new TextComponent(new Box("n", x, 28, 72, 16), "Hello"));
            note.plate(Palette.Role.ACCENT);
            note.effect(On.APPEAR, Effects.fade().ms(ms)).effect(On.DISAPPEAR, Effects.fade().ms(ms));
            CardComponent popup = s.add(new CardComponent(new Box("p", x, 52, 72, 44)).title("Popup").text("Fades"));
            popup.effect(On.APPEAR, Effects.fade().ms(ms)).effect(On.DISAPPEAR, Effects.fade().ms(ms));
            fading.add(note);
            fading.add(popup);
        }
        return fading;
    }
}
