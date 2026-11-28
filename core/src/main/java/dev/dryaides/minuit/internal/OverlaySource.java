package dev.dryaides.minuit.internal;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class OverlaySource implements ImageSource {
    private final ImageSource under;
    private final Map<String, Pixels> images = new ConcurrentHashMap<>();

    public OverlaySource(ImageSource under) {
        this.under = under;
    }

    public ImageSource under() {
        return this.under;
    }

    public void put(String id, Pixels image) {
        if (image == null) {
            this.images.remove(id);
        } else {
            this.images.put(id, image);
        }
    }

    public void clear(String prefix) {
        this.images.keySet().removeIf(id -> id.startsWith(prefix));
    }

    @Override
    public Pixels read(String id) {
        Pixels held = this.images.get(id);
        if (held != null) {
            return held;
        }
        return this.under == null ? null : this.under.read(id);
    }

    @Override
    public String bake(String key, Pixels image) {
        if (this.under == null) {
            throw new IllegalStateException("no renderer source to bake " + key + " through");
        }
        return this.under.bake(key, image);
    }

    @Override
    public void drop(String texture) {
        if (this.under != null) {
            this.under.drop(texture);
        }
    }

    @Override
    public void reload() {
        if (this.under != null) {
            this.under.reload();
        }
    }
}
