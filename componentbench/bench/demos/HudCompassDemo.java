package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudCompass;
import dev.dryaides.minuit.widget.HudPart;

/** The compass bar facing 30 degrees with markers in view, one behind the player stuck to the edge. */
public final class HudCompassDemo implements Demo {

    @Override
    public void states(Stage stage) {
        HudFrames.frame(stage, "facing 30 degrees, markers", 100, () -> new HudPart[] {
                new HudCompass("demo", "c", HudAnchor.TOP_CENTER, 220).heading(30F)
                        .marker("home", 350F, 208F, 0xFFE0B030)
                        .marker("skull", 62F, 349F, 0xFFC0443C)
                        .marker("friend", 95F, 21F, 0xFF4FBF5A)
                        .marker("behind", 200F, 37F, 0xFF3F6FD9)}, null);
        HudFrames.frame(stage, "facing south, narrow view", 100, () -> new HudPart[] {
                new HudCompass("demo", "c", HudAnchor.TOP_CENTER, 160).heading(HudCompass.headingOfYaw(8F)).fov(120F)
                        .marker("camp", HudCompass.bearing(0, 0, 4, 30), 30F, 0xFFE0B030)}, null);
    }
}
