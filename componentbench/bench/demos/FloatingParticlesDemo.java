package bench.demos;

import dev.dryaides.minuit.internal.HostState;
import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.draw.AtlasIcon;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.FloatingParticlesComponent;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.widget.SlotComponent;

/** Hearts rising over a panel after a burst; an ambient sparkle over a slot. */
public final class FloatingParticlesDemo implements Demo {

    private static final int W = 160;
    private static final int H = 100;

    private static FloatingParticlesComponent hearts() {
        return new FloatingParticlesComponent(new Box("hearts", 20, 10, 120, 80),
                AtlasIcon.whole("minecraft:textures/particle/heart.png", 8)).count(6).lifeMs(1400).seed(7L);
    }

    @Override
    public void states(Stage stage) {
        stage.state("rising", W, H, s -> {
            FloatingParticlesComponent p = s.add(hearts());
            p.burst();
            s.waitMs(500);
            s.settle(0);
        });
        stage.state("reduced motion shows none", W, H, s -> {
            FloatingParticlesComponent p = s.add(hearts());
            HostState.reducedMotion(true);
            try {
                p.burst();
            } finally {
                HostState.reducedMotion(false);
            }
            s.paint((d, t) -> d.text(p.alive() == 0 ? "no particle" : "FAIL: " + p.alive(), 4, 4, t.palette().text()));
        });
        for (int ms : new int[] {400, 1100, 1900}) {
            stage.state("ambient twinkle over a slot at " + ms + " ms", W, H, s -> {
                SlotComponent slot = s.add(new SlotComponent(new Box("slot", 62, 32, 36, 36)));
                s.add(FloatingParticlesComponent.over(slot).every(350).seed(11L));
                s.waitMs(ms);
                s.settle(0);
            });
        }
        stage.state("ambient rise and fade", W, H, s -> {
            s.add(hearts().every(250));
            s.waitMs(1500);
            s.settle(0);
        });
        stage.state("reduced motion steady mark", W, H, s -> {
            SlotComponent slot = s.add(new SlotComponent(new Box("slot", 62, 32, 36, 36)));
            FloatingParticlesComponent glint = s.add(FloatingParticlesComponent.over(slot).every(350).steadyWhenStill(true));
            glint.motionStyle(MotionStyle.NONE);
            s.waitMs(800);
            s.paint((d, t) -> d.text(glint.alive() == 0 ? "steady mark" : "FAIL: " + glint.alive(), 4, 4, t.palette().text()));
        });
    }
}
