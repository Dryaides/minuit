package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Surface tags on the north face of the block at (10, 64, 10): the face is the plane z = 10 with outward normal -Z.
 * A viewer north of it looks south (+Z, yaw 0) and has east (+X) on the left, so the face's "across" axis runs
 * toward -X.
 */
class WorldTagSurfaceTest {

    private static final class View implements WorldView {
        double x = 10.5;
        double z = 7;
        float yaw;
        double hit = Double.POSITIVE_INFINITY;

        @Override public boolean inWorld() { return true; }
        @Override public Speaker speaker(int entityId, float partial) { return null; }
        @Override public CameraPose camera(float partial) { return new CameraPose(this.x, 64.5, this.z, this.yaw, 0F, 0F, 70, 320, 180); }
        @Override public boolean firstPerson() { return true; }
        @Override public int guiScale() { return 2; }
        @Override public double crosshairHitDistance() { return this.hit; }
    }

    private final View view = new View();
    private ImageSource before;

    @BeforeEach
    void empty() {
        WorldTags.levelChanged();
        this.before = ImageFamily.source();
    }

    @AfterEach
    void restore() {
        ImageFamily.install(this.before);
        WorldTags.themes(null);
        WorldTags.budget("a", 0);
        WorldTags.levelChanged();
    }

    private static WorldAnchor north(int z) {
        return WorldAnchor.face(10, 64, z, WorldAnchor.Face.NORTH).lift(0.01);
    }

    /** 0.5 wide, 0.25 high, centred on the face at (10.5, 64.5), lifted to z = 9.99. */
    @Test
    void cornersWindFromBottomLeftAsSeenFromOutside() {
        double[] c = new double[12];
        SurfaceGeometry.corners(north(10), 0.5, 0.25, c);
        assertArrayEquals(new double[] {
                10.75, 64.375, 9.99,
                10.25, 64.375, 9.99,
                10.25, 64.625, 9.99,
                10.75, 64.625, 9.99}, c, 1e-9);
    }

    /**
     * Looking south from z = 7 the ray meets the plane z = 9.99 after 2.99 blocks. From x = 10.6 the hit is 0.1
     * east of the centre, the viewer's left, so 0.3 across the 0.5 wide tag; from x = 10.8 it is 0.3 off, past the
     * half width. From z = 12 looking north (yaw 180) the ray meets the face from behind. Yaw 90 looks west.
     */
    @Test
    void rayHitsTheRectangleFromTheFrontOnly() {
        double[] look = new double[3];
        double[] uv = new double[2];
        SurfaceGeometry.look(0F, 0F, look);
        assertEquals(2.99, SurfaceGeometry.hit(north(10), 0.5, 0.25, 10.5, 64.5, 7, look[0], look[1], look[2], uv), 1e-9);
        assertEquals(0.5, uv[0], 1e-9);
        assertEquals(0.5, uv[1], 1e-9);
        SurfaceGeometry.hit(north(10), 0.5, 0.25, 10.6, 64.5, 7, look[0], look[1], look[2], uv);
        assertEquals(0.3, uv[0], 1e-9);
        assertEquals(-1, SurfaceGeometry.hit(north(10), 0.5, 0.25, 10.8, 64.5, 7, look[0], look[1], look[2], uv));

        SurfaceGeometry.look(180F, 0F, look);
        assertEquals(-1, SurfaceGeometry.hit(north(10), 0.5, 0.25, 10.5, 64.5, 12, look[0], look[1], look[2], uv));

        SurfaceGeometry.look(90F, 0F, look);
        assertEquals(-1, look[0], 1e-9);
        assertEquals(0, look[2], 1e-9);
    }

    /**
     * Two plates in line, 2.99 and 4.99 blocks ahead. The world pass bakes each tile once, red in the top-left texel
     * of the 2 x 1 painter, sends the near one first with the corners of the face above, and aims the near one.
     * A block hit at 2.5 is in front of both: nothing is aimed, and an unchanged tile is not baked again.
     */
    @Test
    void worldPassBakesTilesAndAimsTheNearestInFrontOfTheHit() {
        List<int[]> baked = new ArrayList<>();
        ImageFamily.install(new ImageSource() {
            @Override public Pixels read(String id) { return null; }
            @Override public String bake(String key, Pixels image) {
                baked.add(image.argb().clone());
                return "test:" + key;
            }
        });
        WorldTags.themes(id -> null);
        WorldTag near = plate("near", 10);
        plate("far", 12);
        List<double[]> corners = new ArrayList<>();
        List<Integer> colours = new ArrayList<>();
        WorldTags.surfaces(this.view, 0F, (texture, argb, c) -> {
            corners.add(c.clone());
            colours.add(argb);
        });

        assertSame(near, WorldTags.aimed());
        assertEquals(2, baked.size());
        assertArrayEquals(new int[] {0xFFFF0000, 0}, baked.get(0));
        assertEquals(0xFFFFFFFF, (int) colours.get(0));
        assertArrayEquals(new double[] {10.75, 64.375, 9.99, 10.25, 64.375, 9.99, 10.25, 64.625, 9.99,
                10.75, 64.625, 9.99}, corners.get(0), 1e-9);

        this.view.hit = 2.5;
        WorldTags.surfaces(this.view, 0F, (texture, argb, c) -> { });
        assertNull(WorldTags.aimed());
        assertEquals(2, baked.size());
    }

    private static WorldTag plate(String id, int z) {
        return WorldTags.add(new WorldTag("test", id, north(z), 2, 1,
                (d, theme, box, aimed) -> d.fill(0, 0, 1, 1, 0xFFFF0000)))
                .mode(WorldTag.Mode.SURFACE).worldWidth(0.5).backing(false);
    }

    /** Budget 2 for mod "a": of its tags at 3, 4 and 5 blocks the one at 5 is left out; mod "b" is not limited. */
    @Test
    void budgetKeepsTheNearestOfEachMod() {
        this.view.x = 0;
        this.view.z = 0;
        WorldTags.budget("a", 2);
        WorldTag a3 = point("a", 3);
        WorldTag a4 = point("a", 4);
        point("a", 5);
        WorldTag b6 = point("b", 6);
        WorldTagFrame.place(this.view, 0F);
        assertEquals(3, WorldTagFrame.count);
        assertEquals(Arrays.asList(a3, a4, b6), Arrays.asList(WorldTagFrame.shown).subList(0, 3));
    }

    private static WorldTag point(String mod, int z) {
        return WorldTags.add(new WorldTag(mod, "at" + z, WorldAnchor.point(0, 64.5, z), 40, 20, (d, theme, box, aimed) -> { }));
    }

    /**
     * A tag added on the title screen (no level yet) belongs to the first level entered; the next level change
     * (a dimension) ends that level and its tags. A tag added in a level goes when the player disconnects.
     */
    @Test
    void titleScreenTagSurvivesTheFirstLevelOnly() {
        WorldTags.levelChanged(false);
        point("a", 3);
        WorldTags.levelChanged(true);
        assertNotNull(WorldTags.get("a", "at3"));
        WorldTags.levelChanged(true);
        assertNull(WorldTags.get("a", "at3"));

        point("a", 4);
        WorldTags.levelChanged(false);
        assertNull(WorldTags.get("a", "at4"));
    }
}
