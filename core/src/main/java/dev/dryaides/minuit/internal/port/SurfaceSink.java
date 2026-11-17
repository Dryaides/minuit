package dev.dryaides.minuit.internal.port;

/**
 * Where the world pass of {@code WorldTags.surfaces} sends each flat tag of the frame. The port draws one textured
 * quad, depth tested, full bright, in the game's map-in-a-frame render type (position, colour, uv, light). Not API.
 */
@FunctionalInterface
public interface SurfaceSink {

    /**
     * @param texture a texture id the installed image source baked ({@code namespace:path})
     * @param argb    the vertex colour: white, its alpha the tag's fade
     * @param corners twelve world coordinates, bottom-left, bottom-right, top-right, top-left as seen from the
     *                front (counter-clockwise), with uv (0, 1), (1, 1), (1, 0), (0, 0); reused after the call,
     *                so a port that draws later copies it
     */
    void quad(String texture, int argb, double[] corners);
}
