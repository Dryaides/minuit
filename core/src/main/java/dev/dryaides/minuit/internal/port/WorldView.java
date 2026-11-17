package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.internal.Projection;

/** The world as the bubble layer sees it, built by the variant each frame. Not API. */
public interface WorldView {

    /** False on the title screen or while the level loads. */
    boolean inWorld();

    /** Null when no entity has this network id on the client. */
    Speaker speaker(int entityId, float partial);

    /**
     * The camera this frame. World tags need its field of view to be the one the game renders with (sprint,
     * speed and zoom effects included), or a face tag slides off its face when the FOV changes.
     */
    CameraPose camera(float partial);

    boolean firstPerson();

    int guiScale();

    /**
     * The point in normalised device coordinates: x right and y up in -1..1 on screen, z over 1 behind
     * the camera. A variant with the game's own projection overrides it.
     */
    default double[] project(double x, double y, double z) {
        return Projection.ndc(camera(0F), x, y, z);
    }

    /** {@link #project(double, double, double)} into {@code out}; a variant that overrides one overrides both. */
    default void project(double x, double y, double z, double[] out) {
        double[] ndc = project(x, y, z);
        out[0] = ndc[0];
        out[1] = ndc[1];
        out[2] = ndc[2];
    }

    /**
     * True when no block that blocks sight lies on the segment from (x0, y0, z0) to (x1, y1, z1); fluids do not
     * block. Called on client tick for each world tag in range, the eye to the tag's anchor. A variant without
     * a raycast keeps the default: tags then show through walls.
     */
    default boolean clear(double x0, double y0, double z0, double x1, double y1, double z1) {
        return true;
    }

    /**
     * Distance from the camera to the block or entity the crosshair hits (the game's hit result), or
     * {@link Double#POSITIVE_INFINITY} when it hits nothing. A tag farther than this is not aimed.
     */
    default double crosshairHitDistance() {
        return Double.POSITIVE_INFINITY;
    }

    /** True while the player sneaks, for tags that hide meanwhile; false where the port cannot tell. */
    default boolean sneaking() {
        return false;
    }
}
