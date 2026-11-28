package dev.dryaides.minuit.internal;

import java.util.HashMap;
import java.util.Map;

// Render thread only. Bakes are forgotten when ImageFamily.generation() moves.
public final class Masks {

    private static final Map<String, String> BAKED = new HashMap<>();
    private static int seen = ImageFamily.generation();

    private Masks() {
    }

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

    public static ImageSource.Pixels whiten(ImageSource.Pixels img) {
        int[] in = img.argb();
        int[] out = new int[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i] | 0x00FFFFFF;
        }
        return new ImageSource.Pixels(img.w(), img.h(), out);
    }
}
