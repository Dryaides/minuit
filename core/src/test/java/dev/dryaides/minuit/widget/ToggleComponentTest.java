package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToggleComponentTest {

    private static final class Blank extends Draw {
        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
        }

        @Override
        public int width(String text) {
            return 6 * text.length();
        }

        @Override
        public String cut(String text, int maxWidth) {
            return text;
        }

        @Override
        public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
        }

        @Override
        protected void pushPose(float x, float y, float scale) {
        }

        @Override
        protected void popPose() {
        }

        @Override
        public void scissor(int x0, int y0, int x1, int y1) {
        }

        @Override
        public void endScissor() {
        }

        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }
    }

    private long now = 1_000_000L;

    @AfterEach
    void reset() {
        HostState.clock(System::currentTimeMillis);
        HostState.screenMotion(MotionStyle.SUBTLE);
    }

    private int knobLeft(ToggleComponent t, Theme theme) {
        int[] at = {Integer.MIN_VALUE};
        FrameStyle real = theme.frame();
        FrameStyle spy = (FrameStyle) Proxy.newProxyInstance(FrameStyle.class.getClassLoader(), new Class<?>[]{FrameStyle.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("toggleKnob") && args.length == 7) {
                        at[0] = (Integer) args[2];
                    }
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        t.draw(new Blank(), new Theme(theme.id(), theme.palette(), spy, theme.icons()), -100, -100, 1F);
        return at[0];
    }

    /**
     * The site's Settings card: "Show hints" is never clicked while the visitor switches theme and motion and the
     * page loops for several seconds; its knob must stay on the off side. Then a kept "on" from an earlier visit is
     * written into the field, as the site restores it: the knob rests on the on side from the first frame.
     */
    @Test
    void unflippedKnobStaysOnItsSide() {
        HostState.clock(() -> this.now);
        Theme[] themes = {Themes.MINIMALIST, Themes.SLATE, new Theme("light", dev.dryaides.minuit.internal.ThemeFiles.builtIn("cream", ThemeChoice.Variant.LIGHT), FrameStyles.BUBBLY)};
        ToggleComponent hints = new ToggleComponent(new Box("hints", 10, 42, 140, 12), "Show hints", false, v -> { });
        int off = 10 + 1;
        for (int loop = 0; loop < 6; loop++) {
            for (MotionStyle m : MotionStyle.values()) {
                HostState.screenMotion(m);
                for (Theme theme : themes) {
                    for (int frame = 0; frame < 40; frame++) {
                        this.now += 16;
                        assertEquals(off, knobLeft(hints, theme), m + " " + theme.id() + " loop " + loop);
                    }
                }
            }
            this.now += 3000;
        }
        hints.value(true);
        for (MotionStyle m : new MotionStyle[]{MotionStyle.SUBTLE, MotionStyle.BOUNCY, MotionStyle.NONE}) {
            HostState.screenMotion(m);
            this.now += 16;
            assertEquals(off + ToggleComponent.SWITCH - 10, knobLeft(hints, Themes.MINIMALIST), m.toString());
        }
    }

    /** A three-stop switch with a green accent on its last stop: after End and a second of travel the groove is that green. */
    @Test
    void multiStopGrooveTakesTheAccentOfItsStop() {
        HostState.clock(() -> this.now);
        HostState.screenMotion(MotionStyle.SUBTLE);
        MultiStopToggleComponent t = new MultiStopToggleComponent(new Box("m", 10, 10, 60, 16), "", 3, 0, v -> { })
                .stopAccents(0xFF6B7280, 0xFFD9A441, 0xFF3FA66B);
        Theme theme = Themes.MINIMALIST;
        int[] fill = {0};
        FrameStyle real = theme.frame();
        FrameStyle spy = (FrameStyle) Proxy.newProxyInstance(FrameStyle.class.getClassLoader(), new Class<?>[]{FrameStyle.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("track")) {
                        fill[0] = (Integer) args[6];
                    }
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        Theme spied = new Theme(theme.id(), theme.palette(), spy, theme.icons());
        t.draw(new Blank(), spied, -100, -100, 1F);
        assertEquals(0xFF6B7280, fill[0]);
        t.keyPressed(InputKey.END, false);
        this.now += 1000;
        t.draw(new Blank(), spied, -100, -100, 1F);
        assertEquals(0xFF3FA66B, fill[0]);
    }
}
