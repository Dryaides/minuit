package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Hit3D;
import dev.dryaides.minuit.draw.Mesh3D;
import dev.dryaides.minuit.draw.Vec3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * A 102 unit box has a 100 cell picture from (1, 1), so its centre is (51, 51). The camera stands 4 units from the
 * origin on +z at yaw 0, pitch 0, with the default 40 degree view: the expected values below follow from that.
 */
class Scene3DPickTest {

    private static final float EPS = 1e-4F;

    /** A coarse sphere on purpose: picking meets the true sphere, not the 8 x 4 facets, so the expected points are exact. */
    private static Mesh3D globe() {
        return new Mesh3D().texture(new int[] {0xFF2F5FA8, 0xFF6FA04A}, 2, 1).texturedSphere(0, 0, 0, 1, 8, 4);
    }

    private static Scene3DComponent facing(Scene3DComponent scene) {
        return scene.target(0, 0, 0).orbit(0, 0).distance(4);
    }

    @Test
    void centreRayMeetsTheUnitSphereAtItsNearPoint() {
        List<Hit3D> picked = new ArrayList<>();
        Scene3DComponent scene = facing(new Scene3DComponent(new Box("globe", 0, 0, 102, 102)).mesh(globe()))
                .onClick(picked::add);
        Hit3D hit = scene.pick(51, 51);
        assertEquals(0F, hit.x(), EPS);
        assertEquals(0F, hit.y(), EPS);
        assertEquals(1F, hit.z(), EPS);
        // From the eye at z = 4 to the surface at z = 1.
        assertEquals(3F, hit.distance(), EPS);
        assertEquals(0F, hit.latitude(), 1e-3F);
        assertEquals(0F, hit.longitude(), 1e-3F);

        scene.mouseClicked(51, 51, 0);
        scene.mouseReleased(51, 51, 0);
        assertEquals(1, picked.size());
        assertEquals(1F, picked.get(0).z(), EPS);
    }

    /** The near point of a one-colour sphere is latitude 0, longitude 0 as on a textured one; it has no texture place. */
    @Test
    void oneColourSphereStillGivesLatitudeAndLongitude() {
        Mesh3D plain = new Mesh3D().sphere(0, 0, 0, 1, 8, 4, 0xFF2F5FA8);
        Hit3D hit = facing(new Scene3DComponent(new Box("plain", 0, 0, 102, 102)).mesh(plain)).pick(51, 51);
        assertEquals(0F, hit.latitude(), 1e-3F);
        assertEquals(0F, hit.longitude(), 1e-3F);
        assertEquals(false, hit.textured());
    }

    @Test
    void cornerRayMissesTheSphere() {
        // The corner ray leaves the axis at atan(tan 20 * sqrt 2), about 27 degrees, and passes 4 sin 27 = 1.83 from
        // the centre: wider than the radius.
        Scene3DComponent scene = facing(new Scene3DComponent(new Box("globe", 0, 0, 102, 102)).mesh(globe()));
        assertNull(scene.pick(1, 1));
    }

    @Test
    void nearestOfTwoMeshesWins() {
        Mesh3D sphere = globe();
        Mesh3D crate = new Mesh3D().box(-0.5F, -0.5F, 1.5F, 0.5F, 0.5F, 2F, 0xC08040);
        Scene3DComponent scene = facing(new Scene3DComponent(new Box("two", 0, 0, 102, 102)).mesh(sphere).addMesh(crate));
        Hit3D hit = scene.pick(51, 51);
        assertSame(crate, hit.mesh());
        assertEquals(1, hit.meshIndex());
        assertEquals(2F, hit.z(), EPS);
        assertEquals(2F, hit.distance(), EPS);
    }

    @Test
    void dragOf45UnitsTurnsTheCameraAQuarterRound() {
        Scene3DComponent scene = facing(new Scene3DComponent(new Box("globe", 0, 0, 102, 102)).mesh(globe()));
        scene.mouseClicked(51, 51, 0);
        // Two degrees of yaw per unit dragged left: 45 units is 90 degrees, which puts the eye on +x.
        scene.mouseDragged(6, 51, 0, -45, 0);
        assertEquals(90F, scene.yaw(), EPS);
        Vec3f eye = scene.camera().eye();
        assertEquals(4F, eye.x, EPS);
        assertEquals(0F, eye.y, EPS);
        assertEquals(0F, eye.z, EPS);
    }
}
