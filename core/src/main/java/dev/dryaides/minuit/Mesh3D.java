package dev.dryaides.minuit;

import java.util.Arrays;

/**
 * Flat-coloured triangles, quads and lines in world units, kept in plain arrays: a mesh is built once, and drawing
 * it allocates nothing. Faces may also take their colours from a {@link #texture} ({@link #texturedSphere} wraps a
 * world map round a globe), and {@link #marker} puts a dot of fixed size at a point. Lines and markers take a raw
 * colour, a {@link #tone} or a {@link #series} colour of the theme. A face shows from the side where its corners turn counter-clockwise; the other side is
 * skipped. A colour is {@code 0xRRGGBB} or {@code 0xAARRGGBB} with its alpha ignored, as faces are opaque, or
 * {@link #tone(Tone)} for a colour that follows the theme.
 *
 * <pre>{@code
 * Mesh3D mesh = new Mesh3D()
 *         .box(-1, 0, -1, 1, 2, 1, 0xC08040)
 *         .box(-2, 0, -2, 2, 0.25F, 2, Mesh3D.tone(Mesh3D.Tone.PRIMARY))
 *         .grid(0, 4, 8, Mesh3D.tone(Mesh3D.Tone.GRID));
 * }</pre>
 */
@Incubating
public final class Mesh3D {
    /** A colour from the player's theme, read when the picture is drawn. */
    public enum Tone { PRIMARY, ACCENT, GOOD, WARN, BAD, RAISED, TEXT, TRACK, GRID }

    /** Which way a box's or voxel's face looks: used as an index into per-face colours. */
    public static final int EAST = 0;
    public static final int WEST = 1;
    public static final int UP = 2;
    public static final int DOWN = 3;
    public static final int SOUTH = 4;
    public static final int NORTH = 5;
    public static final int FACES = 6;

    private static final float PLANAR = 1e-4F;

    float[] vertices = new float[48];
    int vertexCount;
    /** Four vertex indices per polygon; the last is -1 for a triangle. */
    int[] corners = new int[32];
    float[] normals = new float[24];
    int[] colors = new int[8];
    int polygonCount;
    int triangleCount;
    int[] lineEnds = new int[16];
    int[] lineColors = new int[8];
    int lineCount;
    /** Two per vertex; only the vertices of textured faces carry meaningful values. Null until the first one. */
    float[] uvs;
    /** Per polygon, true when it takes its colours from {@link #texture}. Null until the first textured face. */
    boolean[] textured;
    int[] texture;
    int textureW;
    int textureH;
    int[] markerAt = new int[0];
    int[] markerColors = new int[0];
    int[] markerSizes = new int[0];
    int markerCount;

    private long version;
    private Mat4f transform;
    private float minX = Float.MAX_VALUE;
    private float minY = Float.MAX_VALUE;
    private float minZ = Float.MAX_VALUE;
    private float maxX = -Float.MAX_VALUE;
    private float maxY = -Float.MAX_VALUE;
    private float maxZ = -Float.MAX_VALUE;

    /** The colour value that stands for a tone of the theme. */
    public static int tone(Tone tone) {
        return tone.ordinal() + 1;
    }

    static boolean isTone(int color) {
        return color >>> 24 == 0 && (color & 0xFFFFFF) <= Tone.values().length && (color & 0xFFFFFF) != 0;
    }

    private static final int SERIES_TAG = 0x01000100;

    /**
     * The colour value that stands for a place in the theme's series order, as charts colour their lines: 0 is the
     * first. It follows the theme, and past the eighth the list starts again.
     */
    @Incubating
    public static int series(int order) {
        return SERIES_TAG | Math.floorMod(order, SeriesColors.COUNT);
    }

    static boolean isSeries(int color) {
        return (color & 0xFFFFFF00) == SERIES_TAG;
    }

    /** Applied to what is added from now on. Null for none. Later changes to the transform also apply to later additions. */
    Mesh3D transform(Mat4f transform) {
        this.transform = transform;
        return this;
    }

    /** Moves what is added from now on, after the earlier moves, turns and scales. */
    public Mesh3D move(float x, float y, float z) {
        placement().translate(x, y, z);
        return this;
    }

    /** Turns what is added from now on around the x axis, in degrees. */
    public Mesh3D turnX(float degrees) {
        placement().rotateX(degrees);
        return this;
    }

    /** Turns what is added from now on around the vertical axis, in degrees. */
    public Mesh3D turnY(float degrees) {
        placement().rotateY(degrees);
        return this;
    }

    /** Turns what is added from now on around the z axis, in degrees. */
    public Mesh3D turnZ(float degrees) {
        placement().rotateZ(degrees);
        return this;
    }

    public Mesh3D scale(float by) {
        placement().scale(by);
        return this;
    }

    /** Drops every move, turn and scale: what is added next goes where its coordinates say. */
    public Mesh3D unmoved() {
        transform = null;
        return this;
    }

    private Mat4f placement() {
        if (transform == null) {
            transform = new Mat4f();
        }
        return transform;
    }

    public Mesh3D clear() {
        vertexCount = 0;
        polygonCount = 0;
        triangleCount = 0;
        lineCount = 0;
        markerCount = 0;
        sphereCount = 0;
        minX = Float.MAX_VALUE;
        minY = Float.MAX_VALUE;
        minZ = Float.MAX_VALUE;
        maxX = -Float.MAX_VALUE;
        maxY = -Float.MAX_VALUE;
        maxZ = -Float.MAX_VALUE;
        version++;
        return this;
    }

    public boolean isEmpty() {
        return polygonCount == 0 && lineCount == 0 && markerCount == 0;
    }

    public int vertexCount() { return vertexCount; }
    public int polygonCount() { return polygonCount; }
    /** Polygons counted as triangles: a quad is two. */
    public int triangleCount() { return triangleCount; }
    public int lineCount() { return lineCount; }
    @Incubating
    public int markerCount() { return markerCount; }
    /** Goes up with every change. */
    public long version() { return version; }

    public float minX() { return vertexCount == 0 ? 0F : minX; }
    public float minY() { return vertexCount == 0 ? 0F : minY; }
    public float minZ() { return vertexCount == 0 ? 0F : minZ; }
    public float maxX() { return vertexCount == 0 ? 0F : maxX; }
    public float maxY() { return vertexCount == 0 ? 0F : maxY; }
    public float maxZ() { return vertexCount == 0 ? 0F : maxZ; }
    public float centerX() { return (minX() + maxX()) / 2F; }
    public float centerY() { return (minY() + maxY()) / 2F; }
    public float centerZ() { return (minZ() + maxZ()) / 2F; }

    /** The radius of the sphere round the bounds' centre that holds them. */
    public float radius() {
        float dx = maxX() - minX();
        float dy = maxY() - minY();
        float dz = maxZ() - minZ();
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz) / 2F;
    }

    private int vertex(float x, float y, float z) {
        float wx = x;
        float wy = y;
        float wz = z;
        if (transform != null) {
            wx = transform.applyX(x, y, z);
            wy = transform.applyY(x, y, z);
            wz = transform.applyZ(x, y, z);
        }
        if (vertexCount * 3 == vertices.length) {
            vertices = Arrays.copyOf(vertices, vertices.length * 2);
        }
        int at = vertexCount * 3;
        vertices[at] = wx;
        vertices[at + 1] = wy;
        vertices[at + 2] = wz;
        minX = Math.min(minX, wx);
        minY = Math.min(minY, wy);
        minZ = Math.min(minZ, wz);
        maxX = Math.max(maxX, wx);
        maxY = Math.max(maxY, wy);
        maxZ = Math.max(maxZ, wz);
        return vertexCount++;
    }

    private void polygon(int a, int b, int c, int d, int color) {
        polygon(a, b, c, d, color, false);
    }

    private void polygon(int a, int b, int c, int d, int color, boolean fromTexture) {
        if (polygonCount == colors.length) {
            colors = Arrays.copyOf(colors, polygonCount * 2);
            corners = Arrays.copyOf(corners, polygonCount * 8);
            normals = Arrays.copyOf(normals, polygonCount * 6);
        }
        if (fromTexture && textured == null) {
            textured = new boolean[colors.length];
        }
        if (textured != null && textured.length < colors.length) {
            textured = Arrays.copyOf(textured, colors.length);
        }
        int at = polygonCount * 4;
        corners[at] = a;
        corners[at + 1] = b;
        corners[at + 2] = c;
        corners[at + 3] = d;
        float ux = vertices[b * 3] - vertices[a * 3];
        float uy = vertices[b * 3 + 1] - vertices[a * 3 + 1];
        float uz = vertices[b * 3 + 2] - vertices[a * 3 + 2];
        float vx = vertices[c * 3] - vertices[a * 3];
        float vy = vertices[c * 3 + 1] - vertices[a * 3 + 1];
        float vz = vertices[c * 3 + 2] - vertices[a * 3 + 2];
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1e-12F) {
            return; // no area
        }
        normals[polygonCount * 3] = nx / length;
        normals[polygonCount * 3 + 1] = ny / length;
        normals[polygonCount * 3 + 2] = nz / length;
        colors[polygonCount] = color;
        if (textured != null) {
            textured[polygonCount] = fromTexture;
        }
        polygonCount++;
        triangleCount += d < 0 ? 1 : 2;
        version++;
    }

    public Mesh3D triangle(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, int color) {
        polygon(vertex(ax, ay, az), vertex(bx, by, bz), vertex(cx, cy, cz), -1, color);
        return this;
    }

    /** Four corners in order round the face. Corners off one plane make two triangles, split between the first and third. */
    public Mesh3D quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int color) {
        int a = vertex(ax, ay, az);
        int b = vertex(bx, by, bz);
        int c = vertex(cx, cy, cz);
        int d = vertex(dx, dy, dz);
        if (planar(a, b, c, d)) {
            polygon(a, b, c, d, color);
        } else {
            polygon(a, b, c, -1, color);
            polygon(a, c, d, -1, color);
        }
        return this;
    }

    private boolean planar(int a, int b, int c, int d) {
        float[] v = vertices;
        float ux = v[b * 3] - v[a * 3];
        float uy = v[b * 3 + 1] - v[a * 3 + 1];
        float uz = v[b * 3 + 2] - v[a * 3 + 2];
        float wx = v[c * 3] - v[a * 3];
        float wy = v[c * 3 + 1] - v[a * 3 + 1];
        float wz = v[c * 3 + 2] - v[a * 3 + 2];
        float nx = uy * wz - uz * wy;
        float ny = uz * wx - ux * wz;
        float nz = ux * wy - uy * wx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1e-12F) {
            return false;
        }
        float off = nx * (v[d * 3] - v[a * 3]) + ny * (v[d * 3 + 1] - v[a * 3 + 1]) + nz * (v[d * 3 + 2] - v[a * 3 + 2]);
        return Math.abs(off) / length <= PLANAR * (1F + (float) Math.sqrt(length));
    }

    public Mesh3D line(float ax, float ay, float az, float bx, float by, float bz, int color) {
        int a = vertex(ax, ay, az);
        int b = vertex(bx, by, bz);
        if (lineCount == lineColors.length) {
            lineColors = Arrays.copyOf(lineColors, lineCount * 2);
            lineEnds = Arrays.copyOf(lineEnds, lineCount * 4);
        }
        lineEnds[lineCount * 2] = a;
        lineEnds[lineCount * 2 + 1] = b;
        lineColors[lineCount] = color;
        lineCount++;
        version++;
        return this;
    }

    /** A box with one colour. The corners may come in any order. */
    public Mesh3D box(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        boxFaces(x0, y0, z0, x1, y1, z1, color, color, color, color, color, color);
        return this;
    }

    /** A box with a colour per face, indexed by {@link #EAST} and the others; a face with colour 0 is left out. */
    public Mesh3D box(float x0, float y0, float z0, float x1, float y1, float z1, int[] faces) {
        boxFaces(x0, y0, z0, x1, y1, z1, faces[EAST], faces[WEST], faces[UP], faces[DOWN], faces[SOUTH], faces[NORTH]);
        return this;
    }

    private void boxFaces(float ax, float ay, float az, float bx, float by, float bz, int e, int w, int u, int d, int s, int n) {
        float x0 = Math.min(ax, bx);
        float y0 = Math.min(ay, by);
        float z0 = Math.min(az, bz);
        float x1 = Math.max(ax, bx);
        float y1 = Math.max(ay, by);
        float z1 = Math.max(az, bz);
        if (e != 0) quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, e);
        if (w != 0) quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, w);
        if (u != 0) quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u);
        if (d != 0) quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, d);
        if (s != 0) quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, s);
        if (n != 0) quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, n);
    }

    /** The twelve edges of a box, as lines. */
    public Mesh3D boxEdges(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        line(x0, y0, z0, x1, y0, z0, color);
        line(x0, y1, z0, x1, y1, z0, color);
        line(x0, y0, z1, x1, y0, z1, color);
        line(x0, y1, z1, x1, y1, z1, color);
        line(x0, y0, z0, x0, y1, z0, color);
        line(x1, y0, z0, x1, y1, z0, color);
        line(x0, y0, z1, x0, y1, z1, color);
        line(x1, y0, z1, x1, y1, z1, color);
        line(x0, y0, z0, x0, y0, z1, color);
        line(x1, y0, z0, x1, y0, z1, color);
        line(x0, y1, z0, x0, y1, z1, color);
        line(x1, y1, z0, x1, y1, z1, color);
        return this;
    }

    /** A square of lines on the plane y, reaching {@code extent} from the origin, cut into {@code cells} on each side. */
    public Mesh3D grid(float y, float extent, int cells, int color) {
        return gridAt(0F, y, 0F, extent, cells, color);
    }

    /** {@link #grid} round another centre. */
    public Mesh3D gridAt(float cx, float y, float cz, float extent, int cells, int color) {
        int n = Math.max(1, cells);
        for (int i = 0; i <= n; i++) {
            float at = -extent + 2F * extent * i / n;
            line(cx + at, y, cz - extent, cx + at, y, cz + extent, color);
            line(cx - extent, y, cz + at, cx + extent, y, cz + at, color);
        }
        return this;
    }

    /** A flat round disc, facing up: what a model stands on. */
    public Mesh3D disc(float cx, float y, float cz, float radius, int sides, int color) {
        int n = Math.max(3, sides);
        for (int i = 0; i < n; i++) {
            double a0 = 2D * Math.PI * i / n;
            double a1 = 2D * Math.PI * (i + 1) / n;
            triangle(cx, y, cz,
                    cx + radius * (float) Math.sin(a0), y, cz + radius * (float) Math.cos(a0),
                    cx + radius * (float) Math.sin(a1), y, cz + radius * (float) Math.cos(a1), color);
        }
        return this;
    }

    // ---- textures ----

    /**
     * The picture textured faces take their colours from: {@code width x height} ARGB pixels, row by row from the top.
     * The array is kept, not copied: change its pixels and call {@link #textureChanged()} to show them. A pixel with
     * alpha under 128 leaves a hole in the face. Every textured face of a mesh shares this one picture.
     */
    @Incubating
    public Mesh3D texture(int[] argb, int width, int height) {
        if (argb == null || width <= 0 || height <= 0 || argb.length < width * height) {
            throw new IllegalArgumentException("texture needs width x height pixels");
        }
        texture = argb;
        textureW = width;
        textureH = height;
        version++;
        return this;
    }

    /** Says the texture's pixels changed, so the next picture is made again. */
    @Incubating
    public Mesh3D textureChanged() {
        version++;
        return this;
    }

    @Incubating
    public boolean hasTexture() {
        return texture != null;
    }

    private int uvVertex(float x, float y, float z, float u, float v) {
        int index = vertex(x, y, z);
        int need = vertices.length / 3 * 2;
        if (uvs == null || uvs.length < need) {
            uvs = uvs == null ? new float[need] : Arrays.copyOf(uvs, need);
        }
        uvs[index * 2] = u;
        uvs[index * 2 + 1] = v;
        return index;
    }

    /**
     * A triangle that takes its colours from the {@link #texture}, each corner with its place on the picture: {@code u}
     * from 0 at the left edge to 1 at the right, {@code v} from 0 at the top to 1 at the bottom. Light shades it like
     * any face.
     */
    @Incubating
    public Mesh3D texturedTriangle(float ax, float ay, float az, float au, float av,
                                   float bx, float by, float bz, float bu, float bv,
                                   float cx, float cy, float cz, float cu, float cv) {
        polygon(uvVertex(ax, ay, az, au, av), uvVertex(bx, by, bz, bu, bv), uvVertex(cx, cy, cz, cu, cv), -1, 0, true);
        return this;
    }

    /** Four textured corners in order round the face, kept as two triangles split between the first and third. */
    @Incubating
    public Mesh3D texturedQuad(float ax, float ay, float az, float au, float av,
                               float bx, float by, float bz, float bu, float bv,
                               float cx, float cy, float cz, float cu, float cv,
                               float dx, float dy, float dz, float du, float dv) {
        texturedTriangle(ax, ay, az, au, av, bx, by, bz, bu, bv, cx, cy, cz, cu, cv);
        return texturedTriangle(ax, ay, az, au, av, cx, cy, cz, cu, cv, dx, dy, dz, du, dv);
    }

    // ---- spheres ----

    /** A sphere in one colour, 24 slices round and 12 stacks from pole to pole. */
    @Incubating
    public Mesh3D sphere(float cx, float cy, float cz, float radius, int color) {
        return sphere(cx, cy, cz, radius, 24, 12, color);
    }

    /** A sphere in one colour: {@code slices} round the vertical axis, {@code stacks} from the north pole (+y) down. */
    @Incubating
    public Mesh3D sphere(float cx, float cy, float cz, float radius, int slices, int stacks, int color) {
        return sphereFaces(cx, cy, cz, radius, slices, stacks, color, false);
    }

    /** {@link #texturedSphere(float, float, float, float, int, int)} with 36 slices and 18 stacks. */
    @Incubating
    public Mesh3D texturedSphere(float cx, float cy, float cz, float radius) {
        return texturedSphere(cx, cy, cz, radius, 36, 18);
    }

    /**
     * A sphere wrapped in the {@link #texture} as an equirectangular map (a world map's usual layout): the picture's
     * left edge is longitude -180, its right edge +180, its top the north pole (+y), its bottom the south pole.
     * Longitude 0 faces +z, the camera's side at yaw 0, and longitude grows to the east, towards +x. A point at
     * latitude {@code lat} and longitude {@code lon} in degrees sits at
     * {@code (r cos lat sin lon, r sin lat, r cos lat cos lon)} from the centre; {@link Hit3D#latitude()} reads it back.
     * The texture may be set before or after.
     */
    @Incubating
    public Mesh3D texturedSphere(float cx, float cy, float cz, float radius, int slices, int stacks) {
        return sphereFaces(cx, cy, cz, radius, slices, stacks, 0, true);
    }

    /**
     * The spheres the builders made, for picking against the true surface rather than its facets: per sphere the
     * centre, the north axis scaled to the radius, the longitude-0 axis scaled to the radius, as placed.
     */
    float[] spheres = new float[0];
    /** Per sphere: its first polygon, the polygon after its last, 1 when textured. */
    int[] sphereRanges = new int[0];
    int sphereCount;

    private void recordSphere(float cx, float cy, float cz, float nx, float ny, float nz, float fx, float fy, float fz,
                              int first, int end, boolean tex) {
        if (sphereCount * 9 == spheres.length) {
            spheres = Arrays.copyOf(spheres, Math.max(9, spheres.length * 2));
            sphereRanges = Arrays.copyOf(sphereRanges, Math.max(3, sphereRanges.length * 2));
        }
        float[] s = spheres;
        int at = sphereCount * 9;
        s[at] = cx;
        s[at + 1] = cy;
        s[at + 2] = cz;
        s[at + 3] = nx;
        s[at + 4] = ny;
        s[at + 5] = nz;
        s[at + 6] = fx;
        s[at + 7] = fy;
        s[at + 8] = fz;
        sphereRanges[sphereCount * 3] = first;
        sphereRanges[sphereCount * 3 + 1] = end;
        sphereRanges[sphereCount * 3 + 2] = tex ? 1 : 0;
        sphereCount++;
    }

    private float placedX(float x, float y, float z) { return transform == null ? x : transform.applyX(x, y, z); }
    private float placedY(float x, float y, float z) { return transform == null ? y : transform.applyY(x, y, z); }
    private float placedZ(float x, float y, float z) { return transform == null ? z : transform.applyZ(x, y, z); }

    private Mesh3D sphereFaces(float cx, float cy, float cz, float r, int slices, int stacks, int color, boolean tex) {
        int first = polygonCount;
        sphereFacesOnly(cx, cy, cz, r, slices, stacks, color, tex);
        float ox = placedX(cx, cy, cz);
        float oy = placedY(cx, cy, cz);
        float oz = placedZ(cx, cy, cz);
        recordSphere(ox, oy, oz,
                placedX(cx, cy + r, cz) - ox, placedY(cx, cy + r, cz) - oy, placedZ(cx, cy + r, cz) - oz,
                placedX(cx, cy, cz + r) - ox, placedY(cx, cy, cz + r) - oy, placedZ(cx, cy, cz + r) - oz,
                first, polygonCount, tex);
        return this;
    }

    private void sphereFacesOnly(float cx, float cy, float cz, float r, int slices, int stacks, int color, boolean tex) {
        int n = Math.max(3, slices);
        int m = Math.max(2, stacks);
        for (int j = 0; j < m; j++) {
            double top = Math.PI / 2D - Math.PI * j / m;
            double bottom = Math.PI / 2D - Math.PI * (j + 1) / m;
            float v0 = j / (float) m;
            float v1 = (j + 1) / (float) m;
            float topY = cy + r * (float) Math.sin(top);
            float bottomY = cy + r * (float) Math.sin(bottom);
            for (int i = 0; i < n; i++) {
                double west = -Math.PI + 2D * Math.PI * i / n;
                double east = -Math.PI + 2D * Math.PI * (i + 1) / n;
                float u0 = i / (float) n;
                float u1 = (i + 1) / (float) n;
                float blX = cx + r * (float) (Math.cos(bottom) * Math.sin(west));
                float blZ = cz + r * (float) (Math.cos(bottom) * Math.cos(west));
                float brX = cx + r * (float) (Math.cos(bottom) * Math.sin(east));
                float brZ = cz + r * (float) (Math.cos(bottom) * Math.cos(east));
                float trX = cx + r * (float) (Math.cos(top) * Math.sin(east));
                float trZ = cz + r * (float) (Math.cos(top) * Math.cos(east));
                float tlX = cx + r * (float) (Math.cos(top) * Math.sin(west));
                float tlZ = cz + r * (float) (Math.cos(top) * Math.cos(west));
                float mid = (u0 + u1) / 2F;
                if (j == 0) {
                    if (tex) {
                        texturedTriangle(blX, bottomY, blZ, u0, v1, brX, bottomY, brZ, u1, v1, cx, cy + r, cz, mid, 0F);
                    } else {
                        triangle(blX, bottomY, blZ, brX, bottomY, brZ, cx, cy + r, cz, color);
                    }
                } else if (j == m - 1) {
                    if (tex) {
                        texturedTriangle(cx, cy - r, cz, mid, 1F, trX, topY, trZ, u1, v0, tlX, topY, tlZ, u0, v0);
                    } else {
                        triangle(cx, cy - r, cz, trX, topY, trZ, tlX, topY, tlZ, color);
                    }
                } else if (tex) {
                    texturedQuad(blX, bottomY, blZ, u0, v1, brX, bottomY, brZ, u1, v1, trX, topY, trZ, u1, v0, tlX, topY, tlZ, u0, v0);
                } else {
                    quad(blX, bottomY, blZ, brX, bottomY, brZ, trX, topY, trZ, tlX, topY, tlZ, color);
                }
            }
        }
    }

    // ---- lines and markers ----

    /** Lines through the points {@code x0, y0, z0, x1, y1, z1, ...}, back to the first one when {@code closed}. */
    @Incubating
    public Mesh3D polyline(float[] xyz, boolean closed, int color) {
        int points = xyz.length / 3;
        for (int i = 0; i + 1 < points; i++) {
            line(xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2], xyz[i * 3 + 3], xyz[i * 3 + 4], xyz[i * 3 + 5], color);
        }
        if (closed && points > 2) {
            int last = (points - 1) * 3;
            line(xyz[last], xyz[last + 1], xyz[last + 2], xyz[0], xyz[1], xyz[2], color);
        }
        return this;
    }

    /**
     * A circle of lines round a centre, on the plane square to the direction {@code nx, ny, nz}: an orbit, a ring, a
     * range. {@code 0, 1, 0} lies flat.
     */
    @Incubating
    public Mesh3D circle(float cx, float cy, float cz, float radius, float nx, float ny, float nz, int segments, int color) {
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1e-12F) {
            nx = 0F;
            ny = 1F;
            nz = 0F;
        } else {
            nx /= length;
            ny /= length;
            nz /= length;
        }
        // In-plane axes: u = a x n for an axis a away from the normal, then v = n x u.
        float ax = Math.abs(nx) < 0.9F ? 1F : 0F;
        float ay = Math.abs(nx) < 0.9F ? 0F : 1F;
        float ux = ay * nz;
        float uy = -ax * nz;
        float uz = ax * ny - ay * nx;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul;
        uy /= ul;
        uz /= ul;
        float vx = ny * uz - nz * uy;
        float vy = nz * ux - nx * uz;
        float vz = nx * uy - ny * ux;
        int n = Math.max(3, segments);
        float px = cx + radius * ux;
        float py = cy + radius * uy;
        float pz = cz + radius * uz;
        for (int i = 1; i <= n; i++) {
            double a = 2D * Math.PI * i / n;
            float c = (float) Math.cos(a);
            float s = (float) Math.sin(a);
            float qx = cx + radius * (c * ux + s * vx);
            float qy = cy + radius * (c * uy + s * vy);
            float qz = cz + radius * (c * uz + s * vz);
            line(px, py, pz, qx, qy, qz, color);
            px = qx;
            py = qy;
            pz = qz;
        }
        return this;
    }

    /**
     * Lines of latitude and longitude every {@code stepDegrees} on a sphere, laid as {@link #texturedSphere} lays its
     * map, drawn a hair above the surface so the faces do not hide them.
     */
    @Incubating
    public Mesh3D graticule(float cx, float cy, float cz, float radius, float stepDegrees, int color) {
        float r = radius * 1.006F;
        float step = Math.max(1F, stepDegrees);
        int segments = 48;
        for (float lat = -90F + step; lat < 90F - 1e-3F; lat += step) {
            double a = Math.toRadians(lat);
            circle(cx, cy + r * (float) Math.sin(a), cz, r * (float) Math.cos(a), 0F, 1F, 0F, segments, color);
        }
        for (float lon = -180F; lon < 180F - 1e-3F; lon += step) {
            double l = Math.toRadians(lon);
            float sl = (float) Math.sin(l);
            float cl = (float) Math.cos(l);
            float px = cx;
            float py = cy + r;
            float pz = cz;
            for (int i = 1; i <= segments / 2; i++) {
                double a = Math.PI / 2D - Math.PI * i / (segments / 2D);
                float ca = (float) Math.cos(a);
                float qx = cx + r * ca * sl;
                float qy = cy + r * (float) Math.sin(a);
                float qz = cz + r * ca * cl;
                line(px, py, pz, qx, qy, qz, color);
                px = qx;
                py = qy;
                pz = qz;
            }
        }
        return this;
    }

    /**
     * A square dot at a point, {@code size} picture cells wide whatever the distance (one cell is a GUI unit at the
     * default pixel size), facing the camera. Faces in front hide it: a marker on the far side of a globe does not show.
     */
    @Incubating
    public Mesh3D marker(float x, float y, float z, int size, int color) {
        int at = vertex(x, y, z);
        if (markerCount == markerAt.length) {
            int grown = Math.max(4, markerCount * 2);
            markerAt = Arrays.copyOf(markerAt, grown);
            markerColors = Arrays.copyOf(markerColors, grown);
            markerSizes = Arrays.copyOf(markerSizes, grown);
        }
        markerAt[markerCount] = at;
        markerColors[markerCount] = color;
        markerSizes[markerCount] = Math.max(1, size);
        markerCount++;
        version++;
        return this;
    }

    /** A marker on a sphere at a latitude and longitude in degrees, laid as {@link #texturedSphere} lays its map. */
    @Incubating
    public Mesh3D marker(float cx, float cy, float cz, float radius, float latitude, float longitude, int size, int color) {
        double a = Math.toRadians(latitude);
        double l = Math.toRadians(longitude);
        return marker(cx + radius * (float) (Math.cos(a) * Math.sin(l)), cy + radius * (float) Math.sin(a),
                cz + radius * (float) (Math.cos(a) * Math.cos(l)), size, color);
    }

    // ---- picking ----

    private final double[] rayScratch = new double[2];

    /**
     * The nearest face a ray meets, both sides counted. Fills {@code hit} with the distance along the unit direction,
     * the polygon's index, its texture place u and v (NaN when not textured), and the map place as
     * {@link #texturedSphere} lays it (on any sphere, else the texture place again). False when it meets none. A sphere
     * from {@link #sphere} or {@link #texturedSphere} is met on its true surface, not its facets, so a picked latitude
     * and longitude carry no facet error; the polygon reported is the sphere's first.
     */
    boolean intersect(double ox, double oy, double oz, double dx, double dy, double dz, double[] hit) {
        double best = Double.MAX_VALUE;
        for (int s = 0; s < sphereCount; s++) {
            double t = sphereHit(s, ox, oy, oz, dx, dy, dz);
            if (t > 0D && t < best) {
                best = t;
                hit[0] = t;
                hit[1] = sphereRanges[s * 3];
                sphereMap(s, ox + dx * t, oy + dy * t, oz + dz * t, hit);
            }
        }
        int range = 0;
        for (int i = 0; i < polygonCount; i++) {
            while (range < sphereCount && sphereRanges[range * 3 + 1] <= i) {
                range++;
            }
            if (range < sphereCount && sphereRanges[range * 3] <= i) {
                continue;
            }
            int at = i * 4;
            int count = corners[at + 3] < 0 ? 3 : 4;
            for (int k = 2; k < count; k++) {
                int a = corners[at];
                int b = corners[at + k - 1];
                int c = corners[at + k];
                double t = triangleHit(a, b, c, ox, oy, oz, dx, dy, dz);
                if (t > 0D && t < best) {
                    best = t;
                    hit[0] = t;
                    hit[1] = i;
                    boolean tex = textured != null && textured[i] && uvs != null;
                    double w1 = rayScratch[0];
                    double w2 = rayScratch[1];
                    hit[2] = tex ? (1D - w1 - w2) * uvs[a * 2] + w1 * uvs[b * 2] + w2 * uvs[c * 2] : Double.NaN;
                    hit[3] = tex ? (1D - w1 - w2) * uvs[a * 2 + 1] + w1 * uvs[b * 2 + 1] + w2 * uvs[c * 2 + 1] : Double.NaN;
                    hit[4] = hit[2];
                    hit[5] = hit[3];
                }
            }
        }
        return best != Double.MAX_VALUE;
    }

    /** Distance along the unit ray to the sphere's near side, or its far side from inside; -1 when it misses. */
    private double sphereHit(int s, double ox, double oy, double oz, double dx, double dy, double dz) {
        float[] p = spheres;
        int at = s * 9;
        double r2 = (double) p[at + 3] * p[at + 3] + (double) p[at + 4] * p[at + 4] + (double) p[at + 5] * p[at + 5];
        double qx = ox - p[at];
        double qy = oy - p[at + 1];
        double qz = oz - p[at + 2];
        double b = qx * dx + qy * dy + qz * dz;
        double c = qx * qx + qy * qy + qz * qz - r2;
        double disc = b * b - c;
        if (disc < 0D) {
            return -1D;
        }
        double root = Math.sqrt(disc);
        double t = -b - root;
        return t > 0D ? t : -b + root;
    }

    /**
     * The map place of a point on a sphere, as {@link #texturedSphere} lays its map, in hit[4] and hit[5]; the same in
     * hit[2] and hit[3] when the sphere is textured, NaN there for a one-colour sphere.
     */
    private void sphereMap(int s, double x, double y, double z, double[] hit) {
        float[] p = spheres;
        int at = s * 9;
        double nx = p[at + 3];
        double ny = p[at + 4];
        double nz = p[at + 5];
        double fx = p[at + 6];
        double fy = p[at + 7];
        double fz = p[at + 8];
        double ex = ny * fz - nz * fy;
        double ey = nz * fx - nx * fz;
        double ez = nx * fy - ny * fx;
        double qx = x - p[at];
        double qy = y - p[at + 1];
        double qz = z - p[at + 2];
        double north = qx * nx + qy * ny + qz * nz;
        double front = qx * fx + qy * fy + qz * fz;
        double east = qx * ex + qy * ey + qz * ez;
        double radius = Math.sqrt(nx * nx + ny * ny + nz * nz);
        // The east axis is north x front, so it carries the radius twice; front and north carry it once.
        double latitude = Math.atan2(north, Math.hypot(front, east / radius));
        double longitude = Math.atan2(east / radius, front);
        hit[4] = (longitude + Math.PI) / (2D * Math.PI);
        hit[5] = (Math.PI / 2D - latitude) / Math.PI;
        boolean tex = sphereRanges[s * 3 + 2] != 0;
        hit[2] = tex ? hit[4] : Double.NaN;
        hit[3] = tex ? hit[5] : Double.NaN;
    }

    /** Moller and Trumbore's test, with a small margin so a ray through a shared edge or corner still meets a face. */
    private double triangleHit(int a, int b, int c, double ox, double oy, double oz, double dx, double dy, double dz) {
        float[] v = vertices;
        double ax = v[a * 3];
        double ay = v[a * 3 + 1];
        double az = v[a * 3 + 2];
        double e1x = v[b * 3] - ax;
        double e1y = v[b * 3 + 1] - ay;
        double e1z = v[b * 3 + 2] - az;
        double e2x = v[c * 3] - ax;
        double e2y = v[c * 3 + 1] - ay;
        double e2z = v[c * 3 + 2] - az;
        double px = dy * e2z - dz * e2y;
        double py = dz * e2x - dx * e2z;
        double pz = dx * e2y - dy * e2x;
        double det = e1x * px + e1y * py + e1z * pz;
        if (Math.abs(det) < 1e-12D) {
            return -1D;
        }
        double inv = 1D / det;
        double tx = ox - ax;
        double ty = oy - ay;
        double tz = oz - az;
        double w1 = (tx * px + ty * py + tz * pz) * inv;
        double margin = 1e-6D;
        if (w1 < -margin || w1 > 1D + margin) {
            return -1D;
        }
        double qx = ty * e1z - tz * e1y;
        double qy = tz * e1x - tx * e1z;
        double qz = tx * e1y - ty * e1x;
        double w2 = (dx * qx + dy * qy + dz * qz) * inv;
        if (w2 < -margin || w1 + w2 > 1D + margin) {
            return -1D;
        }
        rayScratch[0] = w1;
        rayScratch[1] = w2;
        return (e2x * qx + e2y * qy + e2z * qz) * inv;
    }

    /**
     * Copies another mesh's faces, lines and markers into this one, through the current transform. A textured face
     * keeps its place on the picture, and this mesh takes the other's texture when it has none.
     */
    public Mesh3D add(Mesh3D other) {
        if (texture == null && other.texture != null) {
            texture = other.texture;
            textureW = other.textureW;
            textureH = other.textureH;
        }
        int offset = polygonCount;
        for (int s = 0; s < other.sphereCount; s++) {
            float[] p = other.spheres;
            int at = s * 9;
            float ox = placedX(p[at], p[at + 1], p[at + 2]);
            float oy = placedY(p[at], p[at + 1], p[at + 2]);
            float oz = placedZ(p[at], p[at + 1], p[at + 2]);
            float nx = p[at] + p[at + 3];
            float ny = p[at + 1] + p[at + 4];
            float nz = p[at + 2] + p[at + 5];
            float fx = p[at] + p[at + 6];
            float fy = p[at + 1] + p[at + 7];
            float fz = p[at + 2] + p[at + 8];
            recordSphere(ox, oy, oz,
                    placedX(nx, ny, nz) - ox, placedY(nx, ny, nz) - oy, placedZ(nx, ny, nz) - oz,
                    placedX(fx, fy, fz) - ox, placedY(fx, fy, fz) - oy, placedZ(fx, fy, fz) - oz,
                    offset + other.sphereRanges[s * 3], offset + other.sphereRanges[s * 3 + 1], other.sphereRanges[s * 3 + 2] != 0);
        }
        for (int i = 0; i < other.polygonCount; i++) {
            int at = i * 4;
            int[] c = other.corners;
            float[] v = other.vertices;
            if (other.textured != null && other.textured[i]) {
                float[] uv = other.uvs;
                int a = uvVertex(v[c[at] * 3], v[c[at] * 3 + 1], v[c[at] * 3 + 2], uv[c[at] * 2], uv[c[at] * 2 + 1]);
                int b = uvVertex(v[c[at + 1] * 3], v[c[at + 1] * 3 + 1], v[c[at + 1] * 3 + 2], uv[c[at + 1] * 2], uv[c[at + 1] * 2 + 1]);
                int t = uvVertex(v[c[at + 2] * 3], v[c[at + 2] * 3 + 1], v[c[at + 2] * 3 + 2], uv[c[at + 2] * 2], uv[c[at + 2] * 2 + 1]);
                polygon(a, b, t, -1, 0, true);
                continue;
            }
            int a = vertex(v[c[at] * 3], v[c[at] * 3 + 1], v[c[at] * 3 + 2]);
            int b = vertex(v[c[at + 1] * 3], v[c[at + 1] * 3 + 1], v[c[at + 1] * 3 + 2]);
            int t = vertex(v[c[at + 2] * 3], v[c[at + 2] * 3 + 1], v[c[at + 2] * 3 + 2]);
            int d = c[at + 3] < 0 ? -1 : vertex(v[c[at + 3] * 3], v[c[at + 3] * 3 + 1], v[c[at + 3] * 3 + 2]);
            polygon(a, b, t, d, other.colors[i]);
        }
        for (int i = 0; i < other.markerCount; i++) {
            float[] v = other.vertices;
            int p = other.markerAt[i] * 3;
            marker(v[p], v[p + 1], v[p + 2], other.markerSizes[i], other.markerColors[i]);
        }
        for (int i = 0; i < other.lineCount; i++) {
            float[] v = other.vertices;
            int a = other.lineEnds[i * 2] * 3;
            int b = other.lineEnds[i * 2 + 1] * 3;
            line(v[a], v[a + 1], v[a + 2], v[b], v[b + 1], v[b + 2], other.lineColors[i]);
        }
        return this;
    }
}
