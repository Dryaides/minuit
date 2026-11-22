package dev.dryaides.minuit.internal;

/**
 * How an entity preview sits in its box: the model scale, the pitch as a tilt in radians (negated: under the
 * port's mirrored transform a positive X turn tips the top away, and a positive pitch looks from above), and the pivot in
 * entity space that the port puts on the box centre and turns the model about. Not API.
 *
 * <p>A port draws {@code translate(box centre) . scale(s, s, -s) . rotate(Z pi . X tilt . Y yaw) . translate(-pivot)}.
 */
public record EntityPose(float size, float tilt, float pivotX, float pivotY, float pivotZ) {

    /** Degrees the preview may tilt either way; {@code EntityPreviewComponent} clamps to it. */
    public static final float MAX_PITCH = 30F;

    /** Share of the box the model may fill, on each axis. */
    public static final float FILL = 0.9F;

    /**
     * True: the model fits its bounding cylinder at the worst tilt, so its size never changes while the user
     * turns it. False: it fits the current yaw and pitch, and grows and shrinks as it turns.
     */
    public static final boolean FIXED_WHILE_TURNING = true;

    /** Blocks above the hitbox the model may reach (hair, hat, a model taller than its box). */
    private static final float HEAD_ROOM = 0.25F;

    /**
     * Model length over hitbox width, seen from the side: a pig is 24 px of body and head on a 0.9 block
     * hitbox, a player's arms span 16 px on a 0.6 block one.
     */
    private static final float REACH = 1.7F;

    /** Fits the recorded model; the caller checks {@link ModelBounds#usable()} first and uses {@link #ofHitbox} if not. */
    public static EntityPose of(int x0, int y0, int x1, int y1, ModelBounds model, float yaw, float pitch) {
        float tilt = (float) Math.toRadians(-pitch);
        float h = model.halfHeight();
        float halfWidth, halfHeight;
        if (FIXED_WHILE_TURNING) {
            float r = model.radius();
            float worst = (float) Math.min(Math.atan2(r, h), Math.toRadians(MAX_PITCH));
            halfWidth = r;
            halfHeight = (float) (h * Math.cos(worst) + r * Math.sin(worst));
        } else {
            float[] extents = model.halfExtentsAt((float) Math.toRadians(-yaw));
            halfWidth = extents[0];
            halfHeight = (float) (h * Math.cos(tilt) + extents[1] * Math.abs(Math.sin(tilt)));
        }
        float size = Math.min(FILL * (x1 - x0) / (2F * Math.max(0.01F, halfWidth)),
                FILL * (y1 - y0) / (2F * Math.max(0.01F, halfHeight)));
        return new EntityPose(size, tilt, model.centreX(), model.centreY(), model.centreZ());
    }

    /** The fit from the hitbox alone, for an entity whose model could not be recorded. */
    public static EntityPose ofHitbox(int x0, int y0, int x1, int y1, float boxWidth, float boxHeight, float pitch) {
        float span = Math.max(0.1F, boxHeight) + HEAD_ROOM;
        float size = Math.min((y1 - y0) * 0.8F / span, (x1 - x0) * 0.9F / (Math.max(0.1F, boxWidth) * REACH));
        return new EntityPose(size, (float) Math.toRadians(-pitch), 0F, span / 2F, 0F);
    }
}
