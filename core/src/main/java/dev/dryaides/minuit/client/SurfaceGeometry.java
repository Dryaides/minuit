package dev.dryaides.minuit.client;

final class SurfaceGeometry {

    private SurfaceGeometry() {
    }

    static double width(WorldTag t) {
        return t.worldWidth > 0 ? t.worldWidth : t.width() / 16.0;
    }

    static double height(WorldTag t) {
        return width(t) * t.height() / Math.max(1, t.width());
    }

    static void corners(WorldAnchor a, double w, double h, double[] out) {
        WorldAnchor.Face f = a.face;
        double out1 = 0.5 + a.lift;
        double cx = a.x + 0.5 + f.nx * out1 + f.ux * (a.u - 0.5) + f.vx * (a.v - 0.5);
        double cy = a.y + 0.5 + f.ny * out1 + f.uy * (a.u - 0.5) + f.vy * (a.v - 0.5);
        double cz = a.z + 0.5 + f.nz * out1 + f.uz * (a.u - 0.5) + f.vz * (a.v - 0.5);
        double hw = w / 2;
        double hh = h / 2;
        corner(out, 0, cx, cy, cz, f, -hw, -hh);
        corner(out, 3, cx, cy, cz, f, hw, -hh);
        corner(out, 6, cx, cy, cz, f, hw, hh);
        corner(out, 9, cx, cy, cz, f, -hw, hh);
    }

    private static void corner(double[] out, int at, double cx, double cy, double cz, WorldAnchor.Face f,
                               double su, double sv) {
        out[at] = cx + f.ux * su + f.vx * sv;
        out[at + 1] = cy + f.uy * su + f.vy * sv;
        out[at + 2] = cz + f.uz * su + f.vz * sv;
    }

    static double hit(WorldAnchor a, double w, double h, double ex, double ey, double ez,
                      double dx, double dy, double dz, double[] uv) {
        WorldAnchor.Face f = a.face;
        double facing = dx * f.nx + dy * f.ny + dz * f.nz;
        if (facing >= -1.0E-9) {
            return -1;
        }
        double out1 = 0.5 + a.lift;
        double cx = a.x + 0.5 + f.nx * out1 + f.ux * (a.u - 0.5) + f.vx * (a.v - 0.5);
        double cy = a.y + 0.5 + f.ny * out1 + f.uy * (a.u - 0.5) + f.vy * (a.v - 0.5);
        double cz = a.z + 0.5 + f.nz * out1 + f.uz * (a.u - 0.5) + f.vz * (a.v - 0.5);
        double t = ((cx - ex) * f.nx + (cy - ey) * f.ny + (cz - ez) * f.nz) / facing;
        if (t <= 0) {
            return -1;
        }
        double qx = ex + t * dx - cx;
        double qy = ey + t * dy - cy;
        double qz = ez + t * dz - cz;
        double across = qx * f.ux + qy * f.uy + qz * f.uz;
        double up = qx * f.vx + qy * f.vy + qz * f.vz;
        if (Math.abs(across) > w / 2 || Math.abs(up) > h / 2) {
            return -1;
        }
        uv[0] = across / w + 0.5;
        uv[1] = 0.5 - up / h;
        return t;
    }

    /**
     * The rotation that takes x to the face's u, y to its v and z to its normal: yaw degrees about +Y applied after
     * pitch degrees about +X, both right-handed, into {@code out[0]} (yaw) and {@code out[1]} (pitch).
     */
    static void frame(WorldAnchor.Face f, float[] out) {
        double pitch = Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -f.ny))));
        double yaw;
        if (Math.abs(f.ny) < 0.5) {
            yaw = Math.toDegrees(Math.atan2(f.nx, f.nz));
        } else if (f.ny > 0) {
            yaw = Math.toDegrees(Math.atan2(-f.vx, -f.vz));
        } else {
            yaw = Math.toDegrees(Math.atan2(f.vx, f.vz));
        }
        out[0] = (float) yaw;
        out[1] = (float) pitch;
    }

    static void point(WorldAnchor a, double w, double h, int tw, int th, double px, double py, double above,
                      double[] out) {
        WorldAnchor.Face f = a.face;
        double out1 = 0.5 + a.lift + above;
        double su = px / Math.max(1, tw) * w - w / 2;
        double sv = h / 2 - py / Math.max(1, th) * h;
        out[0] = a.x + 0.5 + f.nx * out1 + f.ux * (a.u - 0.5 + su) + f.vx * (a.v - 0.5 + sv);
        out[1] = a.y + 0.5 + f.ny * out1 + f.uy * (a.u - 0.5 + su) + f.vy * (a.v - 0.5 + sv);
        out[2] = a.z + 0.5 + f.nz * out1 + f.uz * (a.u - 0.5 + su) + f.vz * (a.v - 0.5 + sv);
    }

    /** The view direction of yaw and pitch in the game's convention (yaw 0 looks along +Z, pitch up is negative). */
    static void look(float yaw, float pitch, double[] out) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        out[0] = -Math.sin(y) * Math.cos(p);
        out[1] = -Math.sin(p);
        out[2] = Math.cos(y) * Math.cos(p);
    }
}
