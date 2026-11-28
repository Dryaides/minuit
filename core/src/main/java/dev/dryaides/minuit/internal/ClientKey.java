package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Feature;

import java.util.Map;
import java.util.function.Function;

public final class ClientKey<T> {

    private final String key;
    private final T fallback;
    private final boolean fromPack;
    private final Function<Object, T> read;
    private final Function<T, Object> write;
    private final Feature feature;
    private final T asked;

    public ClientKey(String key, T fallback, boolean fromPack, Function<Object, T> read, Function<T, Object> write) {
        this(key, fallback, fromPack, read, write, null, null);
    }

    private ClientKey(String key, T fallback, boolean fromPack, Function<Object, T> read, Function<T, Object> write,
                      Feature feature, T asked) {
        this.key = key;
        this.fallback = fallback;
        this.fromPack = fromPack;
        this.read = read;
        this.write = write;
        this.feature = feature;
        this.asked = asked;
    }

    public ClientKey<T> askedAs(Feature feature, T value) {
        return new ClientKey<>(key, fallback, fromPack, read, write, feature, value);
    }

    public Feature feature() {
        return feature;
    }

    public T asked() {
        return asked;
    }

    public static ClientKey<Boolean> flag(String key, boolean fallback, boolean fromPack) {
        return new ClientKey<>(key, fallback, fromPack, v -> v instanceof Boolean b ? b : null, b -> b);
    }

    public static ClientKey<Integer> number(String key, int fallback, int min, int max) {
        return new ClientKey<>(key, fallback, false,
                v -> v instanceof Number n ? Math.max(min, Math.min(max, n.intValue())) : null,
                n -> Math.max(min, Math.min(max, n)));
    }

    public static ClientKey<String> text(String key) {
        return new ClientKey<>(key, null, false, v -> v instanceof String s ? s : null, s -> s);
    }

    public static <E extends Enum<E>> ClientKey<E> named(String key, E fallback, boolean fromPack,
                                                       Function<String, E> parse) {
        return new ClientKey<>(key, fallback, fromPack, v -> v instanceof String s ? parse.apply(s) : null,
                e -> e.name().toLowerCase(java.util.Locale.ROOT));
    }

    public String key() {
        return key;
    }

    public T fallback() {
        return fallback;
    }

    public boolean fromPack() {
        return fromPack;
    }

    public T read(Object plain) {
        return plain == null ? null : read.apply(plain);
    }

    public Object write(T value) {
        return write.apply(value);
    }

    public static Object field(Object plain, String name) {
        return plain instanceof Map<?, ?> m ? m.get(name) : null;
    }
}
