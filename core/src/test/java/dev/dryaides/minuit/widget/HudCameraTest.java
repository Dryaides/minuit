package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.internal.port.CameraRoll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Projection in the game's axes: yaw 0 faces south (+Z), so east (+X) is on the left and west on the right. */
class HudCameraTest {

    private static final float W = 320F;
    private static final float H = 180F;

    private static HudCamera.Point at(HudCamera cam, double x, double y, double z) {
        HudCamera.Point p = new HudCamera.Point();
        assertTrue(cam.project(x, y, z, W, H, p));
        return p;
    }

    @Test
    void pointStraightAheadLandsAtTheCentre() {
        HudCamera cam = new HudCamera().set(10, 64, -5, 0F, 0F, 70F);
        HudCamera.Point p = at(cam, 10, 64, 15);
        assertFalse(p.behind());
        assertTrue(p.onScreen());
        assertEquals(W / 2F, p.x(), 1e-3);
        assertEquals(H / 2F, p.y(), 1e-3);
        assertEquals(20F, p.distance(), 1e-4);
    }

    /** Facing south, a point due west is 90 degrees to the right: past the screen's right side, arrow pointing right. */
    @Test
    void ninetyDegreesRightIsOffScreenRight() {
        HudCamera cam = new HudCamera().set(0, 0, 0, 0F, 0F, 70F);
        HudCamera.Point p = at(cam, -10, 0, 0);
        assertFalse(p.onScreen());
        assertEquals(1F, p.dirX(), 1e-4);
        assertEquals(0F, p.dirY(), 1e-4);
        HudCamera.Point beside = at(cam, -10, 0, 0.5);
        assertFalse(beside.behind());
        assertTrue(beside.x() > W);
    }

    /** Facing west (yaw 90), a point to the east is behind; one north-west sits in view on the right half. */
    @Test
    void behindIsFlagged() {
        HudCamera cam = new HudCamera().set(0, 0, 0, 90F, 0F, 70F);
        assertTrue(at(cam, 10, 0, 0).behind());
        HudCamera.Point nw = at(cam, -10, 0, -2);
        assertFalse(nw.behind());
        assertTrue(nw.onScreen() && nw.x() > W / 2F);
    }

    /**
     * A 90 degree vertical view puts a point 45 degrees up on the top edge; pitch -45 (looking up 45) brings it
     * back to the centre.
     */
    @Test
    void verticalFieldOfViewReachesTheEdges() {
        HudCamera level = new HudCamera().set(0, 0, 0, 0F, 0F, 90F);
        assertEquals(0F, at(level, 0, 10, 10).y(), 1e-3);
        HudCamera up = new HudCamera().set(0, 0, 0, 0F, -45F, 90F);
        assertEquals(H / 2F, at(up, 0, 10, 10).y(), 1e-3);
    }

    @Test
    void edgeMeetsTheInsetBorder() {
        float[] xy = new float[2];
        HudCamera.edge(1F, 0F, W, H, 8F, xy);
        assertEquals(W - 8F, xy[0], 1e-4);
        assertEquals(H / 2F, xy[1], 1e-4);
        float d = (float) Math.sqrt(0.5);
        HudCamera.edge(-d, -d, W, H, 0F, xy);
        assertEquals(W / 2F - H / 2F, xy[0], 1e-3);
        assertEquals(0F, xy[1], 1e-3);
    }

    @Test
    void notReadyProjectsNothing() {
        assertFalse(new HudCamera().project(0, 0, 1, W, H, new HudCamera.Point()));
    }

    /** Facing south the camera's forward axis is +Z whatever the eye position and the vector's length. */
    @Test
    void directionAlongTheViewLandsAtTheCentre() {
        HudCamera cam = new HudCamera().set(300, 90, -40, 0F, 0F, 70F);
        HudCamera.Point p = new HudCamera.Point();
        assertTrue(cam.projectDirection(0, 0, 0.2, W, H, p));
        assertTrue(p.onScreen());
        assertEquals(W / 2F, p.x(), 1e-3);
        assertEquals(H / 2F, p.y(), 1e-3);
    }

    /**
     * 10 degrees right of south is (-sin 10, 0, cos 10), length 5 here. With a 70 degree view the half width is
     * tan 35 x 16/9 = 1.2448 tan units, so x = 160 x (1 + tan 10 / 1.2448) = 182.66.
     */
    @Test
    void tenDegreesRightOfTheAxisLandsRightOfCentre() {
        HudCamera cam = new HudCamera().set(0, 0, 0, 0F, 0F, 70F);
        HudCamera.Point p = new HudCamera.Point();
        assertTrue(cam.projectDirection(-0.868240, 0, 4.924040, W, H, p));
        assertEquals(182.66F, p.x(), 0.05);
        assertEquals(H / 2F, p.y(), 1e-3);
    }

    @Test
    void directionNinetyDegreesRightIsBehindTheViewPointingRight() {
        HudCamera cam = new HudCamera().set(0, 0, 0, 0F, 0F, 70F);
        HudCamera.Point p = new HudCamera.Point();
        assertTrue(cam.projectDirection(-1, 0, 0, W, H, p));
        assertFalse(p.onScreen());
        assertEquals(1F, p.dirX(), 1e-4);
        assertEquals(0F, p.dirY(), 1e-4);
    }

    @Test
    void aZeroDirectionProjectsNothing() {
        assertFalse(new HudCamera().set(0, 0, 0, 0F, 0F, 70F).projectDirection(0, 0, 0, W, H, new HudCamera.Point()));
    }

    @Test
    void registeredRollSourceReplacesTheEventRoll() {
        CameraRoll.degrees(12F);
        HudCamera.rollSource(() -> 30.0);
        try {
            HudCamera cam = new HudCamera().set(0, 64, 0, 0F, 0F, 70F).roll(CameraRoll.degrees());
            assertEquals(30F, cam.roll(), 0F);
            HudCamera.rollSource(null);
            assertEquals(12F, new HudCamera().set(0, 64, 0, 0F, 0F, 70F).roll(CameraRoll.degrees()).roll(), 0F);
        } finally {
            HudCamera.rollSource(null);
            CameraRoll.degrees(0F);
        }
    }

    /** A level camera keeps a point at eye height on the screen's middle row, wherever it sits left or right. */
    @Test
    void settingTheWholeCameraLevelsAnEarlierRoll() {
        HudCamera cam = new HudCamera().set(0, 0, 0, 0F, 0F, 70F).roll(30F);
        cam.set(0, 0, 0, 0F, 0F, 70F);
        HudCamera.Point p = at(cam, -10, 0, 10);
        assertTrue(p.onScreen());
        assertEquals(H / 2F, p.y(), 1e-3);
    }
}
