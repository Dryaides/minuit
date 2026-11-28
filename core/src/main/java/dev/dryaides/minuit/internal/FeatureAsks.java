package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Feature;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class FeatureAsks {

    public static final String METADATA_KEY = "minuit_features";

    public static final ClientKey<Set<String>> WITHHELD = new ClientKey<>("withheldMods", Set.of(), true,
            v -> {
                if (!(v instanceof java.util.List<?> list)) {
                    return null;
                }
                Set<String> ids = new TreeSet<>();
                list.forEach(x -> {
                    if (x instanceof String id && !id.isBlank()) {
                        ids.add(id);
                    }
                });
                return Set.copyOf(ids);
            },
            ids -> new java.util.ArrayList<>(new TreeSet<>(ids)));

    private static final Map<Feature, Set<String>> BY = new EnumMap<>(Feature.class);
    private static final Map<String, String> NAMES = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile Runnable changed = () -> { };

    private FeatureAsks() {
    }

    public static void onChange(Runnable then) {
        changed = then == null ? () -> { } : then;
    }

    public static void ask(String modId, Feature feature) {
        if (feature == Feature.MENUS) {
            throw new IllegalArgumentException("MENUS is the modpack's menu art; a mod cannot ask for it");
        }
        boolean added;
        synchronized (BY) {
            added = BY.computeIfAbsent(feature, f -> new TreeSet<>()).add(modId);
        }
        if (added) {
            changed.run();
        }
    }

    public static void drop(String modId, Feature feature) {
        boolean removed;
        synchronized (BY) {
            Set<String> mods = BY.get(feature);
            removed = mods != null && mods.remove(modId);
            if (mods != null && mods.isEmpty()) {
                BY.remove(feature);
            }
        }
        if (removed) {
            changed.run();
        }
    }

    public static Set<Feature> now() {
        synchronized (BY) {
            return BY.isEmpty() ? EnumSet.noneOf(Feature.class) : EnumSet.copyOf(BY.keySet());
        }
    }

    public static Map<Feature, Set<String>> all() {
        synchronized (BY) {
            Map<Feature, Set<String>> out = new EnumMap<>(Feature.class);
            BY.forEach((f, mods) -> out.put(f, Set.copyOf(mods)));
            return out;
        }
    }

    public static Map<String, Set<Feature>> byMod() {
        Map<String, Set<Feature>> out = new java.util.TreeMap<>();
        all().forEach((f, mods) -> mods.forEach(m -> out.computeIfAbsent(m, k -> EnumSet.noneOf(Feature.class)).add(f)));
        return out;
    }

    public static void name(String modId, String displayName) {
        if (displayName != null && !displayName.isBlank()) {
            NAMES.put(modId, displayName);
        }
    }

    public static String nameOf(String modId) {
        return NAMES.getOrDefault(modId, modId);
    }

    public static Set<String> askers(Feature feature) {
        synchronized (BY) {
            Set<String> mods = BY.get(feature);
            return mods == null ? Set.of() : Set.copyOf(mods);
        }
    }

    public static void fromMetadata(String modId, Object value) {
        for (String name : names(value)) {
            Feature feature = parse(name);
            if (feature == null || feature == Feature.MENUS) {
                GameLog.info("minuit: " + modId + " asks for \"" + name + "\" in " + METADATA_KEY
                        + ", which this minuit does not turn on for mods; skipped");
            } else {
                ask(modId, feature);
            }
        }
    }

    static Feature parse(String name) {
        try {
            return Feature.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Set<String> names(Object value) {
        Set<String> names = new TreeSet<>();
        if (value instanceof Iterable<?> list) {
            list.forEach(v -> names.addAll(names(v)));
        } else if (value instanceof Object[] array) {
            for (Object v : array) {
                names.addAll(names(v));
            }
        } else if (value != null) {
            for (String part : value.toString().split(",")) {
                if (!part.isBlank()) {
                    names.add(part.trim());
                }
            }
        }
        return names;
    }

    static void clear() {
        synchronized (BY) {
            BY.clear();
        }
        NAMES.clear();
    }
}
