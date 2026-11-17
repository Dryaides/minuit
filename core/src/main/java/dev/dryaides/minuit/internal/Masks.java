package dev.dryaides.minuit.internal;

import java.util.HashMap;
import java.util.Map;

/**
 * The white copies {@code Draw.maskOf} hands out: one bake per texture through {@link ImageFamily#source()},
 * forgotten when {@link ImageFamily#generation()} moves (the source freed every bake on reload). Render thread
 * only. Not API.
 */
public final class Masks {

    private static final Map<String, String> BAKED = new HashMap<>();
    private static int seen = ImageFamily.generation();

    private Masks() {
    }

    /** The mask's texture id, or null when no source is installed or the texture's pixels are not readable yet. */
    public static String of(String texture) {
        int generation = ImageFamily.generation();
        if (seen != generation) {
            seen = generation;
            BAKED.clear();
        }
        String id = BAKED.get(texture);
        if (id != null) {
            return id;
        }
        ImageSource src = ImageFamily.source();
        if (src == null) {
            return null;
        }
        ImageSource.Pixels img = src.read(texture);
        if (img == null) {
            return null;
        }
        id = src.bake("mask/" + texture.replace(':', '/'), whiten(img));
        BAKED.put(texture, id);
        return id;
    }

    /** Every texel white, its alpha kept; the same in ARGB and ABGR order. */
    public static ImageSource.Pixels whiten(ImageSource.Pixels img) {
        int[] in = img.argb();
        int[] out = new int[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i] | 0x00FFFFFF;
        }
        return new ImageSource.Pixels(img.w(), img.h(), out);
    }
}
