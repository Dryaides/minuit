package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.internal.port.CameraPose;

public final class Projection {

    private static final double NEAR = 0.05;

    private Projection() {
    }

    public static double[] ndc(CameraPose camera, double x, double y, double z) {
        double[] out = new double[3];
        ndc(camera, x, y, z, out);
        return out;
    }

    public static void ndc(CameraPose camera, double x, double y, double z, double[] out) {
        view(camera.yaw(), camera.pitch(), camera.roll(), x - camera.x(), y - camera.y(), z - camera.z(), out);
        double forward = out[0];
        double right = out[1];
        double up = out[2];
        if (forward <= NEAR) {
            out[0] = 0;
            out[1] = 0;
            out[2] = 2;
            return;
        }
        double tan = Math.tan(Math.toRadians(camera.fov()) / 2.0);
        double aspect = camera.guiHeight() <= 0 ? 1.0 : camera.guiWidth() / (double) camera.guiHeight();
        out[0] = right / forward / (tan * aspect);
        out[1] = up / forward / tan;
        out[2] = 1.0 - NEAR / forward;
    }

    /**
     * The offset ({@code dx}, {@code dy}, {@code dz}) from the eye in the camera's axes for the game's yaw, pitch and
     * roll in degrees: {forward, right, up} into {@code out}.
     */
    public static void view(float yawDegrees, float pitchDegrees, float rollDegrees, double dx, double dy, double dz, double[] out) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double fx = -Math.sin(yaw) * Math.cos(pitch);
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw);
        double rz = -Math.sin(yaw);
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        out[0] = dx * fx + dy * fy + dz * fz;
        out[1] = dx * rx + dz * rz;
        double up = dx * ux + dy * uy + dz * uz;
        if (rollDegrees == 0F) {
            out[2] = up;
            return;
        }
        double right = out[1];
        double roll = Math.toRadians(rollDegrees);
        double cos = Math.cos(roll);
        double sin = Math.sin(roll);
        out[1] = right * cos - up * sin;
        out[2] = right * sin + up * cos;
    }
}
