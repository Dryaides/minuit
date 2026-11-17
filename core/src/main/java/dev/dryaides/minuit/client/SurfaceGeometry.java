package dev.dryaides.minuit.client;

/**
 * Where a {@link WorldTag.Mode#SURFACE} tag lies on its block face and where the crosshair ray meets it. Plain
 * doubles, world coordinates. The face's axes come from {@link WorldAnchor.Face}: n outward, u left to right and
 * v bottom to top as seen from outside, u x v = n.
 */
final class SurfaceGeometry {

    private SurfaceGeometry() {
    }

    /** Width on the face in blocks: {@link WorldTag#worldWidth}, else one tag pixel per block texel. */
    static double width(WorldTag t) {
        return t.worldWidth > 0 ? t.worldWidth : t.width() / 16.0;
    }

    /** Height on the face in blocks, keeping the content's aspect. */
    static double height(WorldTag t) {
        return width(t) * t.height() / Math.max(1, t.width());
    }

    /**
     * The four corners of a {@code w} by {@code h} block rectangle centred on the face anchor {@code a}, into
     * {@code out[12]}: bottom-left, bottom-right, top-right, top-left as seen from outside, so counter-clockwise
     * from the front. Texture v runs down: their uv are (0, 1), (1, 1), (1, 0), (0, 0).
     */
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

    /**
     * The distance along the ray from the eye (ex, ey, ez), direction (dx, dy, dz) of length 1, to the
     * {@code w} by {@code h} rectangle on face anchor {@code a}; -1 when it misses or meets the face from behind.
     * On a hit, {@code uv[0]} is 0 to 1 left to right and {@code uv[1]} 0 to 1 top to bottom, as on the texture.
     */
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

    /** The view direction of yaw and pitch in the game's convention (yaw 0 looks along +Z, pitch up is negative). */
    static void look(float yaw, float pitch, double[] out) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        out[0] = -Math.sin(y) * Math.cos(p);
        out[1] = -Math.sin(p);
        out[2] = Math.cos(y) * Math.cos(p);
    }
}
