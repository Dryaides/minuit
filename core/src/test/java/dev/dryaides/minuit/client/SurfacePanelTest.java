package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A component tree on a block face: the font frame of each face, and a click that reaches the widget hit. */
class SurfacePanelTest {

    private final ImageSource before = ImageFamily.source();

    @AfterEach
    void restore() {
        ImageFamily.install(this.before);
        WorldTags.themes(null);
        WorldTags.levelChanged();
    }

    /**
     * The port turns by yaw about +Y after pitch about +X: that rotation must carry x, y and z onto the face's u, v
     * and outward normal as {@link WorldAnchor.Face} declares them, or the text lies mirrored or across the face.
     */
    @Test
    void frameCarriesTheAxesOntoEveryFace() {
        float[] frame = new float[2];
        for (WorldAnchor.Face f : WorldAnchor.Face.values()) {
            SurfaceGeometry.frame(f, frame);
            double[][] r = rotation(frame[0], frame[1]);
            assertArrayEquals(new double[] {f.ux, f.uy, f.uz}, column(r, 0), 1e-6, f + " x");
            assertArrayEquals(new double[] {f.vx, f.vy, f.vz}, column(r, 1), 1e-6, f + " y");
            assertArrayEquals(new double[] {f.nx, f.ny, f.nz}, column(r, 2), 1e-6, f + " z");
        }
    }

    /**
     * A 40 x 20 button half a block wide on the north face of (10, 64, 10), seen from (10.5, 64.5, 7) looking
     * south: the ray meets its middle, so the use key presses the button and the game's use is cancelled; the tag's
     * own handler is not asked. Moved 0.3 east the ray misses the tag and the key stays the game's.
     */
    @Test
    void useKeyPressesTheWidgetUnderTheRay() {
        ImageFamily.install(null);
        AtomicInteger pressed = new AtomicInteger();
        AtomicInteger tagClicks = new AtomicInteger();
        ButtonComponent button = new ButtonComponent(new Box("ok", 0, 0, 40, 20), "OK", pressed::incrementAndGet);
        WorldTags.add(new WorldTag("test", "panel", WorldAnchor.face(10, 64, 10, WorldAnchor.Face.NORTH).lift(0.01),
                button).mode(WorldTag.Mode.SURFACE).worldWidth(0.5).onClick(c -> tagClicks.incrementAndGet() > 0));

        WorldTags.surfaces(view(10.5), 0F, (texture, argb, corners) -> { });
        assertTrue(WorldTags.use());
        assertEquals(1, pressed.get());
        assertEquals(0, tagClicks.get());

        WorldTags.surfaces(view(10.8), 0F, (texture, argb, corners) -> { });
        assertFalse(WorldTags.use());
        assertEquals(1, pressed.get());
    }

    private static WorldView view(double x) {
        return new WorldView() {
            @Override public boolean inWorld() { return true; }
            @Override public Speaker speaker(int entityId, float partial) { return null; }
            @Override public CameraPose camera(float partial) { return new CameraPose(x, 64.5, 7, 0F, 0F, 0F, 70, 320, 180); }
            @Override public boolean firstPerson() { return true; }
            @Override public int guiScale() { return 2; }
            @Override public double crosshairHitDistance() { return Double.POSITIVE_INFINITY; }
        };
    }

    /** Ry(yaw) * Rx(pitch), right-handed, degrees. */
    private static double[][] rotation(float yaw, float pitch) {
        double a = Math.toRadians(yaw);
        double b = Math.toRadians(pitch);
        double[][] ry = {{Math.cos(a), 0, Math.sin(a)}, {0, 1, 0}, {-Math.sin(a), 0, Math.cos(a)}};
        double[][] rx = {{1, 0, 0}, {0, Math.cos(b), -Math.sin(b)}, {0, Math.sin(b), Math.cos(b)}};
        double[][] m = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                for (int k = 0; k < 3; k++) {
                    m[i][j] += ry[i][k] * rx[k][j];
                }
            }
        }
        return m;
    }

    private static double[] column(double[][] m, int j) {
        return new double[] {m[0][j], m[1][j], m[2][j]};
    }
}
