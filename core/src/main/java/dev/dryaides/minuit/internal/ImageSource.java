package dev.dryaides.minuit.internal;

public interface ImageSource {

    record Pixels(int w, int h, int[] argb) {
    }

    Pixels read(String id);

    String bake(String key, Pixels image);

    default void drop(String texture) {
    }

    default void reload() {
    }
}
