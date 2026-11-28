package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.widget.Scene3DComponent;

/**
 * Where a ray from the screen met a mesh of a {@link Scene3DComponent}: the mesh, the point in world units, how far
 * from the camera, and on a textured face its place on the picture. {@link Scene3DComponent#pick} makes one.
 *
 * <pre>{@code
 * scene.onClick(hit -> words.say("Picked " + hit.latitude() + ", " + hit.longitude()));
 * }</pre>
 */
@Incubating
public final class Hit3D {
    private final Mesh3D mesh;
    private final int meshIndex;
    private final int polygon;
    private final float x;
    private final float y;
    private final float z;
    private final float distance;
    private final float u;
    private final float v;
    private final float mapU;
    private final float mapV;

    public Hit3D(Mesh3D mesh, int meshIndex, int polygon, float x, float y, float z, float distance, float u, float v,
          float mapU, float mapV) {
        this.mesh = mesh;
        this.meshIndex = meshIndex;
        this.polygon = polygon;
        this.x = x;
        this.y = y;
        this.z = z;
        this.distance = distance;
        this.u = u;
        this.v = v;
        this.mapU = mapU;
        this.mapV = mapV;
    }

    /** The mesh hit. */
    @Incubating
    public Mesh3D mesh() { return mesh; }
    /** The mesh's place in the scene, in the order {@link Scene3DComponent#mesh} and {@link Scene3DComponent#addMesh} added them. */
    @Incubating
    public int meshIndex() { return meshIndex; }
    /** The face's index in the mesh, in the order its faces were added; a quad off one plane counts as two. */
    @Incubating
    public int polygon() { return polygon; }
    /** Where the ray meets the face, in the scene's world units ({@link #y()}, {@link #z()} likewise). */
    @Incubating
    public float x() { return x; }
    @Incubating
    public float y() { return y; }
    @Incubating
    public float z() { return z; }
    /** From the camera's eye (perspective) or its image plane (parallel) to the point, in world units. */
    @Incubating
    public float distance() { return distance; }
    /** True when the face has a texture, so {@link #u()} and {@link #v()} hold a texture point; false leaves them NaN. */
    @Incubating
    public boolean textured() { return !Float.isNaN(u); }
    /** Across the texture, 0 at its left edge to 1 at its right; NaN on a face with no texture. */
    @Incubating
    public float u() { return u; }
    /** Down the texture, 0 at its top to 1 at its bottom; NaN on a face with no texture. */
    @Incubating
    public float v() { return v; }

    /**
     * On a sphere from {@link Mesh3D#sphere} or {@link Mesh3D#texturedSphere}, the latitude in degrees, +90 at the
     * north pole; elsewhere read from the texture place, NaN off a texture.
     */
    @Incubating
    public float latitude() {
        return 90F - mapV * 180F;
    }

    /** As {@link #latitude}, the longitude in degrees from -180 to +180, east positive. */
    @Incubating
    public float longitude() {
        return mapU * 360F - 180F;
    }

    @Override
    public String toString() {
        return "Hit3D[mesh " + meshIndex + ", polygon " + polygon + ", " + x + ", " + y + ", " + z + ", distance " + distance + "]";
    }
}
