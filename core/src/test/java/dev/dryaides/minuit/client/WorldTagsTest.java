package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Camera at (0, 64, 0) looking along +Z (yaw 0, pitch 0), vertical FOV 70, a 320 x 180 GUI (16:9) at GUI
 * scale 2, so a tag at size 1 is drawn one GUI pixel per tag pixel. Minecraft's screen right at yaw 0 is -X.
 */
class WorldTagsTest {

    private static final class View implements WorldView {
        double hit = Double.POSITIVE_INFINITY;

        @Override public boolean inWorld() { return true; }
        @Override public Speaker speaker(int entityId, float partial) { return null; }
        @Override public CameraPose camera(float partial) { return new CameraPose(0, 64, 0, 0F, 0F, 0F, 70, 320, 180); }
        @Override public boolean firstPerson() { return true; }
        @Override public int guiScale() { return 2; }
        @Override public double crosshairHitDistance() { return this.hit; }
    }

    private final View view = new View();

    private static WorldTag tag(String id, WorldAnchor anchor) {
        return WorldTags.add(new WorldTag("test", id, anchor, 40, 20, (d, theme, box, aimed) -> { }));
    }

    @BeforeEach
    void empty() {
        WorldTags.levelChanged();
    }

    /**
     * The north face of the block at (10, 64, 10) is the plane z = 10, outward normal -Z; its centre is
     * (10.5, 64.5, 10), lifted 0.02 outward to z = 9.98. Seen from outside (looking +Z) the viewer's right is -X,
     * so u = 0, v = 0 is the face's bottom-left corner at x = 11, y = 64. An eye at z = 8 is outside the face, one
     * at z = 12 is behind it.
     */
    @Test
    void northFaceCentreAndBackFace() {
        double[] p = new double[3];
        WorldAnchor centre = WorldAnchor.face(10, 64, 10, WorldAnchor.Face.NORTH).lift(0.02);
        assertTrue(centre.resolve(this.view, 0F, p));
        assertEquals(10.5, p[0], 1e-9);
        assertEquals(64.5, p[1], 1e-9);
        assertEquals(9.98, p[2], 1e-9);
        centre.at(0, 0).resolve(this.view, 0F, p);
        assertEquals(11, p[0], 1e-9);
        assertEquals(64, p[1], 1e-9);
        assertTrue(centre.seenFrom(10.5, 64.5, 8));
        assertFalse(centre.seenFrom(10.5, 64.5, 12));
    }

    /** Straight ahead at 4 blocks: on the optical axis, so at the centre of the 320 x 180 viewport. */
    @Test
    void pointAheadProjectsToCentre() {
        WorldTag t = tag("ahead", WorldAnchor.point(0, 64, 4));
        WorldTagFrame.place(this.view, 0F);
        assertEquals(160, t.screenX, 1e-3);
        assertEquals(90, t.screenY, 1e-3);
    }

    /** Range 8, fade over the last 2 blocks: at 9 blocks the tag is gone, at 7 it is half way through the fade. */
    @Test
    void rangeHidesAndFadeDims() {
        WorldTag far = tag("far", WorldAnchor.point(0, 64, 9)).range(8).fade(2);
        WorldTagFrame.place(this.view, 0F);
        assertNull(WorldTags.aimed(), "a tag past its range is not placed, so it cannot be aimed");

        WorldTags.remove(far.modId, far.id);
        WorldTag fading = tag("fading", WorldAnchor.point(0, 64, 7)).range(8).fade(2);
        WorldTagFrame.place(this.view, 0F);
        assertSame(fading, WorldTags.aimed());
        assertTrue(fading.alpha > 0F && fading.alpha < 1F, "alpha " + fading.alpha);
    }

    /**
     * Two 40 x 20 tags straight ahead at 3 and 5 blocks both cover the crosshair; a nearer one at
     * (-1.5, 64, 1.2) sits off to the right (|x| / z = 1.25 against a half-width tan(35) x 16/9 = 1.245, so on
     * the screen edge) and does not. The nearest covering tag wins while the crosshair's own hit is farther (3.2);
     * with the hit at 2.5 the block is in front of every tag and nothing is aimed.
     */
    @Test
    void aimedIsNearestUnderCrosshairInFrontOfHit() {
        tag("side", WorldAnchor.point(-1.5, 64, 1.2));
        WorldTag near = tag("near", WorldAnchor.point(0, 64, 3));
        tag("back", WorldAnchor.point(0, 64, 5));
        this.view.hit = 3.2;
        WorldTagFrame.place(this.view, 0F);
        assertSame(near, WorldTags.aimed());

        this.view.hit = 2.5;
        WorldTagFrame.place(this.view, 0F);
        assertNull(WorldTags.aimed());
    }
}
