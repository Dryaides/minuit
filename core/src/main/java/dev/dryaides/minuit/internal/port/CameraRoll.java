package dev.dryaides.minuit.internal.port;

import java.util.function.DoubleSupplier;

/**
 * The camera roll of the frame being drawn, in degrees (positive turns what sits right of the view axis up the
 * screen): the source a mod registered through {@code HudCamera.rollSource}, else what the loader's camera-angles
 * event leaves once every mod has had its say, 0 on loaders without such an event. Not API.
 */
public final class CameraRoll {

    private static float degrees;
    private static volatile DoubleSupplier source;

    private CameraRoll() {
    }

    public static float degrees() {
        DoubleSupplier s = source;
        if (s != null) {
            double v = s.getAsDouble();
            if (Double.isFinite(v)) {
                return (float) v;
            }
        }
        return degrees;
    }

    public static void degrees(float roll) {
        degrees = roll;
    }

    public static void source(DoubleSupplier rollSource) {
        source = rollSource;
    }
}
