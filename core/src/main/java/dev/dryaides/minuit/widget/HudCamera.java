package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.internal.Projection;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.CameraRoll;

import java.util.function.DoubleSupplier;

/**
 * The player's camera on this frame, in the game's axes, and the projection of a world point onto the HUD. The loader
 * side fills the fields each frame before {@link HudLayer#render} (see {@link VanillaHud#camera}); until it has,
 * {@link #ready} stays false and nothing projects. Angles follow the game: yaw 0 faces south (+Z) and 90 west (-X),
 * pitch 90 looks straight down; {@code fov} is the vertical field of view in degrees, the game's dynamic changes
 * (sprinting, a bow drawn) included.
 *
 * <p>The projection is a plain perspective one with the screen's aspect ratio, so the GUI scale drops out: the size
 * passed in is the size of the space the result lands in, GUI pixels or the layer's own.
 *
 * <pre>{@code
 * HudCamera.Point p = new HudCamera.Point();
 * if (camera.project(x, y, z, width, height, p) && p.onScreen) { draw at p.x, p.y }
 * }</pre>
 */
@Incubating
public final class HudCamera {

    /** Points closer than this in front of the eye count as behind it, where a projection blows up. */
    static final double NEAR = 0.05;

    private boolean ready;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private float roll;
    private float fov = 70F;
    private final double[] view = new double[3];

    /** Where a world point lands: written by {@link #project}, reused so a frame allocates nothing. */
    public static final class Point {
        private float x;
        private float y;
        private boolean onScreen;
        private boolean behind;
        private float dirX;
        private float dirY;
        private float distance;

        @Incubating
        public float x() {
            return this.x;
        }

        @Incubating
        public Point x(float x) {
            this.x = x;
            return this;
        }

        @Incubating
        public float y() {
            return this.y;
        }

        @Incubating
        public Point y(float y) {
            this.y = y;
            return this;
        }

        @Incubating
        public boolean onScreen() {
            return this.onScreen;
        }

        @Incubating
        public Point onScreen(boolean onScreen) {
            this.onScreen = onScreen;
            return this;
        }

        @Incubating
        public boolean behind() {
            return this.behind;
        }

        @Incubating
        public Point behind(boolean behind) {
            this.behind = behind;
            return this;
        }

        @Incubating
        public float dirX() {
            return this.dirX;
        }

        @Incubating
        public Point dirX(float dirX) {
            this.dirX = dirX;
            return this;
        }

        @Incubating
        public float dirY() {
            return this.dirY;
        }

        @Incubating
        public Point dirY(float dirY) {
            this.dirY = dirY;
            return this;
        }

        @Incubating
        public float distance() {
            return this.distance;
        }

        @Incubating
        public Point distance(float distance) {
            this.distance = distance;
            return this;
        }
    }

    /** Sets the whole camera from a loader side pose. */
    public HudCamera set(CameraPose pose) {
        set(pose.x(), pose.y(), pose.z(), pose.yaw(), pose.pitch(), (float) pose.fov());
        this.roll = pose.roll();
        return this;
    }

    /** Forgets the camera, as on leaving a world: nothing projects until the next {@link #set}. */
    public void clear() {
        this.ready = false;
    }

    /** Sets the whole camera at once, level: the roll goes back to 0 (chain {@link #roll(float)} for another). */
    public HudCamera set(double eyeX, double eyeY, double eyeZ, float yawDegrees, float pitchDegrees, float fovDegrees) {
        this.x = eyeX;
        this.y = eyeY;
        this.z = eyeZ;
        this.yaw = yawDegrees;
        this.pitch = pitchDegrees;
        this.fov = fovDegrees;
        this.roll = 0F;
        this.ready = true;
        return this;
    }

    /**
     * Projects the world point onto a screen {@code width} by {@code height}; false when the camera is not ready,
     * leaving {@code out} unchanged.
     */
    public boolean project(double px, double py, double pz, float width, float height, Point out) {
        if (!this.ready || width <= 0F || height <= 0F) {
            return false;
        }
        double dx = px - this.x;
        double dy = py - this.y;
        double dz = pz - this.z;
        place(dx, dy, dz, width, height, out);
        out.distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        return true;
    }

    /**
     * Projects a direction, a point at infinity along ({@code dx}, {@code dy}, {@code dz}) from the eye (any length):
     * a velocity, a heading. {@link Point#distance} is 0. False when the camera is not ready or the direction is
     * zero, leaving {@code out} unchanged.
     */
    public boolean projectDirection(double dx, double dy, double dz, float width, float height, Point out) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!this.ready || width <= 0F || height <= 0F || len < 1e-12) {
            return false;
        }
        place(dx / len, dy / len, dz / len, width, height, out);
        out.distance = 0F;
        return true;
    }

    private void place(double dx, double dy, double dz, float width, float height, Point out) {
        double[] v = this.view;
        Projection.view(this.yaw, this.pitch, this.roll, dx, dy, dz, v);
        double fwd = v[0];
        double right = v[1];
        double up = v[2];
        double len = Math.sqrt(right * right + up * up);
        if (len < 1e-9) {
            out.dirX = 0F;
            out.dirY = 1F;
        } else {
            out.dirX = (float) (right / len);
            out.dirY = (float) (-up / len);
        }
        if (fwd <= NEAR) {
            out.behind = true;
            out.onScreen = false;
            out.x = width / 2F;
            out.y = height / 2F;
            return;
        }
        double tan = Math.tan(Math.toRadians(Math.max(1F, Math.min(179F, this.fov))) / 2.0);
        double ndcY = up / (fwd * tan);
        double ndcX = right / (fwd * tan * (width / (double) height));
        out.behind = false;
        out.x = (float) (width / 2.0 * (1.0 + ndcX));
        out.y = (float) (height / 2.0 * (1.0 - ndcY));
        out.onScreen = out.x >= 0F && out.x <= width && out.y >= 0F && out.y <= height;
    }

    /**
     * Where a ray from the centre of a {@code width} by {@code height} screen, along ({@code dirX}, {@code dirY}),
     * meets the rectangle inset by {@code margin}: the spot an off-screen marker sticks to. Writes x then y into
     * {@code xy}.
     */
    public static void edge(float dirX, float dirY, float width, float height, float margin, float[] xy) {
        float hw = Math.max(0F, width / 2F - margin);
        float hh = Math.max(0F, height / 2F - margin);
        float tx = Math.abs(dirX) < 1e-6F ? Float.MAX_VALUE : hw / Math.abs(dirX);
        float ty = Math.abs(dirY) < 1e-6F ? Float.MAX_VALUE : hh / Math.abs(dirY);
        float t = Math.min(tx, ty);
        xy[0] = width / 2F + dirX * t;
        xy[1] = height / 2F + dirY * t;
    }

    @Incubating
    public boolean ready() {
        return this.ready;
    }

    @Incubating
    public HudCamera ready(boolean ready) {
        this.ready = ready;
        return this;
    }

    @Incubating
    public double x() {
        return this.x;
    }

    @Incubating
    public HudCamera x(double x) {
        this.x = x;
        return this;
    }

    @Incubating
    public double y() {
        return this.y;
    }

    @Incubating
    public HudCamera y(double y) {
        this.y = y;
        return this;
    }

    @Incubating
    public double z() {
        return this.z;
    }

    @Incubating
    public HudCamera z(double z) {
        this.z = z;
        return this;
    }

    @Incubating
    public float yaw() {
        return this.yaw;
    }

    @Incubating
    public HudCamera yaw(float yaw) {
        this.yaw = yaw;
        return this;
    }

    @Incubating
    public float pitch() {
        return this.pitch;
    }

    @Incubating
    public HudCamera pitch(float pitch) {
        this.pitch = pitch;
        return this;
    }

    /** Degrees; positive turns what sits right of the view axis up the screen. */
    @Incubating
    public float roll() {
        return this.roll;
    }

    /**
     * Supplies the camera roll in degrees to every frame's camera, on every loader: the per-frame fill calls it on
     * the render thread and it replaces the roll read from the loader's camera-angles event (Forge, NeoForge), which
     * is the only roll Fabric otherwise lacks. It may be called several times within one frame (the HUD and the world
     * tags each read it), so it must return the same value until the next frame. The last call wins; null goes back
     * to the event's roll. NaN or an infinity falls back to it for that frame.
     */
    @Incubating
    public static void rollSource(DoubleSupplier source) {
        CameraRoll.source(source);
    }

    @Incubating
    public HudCamera roll(float roll) {
        this.roll = roll;
        return this;
    }

    @Incubating
    public float fov() {
        return this.fov;
    }

    @Incubating
    public HudCamera fov(float fov) {
        this.fov = fov;
        return this;
    }
}
