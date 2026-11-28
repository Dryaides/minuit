package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import java.util.Objects;
import java.util.function.Supplier;

/** One remembered {@link Tip}: the same key gives back the same tip, so a per-frame caller builds nothing. */
@Incubating
public final class TipMemo<K> {

    private K key;
    private Tip tip;

    public Tip get(K key, Supplier<Tip> build) {
        if (this.tip == null || !Objects.equals(this.key, key)) {
            this.tip = build.get();
            this.key = key;
        }
        return this.tip;
    }

    public void clear() {
        this.key = null;
        this.tip = null;
    }
}
