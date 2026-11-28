package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.HudAnchor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class HudPlaces {

    public static final int SCALE_MIN = -2;
    public static final int SCALE_MAX = 3;

    public record Place(HudAnchor anchor, int dx, int dy, Integer scale, Boolean hidden) {

        public static final Place NONE = new Place(null, 0, 0, null, null);

        public boolean placed() {
            return this.anchor != null;
        }

        public int steps() {
            return this.scale == null ? 0 : this.scale;
        }

        public boolean hides() {
            return this.hidden != null && this.hidden;
        }

        public Place at(HudAnchor to, int x, int y) {
            return new Place(to, x, y, this.scale, this.hidden);
        }

        public Place unplaced() {
            return new Place(null, 0, 0, this.scale, this.hidden);
        }

        public Place scaled(Integer steps) {
            return new Place(this.anchor, this.dx, this.dy, steps, this.hidden);
        }

        public Place hiding(Boolean hide) {
            return new Place(this.anchor, this.dx, this.dy, this.scale, hide);
        }

        public boolean empty() {
            return this.anchor == null && this.scale == null && this.hidden == null;
        }

        Place over(Place under) {
            if (under == null) {
                return this;
            }
            boolean mine = this.anchor != null;
            return new Place(mine ? this.anchor : under.anchor, mine ? this.dx : under.dx, mine ? this.dy : under.dy,
                    this.scale != null ? this.scale : under.scale, this.hidden != null ? this.hidden : under.hidden);
        }
    }

    private final Supplier<String> readPlayer;
    private final Supplier<String> readPack;
    private final Writer write;
    private Map<String, Object> player;
    private Map<String, Object> pack;
    private boolean dirty;

    interface Writer {
        void write(String text);
    }

    HudPlaces(Supplier<String> readPlayer, Supplier<String> readPack, Writer write) {
        this.readPlayer = readPlayer;
        this.readPack = readPack;
        this.write = write;
    }

    public static HudPlaces files(Supplier<Path> player, Supplier<Path> pack) {
        return new HudPlaces(() -> read(player.get()), () -> read(pack.get()), text -> {
            Path file = player.get();
            try {
                Files.createDirectories(file.getParent());
                Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(tmp, text + "\n", StandardCharsets.UTF_8);
                try {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ignored) {
            }
        });
    }

    public static HudPlaces memory() {
        return of(null, null);
    }

    public static HudPlaces of(String player, String pack) {
        return new HudPlaces(() -> player, () -> pack, text -> { });
    }

    private static String read(Path file) {
        try {
            return file != null && Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.UTF_8) : null;
        } catch (IOException e) {
            return null;
        }
    }

    public synchronized Place get(String modId, String id) {
        Place mine = place(entry(player(), modId, id));
        Place packs = place(entry(pack(), modId, id));
        Place both = mine == null ? packs : mine.over(packs);
        return both == null ? Place.NONE : both;
    }

    public synchronized Place own(String modId, String id) {
        Place mine = place(entry(player(), modId, id));
        return mine == null ? Place.NONE : mine;
    }

    @SuppressWarnings("unchecked")
    public synchronized void put(String modId, String id, Place place) {
        Map<String, Object> mods = mods(player(), true);
        Object m = mods.get(modId);
        Map<String, Object> parts = m instanceof Map ? (Map<String, Object>) m : null;
        if (place == null || place.empty()) {
            if (parts != null && parts.remove(id) != null) {
                if (parts.isEmpty()) {
                    mods.remove(modId);
                }
                this.dirty = true;
            }
            return;
        }
        if (parts == null) {
            parts = new LinkedHashMap<>();
            mods.put(modId, parts);
        }
        Map<String, Object> e = new LinkedHashMap<>();
        if (place.anchor != null) {
            e.put("anchor", place.anchor.name().toLowerCase(Locale.ROOT));
            e.put("dx", (double) place.dx);
            e.put("dy", (double) place.dy);
        }
        if (place.scale != null) {
            e.put("scale", (double) place.scale);
        }
        if (place.hidden != null) {
            e.put("hidden", place.hidden);
        }
        parts.put(id, e);
        this.dirty = true;
    }

    public synchronized void clear(String modId) {
        if (mods(player(), true).remove(modId) != null) {
            this.dirty = true;
        }
    }

    public synchronized void clear() {
        Map<String, Object> mods = mods(player(), true);
        if (!mods.isEmpty()) {
            mods.clear();
            this.dirty = true;
        }
    }

    public synchronized void save() {
        if (this.dirty) {
            this.dirty = false;
            this.write.write(Json.write(player()));
        }
    }

    public synchronized String snapshot() {
        return Json.write(player());
    }

    public synchronized void restore(String snapshot) {
        this.player = parse(snapshot);
        this.dirty = false;
    }

    private Map<String, Object> player() {
        if (this.player == null) {
            this.player = parse(this.readPlayer.get());
            this.player.putIfAbsent("version", 1.0);
        }
        return this.player;
    }

    private Map<String, Object> pack() {
        if (this.pack == null) {
            this.pack = parse(this.readPack.get());
        }
        return this.pack;
    }

    private static Map<String, Object> parse(String text) {
        try {
            return Json.object(text);
        } catch (IllegalArgumentException e) {
            return new LinkedHashMap<>();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mods(Map<String, Object> root, boolean make) {
        Object m = root.get("mods");
        if (m instanceof Map) {
            return (Map<String, Object>) m;
        }
        if (!make) {
            return Map.of();
        }
        Map<String, Object> made = new LinkedHashMap<>();
        root.put("mods", made);
        return made;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> entry(Map<String, Object> root, String modId, String id) {
        Object parts = mods(root, false).get(modId);
        Object e = parts instanceof Map ? ((Map<String, Object>) parts).get(id) : null;
        return e instanceof Map ? (Map<String, Object>) e : null;
    }

    private static Place place(Map<String, Object> e) {
        if (e == null) {
            return null;
        }
        HudAnchor anchor = null;
        Object a = e.get("anchor");
        if (a instanceof String name) {
            try {
                anchor = HudAnchor.valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
            }
        }
        Integer scale = e.get("scale") == null ? null
                : Math.max(SCALE_MIN, Math.min(SCALE_MAX, Json.num(e, "scale", 0)));
        Boolean hidden = e.get("hidden") instanceof Boolean b ? b : null;
        return new Place(anchor, anchor == null ? 0 : Json.num(e, "dx", 0), anchor == null ? 0 : Json.num(e, "dy", 0),
                scale, hidden);
    }
}
