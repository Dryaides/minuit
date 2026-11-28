package dev.dryaides.minuit.internal.port;

/**
 * Where the world pass of {@code WorldTags.surfaces} sends each flat tag of the frame. The port draws one textured
 * quad, depth tested, full bright, in the game's map-in-a-frame render type (position, colour, uv, light). Not API.
 */
@FunctionalInterface
public interface SurfaceSink {

    void quad(String texture, int argb, double[] corners);

    /**
     * One string of a flat tag, drawn after its quad with the game's font, full bright, depth tested, polygon
     * offset. The port translates to {@code origin} (world coordinates of the string's top-left, already lifted off
     * the quad), rotates by {@code yaw} degrees about +Y then {@code pitch} degrees about +X (right-handed), scales
     * by ({@code scale}, {@code -scale}, {@code scale}) and draws {@code text} at (0, 0) without shadow: font x then
     * runs along the face left to right and font y down the face. A port without it draws no text.
     *
     * @param argb  the colour, its alpha the tag's fade times the text's own
     * @param scale blocks per font pixel
     */
    default void text(String text, int argb, double[] origin, float yaw, float pitch, float scale) {
    }
}
