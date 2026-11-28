package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A waypoint 20 blocks straight ahead of a camera at the origin facing south (+Z). */
class HudWaypointTest {

    private static final class Texts extends HudLayerTest.Blank {
        final List<String> drawn = new ArrayList<>();

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.drawn.add(text);
        }
    }

    private static List<String> frame(HudLayer layer, VanillaHud hud, HudWaypoint marks) {
        marks.waypoint("home", 0, 0, 20, "Home", 0);
        Texts d = new Texts();
        layer.render(d, hud, 0F);
        return d.drawn;
    }

    @Test
    void hiddenDistanceStaysHiddenAcrossPerFrameUpdates() {
        VanillaHud hud = new VanillaHud();
        hud.guiWidth(427);
        hud.guiHeight(240);
        hud.camera.set(0, 0, 0, 0F, 0F, 70F);
        HudLayer layer = new HudLayer().themes(Themes::byId);
        HudWaypoint marks = layer.add(new HudWaypoint("test", "marks"));

        assertTrue(frame(layer, hud, marks).contains("20m"), "a waypoint shows its distance by default");
        marks.distance("home", false);
        List<String> second = frame(layer, hud, marks);
        List<String> third = frame(layer, hud, marks);
        assertTrue(second.contains("Home") && third.contains("Home"), "the marker is still drawn");
        assertFalse(second.contains("20m") || third.contains("20m"), "the hidden distance survives the updates");
    }
}
