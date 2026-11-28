package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.draw.Glyph;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.widget.HudWaypoint;
import dev.dryaides.minuit.draw.IconArt;

/**
 * Waypoints seen from a player at the origin, eyes at y 65, looking south with a 70 degree view: a base ahead, a
 * village ahead and to the left with an emerald icon, a mine off to the right past the view, a portal behind.
 */
public final class HudWaypointDemo implements Demo {

    private static HudPart[] marks() {
        return new HudPart[] {new HudWaypoint("demo", "marks")
                .waypoint("base", 2.5, 64, 40.5, "Base", 0)
                .waypoint("village", 30.5, 70, 120.5, "Village", 0xFF4FBF5A)
                .icon("village", IconArt.item("minecraft:emerald"))
                .waypoint("mine", -60.5, 40, 8.5, "Mine", 0xFFE0B030)
                .waypoint("portal", 10.5, 66, -35.5, "Portal", 0xFF9B4FD9)};
    }

    /** A 120 x 90 box with a velocity direction held in it, another past its edge, and one behind. */
    private static HudPart[] windowed() {
        return new HudPart[] {new HudWaypoint("demo", "fpm").within(120, 90)
                .direction("vel", 0.04, 0.005, 1, "", 0)
                .icon("vel", Glyph.FLIGHT_PATH)
                .direction("high", -1, 0.6, 1, "", 0xFFE0B030)
                .direction("back", 0.3, -0.1, -1, "", 0xFF9B4FD9)
                .icon("back", Glyph.FLIGHT_PATH_RETRO)};
    }

    @Override
    public void states(Stage stage) {
        HudFrames.frame(stage, "looking south", 100, HudWaypointDemo::marks, null,
                hud -> hud.camera.set(0, 65, 0, 0F, 0F, 70F));
        HudFrames.frame(stage, "looking up and left", 100, HudWaypointDemo::marks, null,
                hud -> hud.camera.set(0, 65, 0, -50F, -12F, 70F));
        HudFrames.frame(stage, "windowed directions", 100, HudWaypointDemo::windowed, null,
                hud -> hud.camera.set(0, 65, 0, 0F, 0F, 70F));
    }
}
