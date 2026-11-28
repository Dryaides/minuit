package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.SettingRowComponent;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StageTipAvoidTest {

    /**
     * The in-game showcase draws a 400 x 300 stage in a 200 x 150 view at (10, 20): half size, no margin. A row at
     * (40, 30), 200 x 24 on the stage is drawn at (30, 35), 100 x 12 on the screen, and that is the box the tip must
     * stay off.
     */
    @Test
    void aScaledStagePassesTheRowBoxUpInScreenPixels() {
        SettingRowComponent row = new SettingRowComponent(new Box("row", 40, 30, 200, 24), "Caves", "Carves the ground", null)
                .details("Tunnels under the surface");
        SiteScenes.Stage stage = new SiteScenes.Stage("test", Themes.SLATE, 400, 300, 0, 0, 0, 0, 1).part(row);
        StageView view = new StageView(new Box("view", 10, 20, 200, 150), stage, () -> { });
        assertEquals(new Box("row", 30, 35, 100, 12), view.tooltipAvoids(32, 37));
    }
}
