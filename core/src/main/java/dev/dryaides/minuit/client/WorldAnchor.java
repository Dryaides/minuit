package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;

/**
 * Where a {@link WorldTag} sits in the world: a point on a block face, a free point, or over an entity's head.
 * Immutable; {@link #at} and {@link #lift} return a new anchor.
 *
 * <pre>{@code
 * WorldAnchor.face(x, y, z, WorldAnchor.Face.NORTH).at(0.5, 0.75).lift(0.1);
 * WorldAnchor.point(0.5, 70, 0.5);
 * WorldAnchor.entity(entity.getId(), 0.5);
 * }</pre>
 */
@Incubating
public final class WorldAnchor {

    /**
     * A block face, in the game's {@code Direction} order. On a side face {@code u} runs left to right and
     * {@code v} bottom to top as a player outside the face sees it; on UP, {@code u} runs to +X and {@code v}
     * to north (-Z); on DOWN, {@code u} to +X and {@code v} to south (+Z).
     */
    @Incubating
    public enum Face {
        DOWN(0, -1, 0, 1, 0, 0, 0, 0, 1),
        UP(0, 1, 0, 1, 0, 0, 0, 0, -1),
        NORTH(0, 0, -1, -1, 0, 0, 0, 1, 0),
        SOUTH(0, 0, 1, 1, 0, 0, 0, 1, 0),
        WEST(-1, 0, 0, 0, 0, 1, 0, 1, 0),
        EAST(1, 0, 0, 0, 0, -1, 0, 1, 0);

        final int nx, ny, nz, ux, uy, uz, vx, vy, vz;

        Face(int nx, int ny, int nz, int ux, int uy, int uz, int vx, int vy, int vz) {
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
            this.ux = ux;
            this.uy = uy;
            this.uz = uz;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
        }
    }

    enum Kind { FACE, POINT, ENTITY }

    final Kind kind;
    final double x;
    final double y;
    final double z;
    final Face face;
    final double u;
    final double v;
    final double lift;
    final int entityId;

    private WorldAnchor(Kind kind, double x, double y, double z, Face face, double u, double v, double lift, int entityId) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.face = face;
        this.u = u;
        this.v = v;
        this.lift = lift;
        this.entityId = entityId;
    }

    /** The centre of this face of the block at (x, y, z), 0.05 blocks off it. */
    @Incubating
    public static WorldAnchor face(int x, int y, int z, Face face) {
        return new WorldAnchor(Kind.FACE, x, y, z, face, 0.5, 0.5, 0.05, 0);
    }

    /** A point of the face, 0 to 1 across and up it (see {@link Face}); face anchors only. */
    @Incubating
    public WorldAnchor at(double u, double v) {
        requireFace();
        return new WorldAnchor(this.kind, this.x, this.y, this.z, this.face, u, v, this.lift, 0);
    }

    /** How far off the face, in blocks, outward; face anchors only. */
    @Incubating
    public WorldAnchor lift(double blocks) {
        requireFace();
        return new WorldAnchor(this.kind, this.x, this.y, this.z, this.face, this.u, this.v, blocks, 0);
    }

    @Incubating
    public static WorldAnchor point(double x, double y, double z) {
        return new WorldAnchor(Kind.POINT, x, y, z, null, 0, 0, 0, 0);
    }

    /** {@code over} blocks above the top of the entity with this network id; hidden while the client has no such entity. */
    @Incubating
    public static WorldAnchor entity(int networkId, double over) {
        return new WorldAnchor(Kind.ENTITY, 0, over, 0, null, 0, 0, 0, networkId);
    }

    /** The face, or null for a point or entity anchor. */
    @Incubating
    public Face face() {
        return this.face;
    }

    private void requireFace() {
        if (this.kind != Kind.FACE) {
            throw new IllegalStateException("at and lift apply to face anchors only");
        }
    }

    /** Writes the anchor point into {@code out}; false when its entity is gone. */
    boolean resolve(WorldView view, float partial, double[] out) {
        switch (this.kind) {
            case FACE -> {
                Face f = this.face;
                double out1 = 0.5 + this.lift;
                out[0] = this.x + 0.5 + f.nx * out1 + f.ux * (this.u - 0.5) + f.vx * (this.v - 0.5);
                out[1] = this.y + 0.5 + f.ny * out1 + f.uy * (this.u - 0.5) + f.vy * (this.v - 0.5);
                out[2] = this.z + 0.5 + f.nz * out1 + f.uz * (this.u - 0.5) + f.vz * (this.v - 0.5);
                return true;
            }
            case POINT -> {
                out[0] = this.x;
                out[1] = this.y;
                out[2] = this.z;
                return true;
            }
            default -> {
                Speaker s = view.speaker(this.entityId, partial);
                if (s == null || !s.alive()) {
                    return false;
                }
                out[0] = s.x();
                out[1] = s.y() + s.bbHeight() + this.y;
                out[2] = s.z();
                return true;
            }
        }
    }

    /** False when the eye is behind the face's plane; true for point and entity anchors. */
    boolean seenFrom(double ex, double ey, double ez) {
        if (this.kind != Kind.FACE) {
            return true;
        }
        Face f = this.face;
        double px = this.x + 0.5 + f.nx * 0.5;
        double py = this.y + 0.5 + f.ny * 0.5;
        double pz = this.z + 0.5 + f.nz * 0.5;
        return (ex - px) * f.nx + (ey - py) * f.ny + (ez - pz) * f.nz > 0;
    }
}
