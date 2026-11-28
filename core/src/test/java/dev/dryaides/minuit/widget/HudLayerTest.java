package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Placement against the 26.1.2 HUD: hotbar at H-22, hearts from H-39, harmful effects down to y 51. */
class HudLayerTest {

    static class Blank extends Draw {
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

    private static final class Plain extends HudPart {
        Plain(String id, HudAnchor anchor, int w, int h) {
            super("test", id, anchor, w, h);
        }

        @Override
        protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        }
    }

    private static VanillaHud survival(int w, int h) {
        VanillaHud hud = new VanillaHud();
        hud.guiWidth(w);
        hud.guiHeight(h);
        return hud;
    }

    @Test
    void bottomCentreClimbsAboveTheHearts() {
        VanillaHud hud = survival(427, 240);
        HudLayer layer = new HudLayer();
        Plain bar = layer.add(new Plain("bar", HudAnchor.BOTTOM_CENTER, 81, 12));
        layer.render(new Blank(), hud, 0F);
        assertEquals(240 - 39 - 2 - 12, bar.y());
    }

    @Test
    void aPartAsWideAsTheHotbarLinesUpWithItAtAnOddWidth() {
        VanillaHud hud = survival(427, 240);
        hud.statusBars(false);
        hud.contextualBar(false);
        HudLayer layer = new HudLayer();
        Plain row = layer.add(new Plain("row", HudAnchor.BOTTOM_CENTER, 182, 22));
        layer.render(new Blank(), hud, 0F);
        assertEquals(427 / 2 - 91, row.x());
        assertEquals(240 - 22 - 2 - 22, row.y());
    }

    @Test
    void topRightStacksBelowHarmfulEffectsWithoutOverlap() {
        VanillaHud hud = survival(640, 360);
        hud.goodEffects(2);
        hud.badEffects(1);
        HudLayer layer = new HudLayer();
        Plain first = layer.add(new Plain("a", HudAnchor.TOP_RIGHT, 40, 20));
        Plain second = layer.add(new Plain("b", HudAnchor.TOP_RIGHT, 40, 20));
        layer.render(new Blank(), hud, 0F);
        assertEquals(51 + HudLayer.GAP, first.y());
        assertEquals(first.y() + 20 + HudLayer.GAP, second.y());
        assertEquals(640 - HudAnchor.MARGIN - 40, second.x());
    }

    @Test
    void hidingAPartLetsTheNextOneTakeItsPlace() {
        VanillaHud hud = survival(640, 360);
        HudLayer layer = new HudLayer();
        boolean[] shown = {true};
        Plain first = layer.add(new Plain("a", HudAnchor.TOP_LEFT, 40, 20));
        first.visibleWhen(() -> shown[0]);
        Plain second = layer.add(new Plain("b", HudAnchor.TOP_LEFT, 40, 20));
        long[] now = {0L};
        java.util.function.LongSupplier was = HostState.clock();
        HostState.clock(() -> now[0]);
        try {
            layer.render(new Blank(), hud, 0F);
            assertTrue(second.y() > first.y());
            shown[0] = false;
            // The hidden part keeps its place while it slides out; one frame past the slide frees it.
            now[0] += HudPart.SLIDE_MS;
            layer.render(new Blank(), hud, 0F);
            assertEquals(HudAnchor.MARGIN, second.y());
        } finally {
            HostState.clock(was);
        }
    }

    private static final class Ticks extends BaseComponent {
        float seen;

        Ticks() {
            super(0, 0, 10, 10);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            this.seen = this.delta;
        }
    }

    @Test
    void aComponentPartAfterAHiddenSpellGetsOneTickNotTheTimeAway() {
        long[] now = {1000};
        java.util.function.LongSupplier was = BaseComponent.clock();
        HostState.clock(() -> now[0]);
        try {
            HudLayer layer = new HudLayer().themes(Themes::byId);
            boolean[] on = {true};
            Ticks ticks = new Ticks();
            layer.add(new HudWidget<>("test", "t", HudAnchor.TOP_LEFT, ticks).visibleWhen(() -> on[0]));
            layer.render(new Blank(), survival(640, 360), 0F);
            now[0] += 100;
            layer.render(new Blank(), survival(640, 360), 0F);
            assertEquals(2F, ticks.seen);
            on[0] = false;
            now[0] += 30_000;
            layer.render(new Blank(), survival(640, 360), 0F);
            on[0] = true;
            now[0] += 30_000;
            layer.render(new Blank(), survival(640, 360), 0F);
            assertEquals(1F, ticks.seen);
            VanillaHud hidden = survival(640, 360);
            hidden.hidden(true);
            now[0] += 30_000;
            layer.render(new Blank(), hidden, 0F);
            now[0] += 30_000;
            layer.render(new Blank(), survival(640, 360), 0F);
            assertEquals(1F, ticks.seen);
        } finally {
            HostState.clock(was);
        }
    }

    @Test
    void atOneStepUpTheHotbarRoundsOutwardAndABottomPartClearsIt() {
        VanillaHud hud = survival(640, 360);
        hud.statusBars(false);
        hud.contextualBar(false);
        HudLayer layer = new HudLayer();
        Plain bar = layer.add(new Plain("bar", HudAnchor.BOTTOM_CENTER, 81, 12));
        int was = HostState.uiScaleSteps();
        HostState.uiScaleSteps(1);
        try {
            // GUI Scale 3 on 1920x1080 allows 4, so s = 4/3: the hotbar top (H-22 = 338) sits at 253.5 logical pixels.
            layer.render(new Blank() {
                @Override
                public int guiScale() {
                    return 3;
                }
            }, hud, 0F);
            assertEquals(253 - 2 - 12, bar.y());
        } finally {
            HostState.uiScaleSteps(was);
        }
    }

    private static final class Wears extends HudPart {
        Theme worn;

        Wears(String modId) {
            super(modId, "w", HudAnchor.TOP_LEFT, 20, 10);
        }

        @Override
        protected void draw(Draw d, Theme theme, int x, int y, float partial) {
            this.worn = theme;
        }
    }

    /**
     * The browser has no game host: a layer with its own lookup draws from it alone, one without draws nothing, and
     * the game's installed lookup serves layers that have none. Whether the Themes class stays unloaded cannot be told
     * in a JVM where other tests load it, so the lookup asked is what is checked.
     */
    @Test
    void aLayerWearsItsOwnLookupThenTheHostsAndSkipsWithNeither() {
        java.util.function.Function<String, Theme> was = HostState.hudThemes();
        Theme own = Themes.MINIMALIST;
        Theme host = Themes.VANILLA;
        try {
            HostState.hudThemes(null);
            List<String> asked = new ArrayList<>();
            HudLayer mine = new HudLayer().themes(id -> {
                asked.add(id);
                return own;
            });
            Wears a = mine.add(new Wears("alpha"));
            mine.render(new Blank(), survival(640, 360), 0F);
            assertSame(own, a.worn);
            assertEquals(List.of("alpha"), asked);

            HudLayer bare = new HudLayer();
            Wears b = bare.add(new Wears("beta"));
            bare.render(new Blank(), survival(640, 360), 0F);
            assertNull(b.worn);

            HostState.hudThemes(id -> host);
            HudLayer later = new HudLayer();
            Wears c = later.add(new Wears("gamma"));
            later.render(new Blank(), survival(640, 360), 0F);
            assertSame(host, c.worn);
        } finally {
            HostState.hudThemes(was);
        }
    }

    private static HudLayer placed(String file) {
        return new HudLayer().places(dev.dryaides.minuit.internal.HudPlaces.of(file, null));
    }

    @Test
    void aPartThePlayerPutBottomRightSitsTenPixelsInFromTheMargin() {
        HudLayer layer = placed("{\"mods\":{\"test\":{\"bar\":{\"anchor\":\"bottom_right\",\"dx\":-10,\"dy\":0}}}}");
        Plain bar = layer.add(new Plain("bar", HudAnchor.TOP_LEFT, 40, 12));
        layer.render(new Blank(), survival(640, 360), 0F);
        assertEquals(640 - 2 - 40 - 10, bar.x());
        assertEquals(360 - 2 - 12, bar.y());
    }

    @Test
    void anUnplacedBottomPartClimbsAboveTheHeartsThenAboveAPlacedOne() {
        // The placed part spans y 176..188 over the hotbar; the bar, pushed off the hearts to 187, meets it.
        HudLayer layer = placed("{\"mods\":{\"test\":{\"mine\":{\"anchor\":\"bottom_center\",\"dx\":0,\"dy\":-50}}}}");
        Plain bar = layer.add(new Plain("bar", HudAnchor.BOTTOM_CENTER, 81, 12));
        Plain mine = layer.add(new Plain("mine", HudAnchor.TOP_LEFT, 81, 12));
        layer.render(new Blank(), survival(427, 240), 0F);
        assertEquals(240 - 2 - 12 - 50, mine.y());
        assertEquals(mine.y() - HudLayer.GAP - 12, bar.y());
    }

    @Test
    void oneScaleStepAtGuiScaleTwoTakesABoxHalfAgainAsBig() {
        HudLayer layer = placed("{\"mods\":{\"test\":{\"bar\":{\"scale\":1}}}}");
        Plain bar = layer.add(new Plain("bar", HudAnchor.TOP_LEFT, 40, 12));
        layer.render(new Blank() {
            @Override
            public int guiScale() {
                return 2;
            }
        }, survival(640, 360), 0F);
        assertEquals(60, bar.bw);
        assertEquals(18, bar.bh);
    }

    @Test
    void aFollowerStaysTwoPixelsLeftOfItsLeaderWhereverThePlayerPutsIt() {
        HudLayer layer = placed("{\"mods\":{\"test\":{\"ball\":{\"anchor\":\"middle_left\",\"dx\":30,\"dy\":5}}}}");
        Plain ball = layer.add(new Plain("ball", HudAnchor.BOTTOM_RIGHT, 40, 40));
        Plain tape = layer.add(new Plain("tape", HudAnchor.BOTTOM_RIGHT, 10, 40));
        tape.at(ball, -12, 0);
        layer.render(new Blank(), survival(640, 360), 0F);
        assertEquals(2 + 30, ball.x());
        assertEquals(ball.x() - HudLayer.GAP, tape.x() + 10);
        assertEquals(ball.y(), tape.y());
    }
}
