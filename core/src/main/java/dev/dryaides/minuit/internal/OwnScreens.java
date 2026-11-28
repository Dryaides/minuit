package dev.dryaides.minuit.internal;

import java.util.Set;
import java.util.TreeSet;

public final class OwnScreens {

    public static final ClientKey<Set<String>> KEY = new ClientKey<>("ownScreenMods", Set.of(), true,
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

    private OwnScreens() {
    }
}
