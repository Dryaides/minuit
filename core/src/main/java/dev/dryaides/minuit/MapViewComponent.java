package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Redraw;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A map of any size in a box: a {@link Picture} (a texture of any aspect, an image, any {@link IconArt}) or a
 * {@link MapSource} as the base layer, zoomed and panned by the player, with layers the mod fills each frame in map
 * coordinates. {@link MapComponent} stays the held-map look for 128 x 128 vanilla maps.
 *
 * <pre>{@code
 * MapViewComponent map = add(new MapViewComponent(new Box("map", 8, 24, 240, 120),
 *         Picture.texture("mymod:textures/gui/planet.png", 1024, 512)).wrap(true)
 *         .onClick((x, y) -> target(x, y))
 *         .layer(o -> {
 *             o.track(trackX, trackY, trackCount).fade(0.15F);
 *             o.marker("ship", shipX, shipY).shape(MapViewComponent.Shape.ARROW).heading(shipHeading).label("Ship");
 *             o.readout(MapViewComponent.Corner.BOTTOM_LEFT, "ALT 4.2 km");
 *         }));
 * }</pre>
 *
 * <p>Map coordinates are the base layer's pixels: 0 to {@link #mapWidth()} across, 0 to {@link #mapHeight()} down; a
 * {@link MapSource} map is 128 by 128. The wheel zooms around the pointer, a drag pans, a click reports the map point
 * under it; with the focus the arrows pan, + and - zoom, 0 or Home go back to the fit, Enter clicks the middle. The
 * zoom and pan ease unless the player's motion setting is off or reduced. With {@link #wrap(boolean)} the map repeats
 * left and right, and points, tracks and markers past an edge are drawn on every copy in view.
 */
@Incubating
public class MapViewComponent extends BaseComponent {

    /** Where a readout sits in the box. */
    @Incubating
    public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    /** A marker's built-in drawing, used when it has no {@link Marker#icon}. */
    @Incubating
    public enum Shape {
        /** A small square dot. */
        DOT,
        /** A pointed arrow turned to the {@link Marker#heading}, for a ship or a player. A marker with no heading draws a dot. */
        ARROW,
        /** A target pin standing on the point. */
        PIN,
        /** A diagonal cross on the point. */
        CROSS,
        /** A hollow ring around the point. */
        RING
    }

    /** A map point, for the click and hover callbacks. */
    @Incubating
    @FunctionalInterface
    public interface PointListener {
        /** {@code x} and {@code y} in map coordinates; both NaN when the pointer leaves the map (hover only). */
        void at(float x, float y);
    }

    /** Fills one layer for this frame. Called once per frame, in the order the layers were added. */
    @Incubating
    @FunctionalInterface
    public interface Layer {
        void paint(Overlay overlay);
    }

    /** A polyline in map coordinates. The fluent setters return the track. */
    @Incubating
    public static final class Track {
        final float[] xs;
        final float[] ys;
        final int count;
        int color;
        float fade = 1F;
        int width = 1;
        boolean closed;

        Track(float[] xs, float[] ys, int count) {
            this.count = Math.max(0, Math.min(count, Math.min(xs.length, ys.length)));
            this.xs = Arrays.copyOf(xs, this.count);
            this.ys = Arrays.copyOf(ys, this.count);
        }

        /** An ARGB colour; 0, the default, takes the theme's series colour for this track's place in the frame. */
        @Incubating
        public Track color(int argb) {
            this.color = argb;
            return this;
        }

        /**
         * The opacity at the first point, 0 to 1, rising evenly along the length to full at the last point: an old
         * stretch of a flown track fades out. 1, the default, draws it all in full.
         */
        @Incubating
        public Track fade(float start) {
            this.fade = Math.max(0F, Math.min(1F, start));
            return this;
        }

        /** Line width in GUI pixels, 1 by default. */
        @Incubating
        public Track width(int px) {
            this.width = Math.max(1, px);
            return this;
        }

        /** Joins the last point to the first: an area's outline. */
        @Incubating
        public Track closed(boolean closed) {
            this.closed = closed;
            return this;
        }
    }

    /** A point drawn over the map. The fluent setters return the marker. */
    @Incubating
    public static final class Marker {
        final String id;
        final float x;
        final float y;
        Shape shape = Shape.DOT;
        IconArt icon;
        float heading = Float.NaN;
        String label = "";
        String[] tip;
        int color;
        boolean selected;

        Marker(String id, float x, float y) {
            this.id = id == null ? "" : id;
            this.x = x;
            this.y = y;
        }

        @Incubating
        public String id() {
            return id;
        }

        @Incubating
        public float x() {
            return x;
        }

        @Incubating
        public float y() {
            return y;
        }

        /** The marker's shape; {@code marker} starts as {@code DOT}, {@code pin} as {@code PIN}, {@code cross} as {@code CROSS}. */
        @Incubating
        public Marker shape(Shape shape) {
            this.shape = Objects.requireNonNull(shape, "shape");
            return this;
        }

        /** Art drawn centred on the point in place of the shape; a heading then adds a short tick in its direction. */
        @Incubating
        public Marker icon(IconArt icon) {
            this.icon = icon;
            return this;
        }

        /** Degrees clockwise from up (the top of the map); NaN, the default, for none. */
        @Incubating
        public Marker heading(float degrees) {
            this.heading = degrees;
            return this;
        }

        /** A short name drawn beside the marker on a plate; empty for none. */
        @Incubating
        public Marker label(String label) {
            this.label = label == null ? "" : label;
            return this;
        }

        /** Lines shown while the pointer is on the marker. */
        @Incubating
        public Marker tooltip(String... lines) {
            this.tip = lines == null || lines.length == 0 ? null : lines.clone();
            return this;
        }

        /** An ARGB colour; 0, the default, takes the theme's: the accent, the bad colour for a pin, the warn colour for a cross. */
        @Incubating
        public Marker color(int argb) {
            this.color = argb;
            return this;
        }

        /** Ringed in the accent colour, its label in the accent ink. */
        @Incubating
        public Marker selected(boolean selected) {
            this.selected = selected;
            return this;
        }
    }

    /** What the layers add this frame; drawn tracks first, then markers, then readouts. */
    @Incubating
    public static final class Overlay {
        final List<Track> tracks = new ArrayList<>();
        final List<Marker> markers = new ArrayList<>();
        final List<String>[] readouts;

        @SuppressWarnings("unchecked")
        Overlay() {
            readouts = new List[Corner.values().length];
            for (int i = 0; i < readouts.length; i++) {
                readouts[i] = new ArrayList<>();
            }
        }

        /** The first {@code count} points of {@code xs} and {@code ys}, copied. */
        @Incubating
        public Track track(float[] xs, float[] ys, int count) {
            Track t = new Track(Objects.requireNonNull(xs, "xs"), Objects.requireNonNull(ys, "ys"), count);
            tracks.add(t);
            return t;
        }

        /** A marker; the id names it for {@link MapViewComponent#follow}, {@link MapViewComponent#onMarkerClick} and the hit test. */
        @Incubating
        public Marker marker(String id, float x, float y) {
            Marker m = new Marker(id, x, y);
            markers.add(m);
            return m;
        }

        /** A target pin at a point. */
        @Incubating
        public Marker pin(String id, float x, float y) {
            return marker(id, x, y).shape(Shape.PIN);
        }

        /** A cross at a point. */
        @Incubating
        public Marker cross(String id, float x, float y) {
            return marker(id, x, y).shape(Shape.CROSS);
        }

        /** A line of text in a corner of the box, stacked under (or over, at the bottom) the ones before it. */
        @Incubating
        public Overlay readout(Corner corner, String text) {
            if (text != null && !text.isEmpty()) {
                readouts[corner.ordinal()].add(text);
            }
            return this;
        }
    }

    private static final int ZOOM_MS = 160;
    private static final float WHEEL_STEP = 1.25F;
    private static final float KEY_STEP = 1.5F;
    private static final float PAN_STEP = 0.1F;
    private static final int DRAG_START = 3;
    private static final int HIT = 5;
    private static final int EDGE = 0xC0000000;
    private static final int MAX_COPIES = 9;
    private static final int LINE = 10;
    /** The least opacity a fading track keeps at its tail, so the oldest part still reads. */
    private static final float FADE_FLOOR = 0.3F;

    private Picture picture;
    private MapSource source;
    private int mapId;
    private boolean wrap;
    private float minZoom = 1F;
    private float maxZoom = 8F;
    private boolean framed = true;
    private int outside;
    private final List<Layer> layers = new ArrayList<>();
    private PointListener onClick;
    private PointListener onHover;
    private Consumer<String> onMarkerClick;
    private String follow;

    private final SurfaceLook.Tween zoomNow = new SurfaceLook.Tween(ZOOM_MS, 1F);
    private final SurfaceLook.Tween cxNow = new SurfaceLook.Tween(ZOOM_MS, Float.NaN);
    private final SurfaceLook.Tween cyNow = new SurfaceLook.Tween(ZOOM_MS, Float.NaN);
    private boolean holding;
    private boolean dragged;
    private double pressX;
    private double pressY;
    private boolean hoverInside;
    private float hoverX = Float.NaN;
    private float hoverY = Float.NaN;
    /** Screen points of the markers drawn last frame, for the hit test: id, x, y per marker. */
    private final List<Marker> shownMarkers = new ArrayList<>();
    private int[] shownAt = new int[0];

    // runs of a MapSource colour map, rebuilt when the array or its version changes
    private byte[] runsFor;
    private int runsVersion = -1;
    private int[] runs = new int[0];
    private int runCount;

    @Incubating
    public MapViewComponent(Box box, Picture picture) {
        super(box);
        this.picture = Objects.requireNonNull(picture, "picture");
    }

    /** A {@link MapSource} map as the base layer: 128 by 128 map coordinates, its texture or its colours. */
    @Incubating
    public MapViewComponent(Box box, MapSource source, int mapId) {
        super(box);
        this.source = Objects.requireNonNull(source, "source");
        this.mapId = mapId;
    }

    // ---- setup ----

    /** Changes the base layer; the view stays where it is, kept inside the new map. */
    @Incubating
    public MapViewComponent picture(Picture picture) {
        this.picture = Objects.requireNonNull(picture, "picture");
        this.source = null;
        return jumpTo(zoom(), centerX(), centerY());
    }

    /** A vanilla map as the base layer, 128 by 128 map pixels, in place of the picture. */
    @Incubating
    public MapViewComponent source(MapSource source, int mapId) {
        this.source = Objects.requireNonNull(source, "source");
        this.mapId = mapId;
        this.picture = null;
        return jumpTo(zoom(), centerX(), centerY());
    }

    /** Repeats the map left and right: a planet's map has no east or west edge. Off by default. */
    @Incubating
    public MapViewComponent wrap(boolean wrap) {
        this.wrap = wrap;
        return this;
    }

    @Incubating
    public boolean wrap() {
        return wrap;
    }

    /** The zoom range over the fit, 1 to 8 by default; {@code min} is at least 1. */
    @Incubating
    public MapViewComponent zoomLimits(float min, float max) {
        this.minZoom = Math.max(1F, Float.isFinite(min) ? min : 1F);
        this.maxZoom = Math.max(this.minZoom, Float.isFinite(max) ? max : this.minZoom);
        jumpTo(zoom(), centerX(), centerY());
        return this;
    }

    /** The theme's picture frame around the box; on by default. */
    @Incubating
    public MapViewComponent framed(boolean framed) {
        this.framed = framed;
        return this;
    }

    /** The colour around the box, for the frame's rounded corners; 0 takes the surface. */
    @Incubating
    public MapViewComponent outsideColor(int argb) {
        this.outside = argb;
        return this;
    }

    /** Adds a layer the mod fills each frame; layers draw in the order added. */
    @Incubating
    public MapViewComponent layer(Layer layer) {
        layers.add(Objects.requireNonNull(layer, "layer"));
        return this;
    }

    @Incubating
    public MapViewComponent clearLayers() {
        layers.clear();
        return this;
    }

    /** A click (not a drag) on the map, or Enter with the focus (the middle of the view), in map coordinates. */
    @Incubating
    public MapViewComponent onClick(PointListener onClick) {
        this.onClick = onClick;
        return this;
    }

    /** The map point under the pointer whenever it changes; NaN, NaN once when the pointer leaves. */
    @Incubating
    public MapViewComponent onHover(PointListener onHover) {
        this.onHover = onHover;
        return this;
    }

    /** A click on a marker, with its id, in place of {@link #onClick}. */
    @Incubating
    public MapViewComponent onMarkerClick(Consumer<String> onMarkerClick) {
        this.onMarkerClick = onMarkerClick;
        return this;
    }

    /**
     * Keeps the marker of this id in the middle of the view each frame, the zoom unchanged; null stops. A drag or a
     * keyboard pan by the player stops it too.
     */
    @Incubating
    public MapViewComponent follow(String markerId) {
        this.follow = markerId;
        return this;
    }

    /** The marker id followed, or null. */
    @Incubating
    public String following() {
        return follow;
    }

    @Override
    public MapViewComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    public MapViewComponent disabled(boolean on, String... reason) {
        super.disabled(on, reason);
        return this;
    }

    // ---- view ----

    /** Width of the map in map coordinates: the picture's pixels, 128 for a {@link MapSource}; 0 before an image loads. */
    @Incubating
    public int mapWidth() {
        return picture != null ? picture.sourceWidth() : MapColors.SIZE;
    }

    @Incubating
    public int mapHeight() {
        return picture != null ? picture.sourceHeight() : MapColors.SIZE;
    }

    /** The zoom it is going to, over the fit: 1 shows the whole map. */
    @Incubating
    public float zoom() {
        return zoomNow.target();
    }

    /** The map point it is going to put in the middle of the box. */
    @Incubating
    public float centerX() {
        float c = cxNow.target();
        return Float.isNaN(c) ? mapWidth() / 2F : c;
    }

    @Incubating
    public float centerY() {
        float c = cyNow.target();
        return Float.isNaN(c) ? mapHeight() / 2F : c;
    }

    /** Eases to this zoom with this map point in the middle, kept in the limits and, without wrap, inside the map. */
    @Incubating
    public MapViewComponent zoomTo(float zoom, float x, float y) {
        go(zoom, x, y, true);
        return this;
    }

    /** As {@link #zoomTo}, at once. */
    @Incubating
    public MapViewComponent jumpTo(float zoom, float x, float y) {
        go(zoom, x, y, false);
        return this;
    }

    /** Eases back to the whole map. */
    @Incubating
    public MapViewComponent resetView() {
        go(1F, mapWidth() / 2F, mapHeight() / 2F, true);
        return this;
    }

    /** GUI pixels per map unit at zoom 1: the whole map fits the box. */
    float fitScale() {
        int mw = mapWidth();
        int mh = mapHeight();
        if (mw <= 0 || mh <= 0 || w <= 0 || h <= 0) {
            return 1F;
        }
        return Math.min(w / (float) mw, h / (float) mh);
    }

    private float scaleNow() {
        return fitScale() * zoomNow.value();
    }

    private float cxValue() {
        float c = cxNow.value();
        return Float.isNaN(c) ? mapWidth() / 2F : c;
    }

    private float cyValue() {
        float c = cyNow.value();
        return Float.isNaN(c) ? mapHeight() / 2F : c;
    }

    /** Screen x of a map x on the copy nearest the middle of the view, as drawn this frame. */
    @Incubating
    public float toScreenX(float mapX) {
        float cx = cxValue();
        float dx = mapX - cx;
        if (wrap && mapWidth() > 0) {
            dx = wrapDelta(dx, mapWidth());
        }
        return x + w / 2F + dx * scaleNow();
    }

    @Incubating
    public float toScreenY(float mapY) {
        return y + h / 2F + (mapY - cyValue()) * scaleNow();
    }

    /** Map x under a screen x; with wrap, brought into 0 to {@link #mapWidth()}. */
    @Incubating
    public float toMapX(double screenX) {
        float mx = cxValue() + (float) ((screenX - (x + w / 2D)) / scaleNow());
        return wrap ? wrapX(mx, mapWidth()) : mx;
    }

    @Incubating
    public float toMapY(double screenY) {
        return cyValue() + (float) ((screenY - (y + h / 2D)) / scaleNow());
    }

    /** {@code x} brought into 0 (included) to {@code width} (excluded), as a map that repeats sees it. */
    @Incubating
    public static float wrapX(float x, float width) {
        if (width <= 0F) {
            return x;
        }
        float r = x % width;
        return r < 0F ? r + width : r;
    }

    /** {@code dx} brought into minus half to plus half of {@code width}: the short way round. */
    static float wrapDelta(float dx, float width) {
        float r = wrapX(dx + width / 2F, width);
        return r - width / 2F;
    }

    private void go(float zoom, float cx, float cy, boolean ease) {
        // a value that is not a number keeps what the view has, so one bad input cannot blank the map
        float z = Math.max(minZoom, Math.min(maxZoom, Float.isFinite(zoom) ? zoom : zoom()));
        if (mapWidth() <= 0 || mapHeight() <= 0) {
            // no size yet (an image still loading): keep the zoom, and the centre for the first frame it shows
            zoomNow.snap(z);
            if (Float.isFinite(cx) && Float.isFinite(cy)) {
                pendingX = cx;
                pendingY = cy;
            }
            placeOnShow = true;
            return;
        }
        if (!Float.isFinite(cx)) {
            cx = centerX();
        }
        if (!Float.isFinite(cy)) {
            cy = centerY();
        }
        float s = fitScale() * z;
        float kx = keepIn(cx, s, w, mapWidth(), wrap);
        float ky = keepIn(cy, s, h, mapHeight(), false);
        if (ease && motion() != MotionStyle.NONE) {
            if (Float.isNaN(cxNow.target())) {
                cxNow.snap(mapWidth() / 2F);
                cyNow.snap(mapHeight() / 2F);
            }
            if (wrap) {
                // ease the short way round: a pan past the edge must not sweep back across the whole map
                float from = cxNow.value();
                kx = from + wrapDelta(kx - from, mapWidth());
            }
            zoomNow.go(z);
            cxNow.go(kx);
            cyNow.go(ky);
        } else {
            zoomNow.snap(z);
            cxNow.snap(wrap ? wrapX(kx, mapWidth()) : kx);
            cyNow.snap(ky);
        }
    }

    /** The view asked for before the map had a size, placed on the first frame it shows; NaN for none. */
    private float pendingX = Float.NaN;
    private float pendingY = Float.NaN;
    private boolean placeOnShow;

    /** A centre kept so the map fills the box on that axis when it is bigger, else the middle; free on a wrapped axis. */
    static float keepIn(float c, float scale, int room, int size, boolean free) {
        if (free || size <= 0) {
            return c;
        }
        float drawn = size * scale;
        if (drawn <= room) {
            return size / 2F;
        }
        float half = room / 2F / scale;
        return Math.max(half, Math.min(size - half, c));
    }

    // ---- drawing ----

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Palette p = t.palette();
        MapSource.MapData data = source != null ? source.picture(mapId) : null;
        boolean ready = picture != null ? picture.state() == AsyncImage.State.READY && mapWidth() > 0 && mapHeight() > 0
                : data != null && !data.loading();
        if (!ready) {
            if (picture != null) {
                picture.draw(d, t, x, y, w, h, active);
            } else {
                d.fill(x, y, x + w, y + h, p.well());
            }
            frame(d, t, p);
            leaveHover();
            return;
        }
        if (placeOnShow && mapWidth() > 0 && mapHeight() > 0) {
            placeOnShow = false;
            boolean asked = Float.isFinite(pendingX);
            float px = asked ? pendingX : mapWidth() / 2F;
            float py = asked ? pendingY : mapHeight() / 2F;
            pendingX = Float.NaN;
            pendingY = Float.NaN;
            go(zoom(), px, py, false);
        }
        Overlay o = new Overlay();
        for (Layer layer : layers) {
            layer.paint(o);
        }
        if (follow != null) {
            for (Marker m : o.markers) {
                if (m.id.equals(follow)) {
                    float target = m.x;
                    if (wrap) {
                        target = centerX() + wrapDelta(m.x - centerX(), mapWidth());
                    }
                    go(zoom(), target, m.y, true);
                    break;
                }
            }
        }
        if (zoomNow.moving() | cxNow.moving() | cyNow.moving()) {
            Redraw.ask();
        }
        float s = scaleNow();
        int mw = mapWidth();
        d.scissor(x, y, x + w, y + h);
        d.fill(x, y, x + w, y + h, p.well());
        int[] copies = copies(0F, mw, s);
        for (int k = copies[0]; k <= copies[1]; k++) {
            float ox = x + w / 2F + (k * mw - cxValue()) * s;
            float oy = y + h / 2F - cyValue() * s;
            d.push(ox, oy, s);
            drawBase(d, data);
            d.pop();
        }
        for (int i = 0; i < o.tracks.size(); i++) {
            drawTrack(d, p, o.tracks.get(i), i, s);
        }
        drawMarkers(d, p, o.markers, s);
        d.endScissor();
        drawReadouts(d, t, p, o);
        hover(mx, my);
        frame(d, t, p);
        if (!active) {
            d.fill(x, y, x + w, y + h, Shapes.alpha(p.surface(), 0x90));
        }
    }

    private void frame(Draw d, Theme t, Palette p) {
        if (framed) {
            PictureLook.frame(d, t, x, y, w, h, outside != 0 ? outside : p.surface());
        }
    }

    /** Copy numbers k (shift k * map width) that put [lo, hi] of the map in view; just 0 without wrap. */
    private int[] copies(float lo, float hi, float s) {
        if (!wrap || mapWidth() <= 0) {
            return new int[] {0, 0};
        }
        float mw = mapWidth();
        float left = cxValue() - w / 2F / s;
        float right = cxValue() + w / 2F / s;
        int k0 = (int) Math.ceil((left - hi) / mw);
        int k1 = (int) Math.floor((right - lo) / mw);
        if (k1 - k0 + 1 > MAX_COPIES) {
            k1 = k0 + MAX_COPIES - 1;
        }
        return new int[] {k0, k1};
    }

    private void drawBase(Draw d, MapSource.MapData data) {
        if (picture != null) {
            String texture = picture.textureId();
            int pw = picture.sourceWidth();
            int ph = picture.sourceHeight();
            if (texture != null && !picture.hasRegion()) {
                d.image(texture, 0, 0, pw, ph, pw, ph, 1F);
            } else if (picture.art() != null && picture.kind() == Picture.Kind.ICON) {
                picture.art().draw(d, 0, 0, 0xFFFFFFFF, 1F);
            } else {
                picture.fill(d, 0, 0, pw, ph, 0xFFFFFFFF);
            }
        } else if (data.texture() != null) {
            d.image(data.texture(), 0, 0, MapColors.SIZE, MapColors.SIZE, MapColors.SIZE, MapColors.SIZE, 1F);
        } else if (data.colors() != null) {
            if (runsFor != data.colors() || runsVersion != data.version()) {
                buildRuns(data.colors());
                runsFor = data.colors();
                runsVersion = data.version();
            }
            for (int i = 0; i < runCount; i++) {
                int o = i * 4;
                d.fill(runs[o], runs[o + 1], runs[o + 2], runs[o + 1] + 1, runs[o + 3]);
            }
        }
    }

    private void buildRuns(byte[] colors) {
        int size = MapColors.SIZE;
        int[] out = new int[64 * 4];
        int n = 0;
        for (int py = 0; py < size; py++) {
            int px = 0;
            while (px < size) {
                int c = at(colors, px, py);
                int end = px + 1;
                while (end < size && at(colors, end, py) == c) {
                    end++;
                }
                if ((c >>> 24) != 0) {
                    if ((n + 1) * 4 > out.length) {
                        out = Arrays.copyOf(out, out.length * 2);
                    }
                    out[n * 4] = px;
                    out[n * 4 + 1] = py;
                    out[n * 4 + 2] = end;
                    out[n * 4 + 3] = c;
                    n++;
                }
                px = end;
            }
        }
        runs = out;
        runCount = n;
    }

    private static int at(byte[] c, int px, int py) {
        int i = px + py * MapColors.SIZE;
        return i < c.length ? MapColors.argb(c[i] & 0xFF) : 0;
    }

    private void drawTrack(Draw d, Palette p, Track tr, int order, float s) {
        if (tr.count < 2) {
            return;
        }
        int mw = mapWidth();
        if (trackX.length < tr.count) {
            trackX = new float[tr.count];
            trackAt = new float[tr.count];
        }
        // unwrap: a step across the edge goes the short way, so the line never crosses the whole map
        float[] ux = trackX;
        boolean[] breaks = null;
        // a point with no fix (NaN or infinite) is a gap: the segments on each side of it are left out
        float lo = Float.POSITIVE_INFINITY;
        float hi = Float.NEGATIVE_INFINITY;
        int last = -1;
        for (int i = 0; i < tr.count; i++) {
            if (!fixed(tr, i)) {
                ux[i] = Float.NaN;
                continue;
            }
            ux[i] = wrap && mw > 0 && last >= 0 ? ux[last] + wrapDelta(tr.xs[i] - tr.xs[last], mw) : tr.xs[i];
            // without wrap, a step longer than half the map is data folded at the seam: break the line there
            if (i > 0 && !wrap && mw > 0 && fixed(tr, i - 1) && Math.abs(tr.xs[i] - tr.xs[i - 1]) > mw / 2F) {
                if (breaks == null) {
                    breaks = new boolean[tr.count];
                }
                breaks[i] = true;
            }
            lo = Math.min(lo, ux[i]);
            hi = Math.max(hi, ux[i]);
            last = i;
        }
        if (last < 0) {
            return;
        }
        float total = 0F;
        float[] at = trackAt;
        at[0] = 0F;
        for (int i = 1; i < tr.count; i++) {
            if ((breaks == null || !breaks[i]) && fixed(tr, i) && fixed(tr, i - 1)) {
                total += (float) Math.hypot(ux[i] - ux[i - 1], tr.ys[i] - tr.ys[i - 1]);
            }
            at[i] = total;
        }
        // the map under it is arbitrary: a light ink over a dark under-stroke one pixel wider each side reads on any picture
        int ink = tr.color != 0 ? tr.color : Shapes.mix(SeriesColors.color(p, order) | 0xFF000000, 0xFFFFFFFF, 0.35F);
        int segments = tr.closed ? tr.count : tr.count - 1;
        int[] copies = copies(lo, hi, s);
        for (int pass = 0; pass < 2; pass++) {
        for (int k = copies[0]; k <= copies[1]; k++) {
            float shift = k * mw;
            for (int i = 0; i < segments; i++) {
                int j = (i + 1) % tr.count;
                if (!fixed(tr, i) || !fixed(tr, j)
                        || breaks != null && (breaks[j] || (j == 0 && Math.abs(tr.xs[0] - tr.xs[i]) > mw / 2F))) {
                    continue;
                }
                float x0 = sx(ux[i] + shift, s);
                float y0 = sy(tr.ys[i], s);
                float x1 = sx(tr.closed && j == 0 ? ux[i] + wrapStep(tr.xs[0] - tr.xs[i], mw) + shift : ux[j] + shift, s);
                float y1 = sy(tr.ys[j], s);
                if (Math.max(x0, x1) < x - 2 || Math.min(x0, x1) > x + w + 2
                        || Math.max(y0, y1) < y - 2 || Math.min(y0, y1) > y + h + 2) {
                    continue;
                }
                float start = tr.fade >= 1F ? 1F : Math.max(FADE_FLOOR, tr.fade);
                float f = total <= 0F ? 1F : start + (1F - start) * ((at[i] + (j == 0 ? total : at[j])) / 2F / total);
                int base = pass == 0 ? EDGE : ink;
                int a = Math.round((base >>> 24) * f);
                d.line(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1),
                        pass == 0 ? tr.width + 2 : tr.width, Shapes.alpha(base, a));
            }
        }
        }
    }

    /** Scratch for {@link #drawTrack}, render thread only: the unwrapped x and the length so far of each point. */
    private float[] trackX = new float[0];
    private float[] trackAt = new float[0];

    private static boolean fixed(Track tr, int i) {
        return Float.isFinite(tr.xs[i]) && Float.isFinite(tr.ys[i]);
    }

    private float wrapStep(float dx, int mw) {
        return wrap && mw > 0 ? wrapDelta(dx, mw) : dx;
    }

    /** Screen x of an unwrapped map x (no short-way fold): tracks and copies place themselves. */
    private float sx(float mapX, float s) {
        return x + w / 2F + (mapX - cxValue()) * s;
    }

    private float sy(float mapY, float s) {
        return y + h / 2F + (mapY - cyValue()) * s;
    }

    private void drawMarkers(Draw d, Palette p, List<Marker> markers, float s) {
        shownMarkers.clear();
        if (shownAt.length < markers.size() * 2) {
            shownAt = new int[markers.size() * 2];
        }
        int mw = mapWidth();
        for (Marker m : markers) {
            int cx = Math.round(toScreenX(m.x));
            int cy = Math.round(sy(m.y, s));
            shownAt[shownMarkers.size() * 2] = cx;
            // a pin stands above its point: the hit centre is its head, not the needle's foot
            shownAt[shownMarkers.size() * 2 + 1] = m.icon == null && m.shape == Shape.PIN ? cy - 6 : cy;
            shownMarkers.add(m);
            if (wrap && mw > 0) {
                int step = Math.round(mw * s);
                for (int k = -MAX_COPIES; k <= MAX_COPIES && step > 0; k++) {
                    int at = cx + k * step;
                    if (at >= x - 40 && at <= x + w + 8) {
                        drawMarker(d, p, m, at, cy);
                    }
                }
            } else {
                drawMarker(d, p, m, cx, cy);
            }
        }
    }

    private static int inkOf(Palette p, Marker m) {
        if (m.color != 0) {
            return m.color;
        }
        return switch (m.shape) {
            case PIN -> p.bad();
            case CROSS -> p.warn();
            default -> p.accent();
        };
    }

    private void drawMarker(Draw d, Palette p, Marker m, int cx, int cy) {
        int ink = inkOf(p, m);
        boolean turned = !Float.isNaN(m.heading);
        if (m.icon != null) {
            int iw = m.icon.width();
            int ih = m.icon.height();
            m.icon.draw(d, cx - iw / 2, cy - ih / 2, ink, 1F);
            if (turned) {
                double r = Math.toRadians(m.heading);
                int reach = Math.max(iw, ih) / 2 + 3;
                d.line(cx, cy, cx + (int) Math.round(Math.sin(r) * reach), cy - (int) Math.round(Math.cos(r) * reach), 1, ink);
            }
        } else {
            switch (m.shape) {
                case ARROW -> {
                    if (turned) {
                        arrow(d, cx, cy, m.heading, ink);
                    } else {
                        dot(d, cx, cy, ink);
                    }
                }
                case PIN -> pin(d, cx, cy, ink);
                case CROSS -> {
                    d.line(cx - 3, cy - 3, cx + 3, cy + 3, 3, EDGE);
                    d.line(cx - 3, cy + 3, cx + 3, cy - 3, 3, EDGE);
                    d.line(cx - 3, cy - 3, cx + 3, cy + 3, 1, ink);
                    d.line(cx - 3, cy + 3, cx + 3, cy - 3, 1, ink);
                }
                case RING -> {
                    ring(d, cx, cy, 5, EDGE);
                    ring(d, cx, cy, 4, ink);
                }
                default -> dot(d, cx, cy, ink);
            }
        }
        if (m.selected) {
            int r = 7;
            int a = p.accent() | 0xFF000000;
            d.fill(cx - r, cy - r, cx + r + 1, cy - r + 1, a);
            d.fill(cx - r, cy + r, cx + r + 1, cy + r + 1, a);
            d.fill(cx - r, cy - r + 1, cx - r + 1, cy + r, a);
            d.fill(cx + r, cy - r + 1, cx + r + 1, cy + r, a);
        }
        if (!m.label.isEmpty()) {
            int tw = d.width(m.label);
            int lx = cx + 9;
            int ly = cy - 5;
            int face = Shapes.alpha(p.surface(), 0xC8);
            d.fill(lx - 2, ly - 1, lx + tw + 1, ly + 9, face);
            d.text(m.label, lx, ly, m.selected ? p.accent() | 0xFF000000 : Ink.on(p, p.surface() | 0xFF000000));
        }
    }

    private static void dot(Draw d, int cx, int cy, int ink) {
        d.fill(cx - 3, cy - 3, cx + 4, cy + 4, EDGE);
        d.fill(cx - 2, cy - 2, cx + 3, cy + 3, ink);
    }

    private static void pin(Draw d, int cx, int cy, int ink) {
        d.fill(cx - 3, cy - 11, cx + 4, cy - 4, EDGE);
        d.fill(cx - 2, cy - 10, cx + 3, cy - 5, ink);
        d.fill(cx - 1, cy - 9, cx + 2, cy - 6, Shapes.mix(ink, 0xFFFFFFFF, 0.5F));
        d.line(cx, cy - 4, cx, cy, 1, EDGE);
        d.fill(cx - 1, cy, cx + 2, cy + 1, EDGE);
    }

    private static void ring(Draw d, int cx, int cy, int r, int ink) {
        int n = 16;
        int[] xs = new int[n];
        int[] ys = new int[n];
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            xs[i] = cx + (int) Math.round(Math.cos(a) * r);
            ys[i] = cy + (int) Math.round(Math.sin(a) * r);
        }
        d.polyline(xs, ys, n, true, 1, ink);
    }

    /** A filled arrow 9 px long pointing {@code degrees} clockwise from up, with a dark outline. */
    private static void arrow(Draw d, int cx, int cy, float degrees, int ink) {
        float[][] shape = {{0F, -5F}, {4F, 4F}, {0F, 2F}, {-4F, 4F}};
        double r = Math.toRadians(degrees);
        float cos = (float) Math.cos(r);
        float sin = (float) Math.sin(r);
        float[] px = new float[shape.length];
        float[] py = new float[shape.length];
        int[] ix = new int[shape.length];
        int[] iy = new int[shape.length];
        for (int i = 0; i < shape.length; i++) {
            px[i] = cx + 0.5F + shape[i][0] * cos - shape[i][1] * sin;
            py[i] = cy + 0.5F + shape[i][0] * sin + shape[i][1] * cos;
            ix[i] = (int) Math.floor(px[i]);
            iy[i] = (int) Math.floor(py[i]);
        }
        fillPolygon(d, px, py, ink);
        d.polyline(ix, iy, shape.length, true, 1, EDGE);
    }

    /** Fills a polygon row by row, each GUI row cut at its middle. */
    static void fillPolygon(Draw d, float[] px, float[] py, int argb) {
        int n = px.length;
        float top = Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (float v : py) {
            top = Math.min(top, v);
            bottom = Math.max(bottom, v);
        }
        float[] cuts = new float[n];
        for (int row = (int) Math.floor(top); row <= (int) Math.ceil(bottom); row++) {
            float yc = row + 0.5F;
            int c = 0;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float y0 = py[i];
                float y1 = py[j];
                if ((y0 <= yc && y1 > yc) || (y1 <= yc && y0 > yc)) {
                    cuts[c++] = px[i] + (yc - y0) / (y1 - y0) * (px[j] - px[i]);
                }
            }
            Arrays.sort(cuts, 0, c);
            for (int i = 0; i + 1 < c; i += 2) {
                int a = Math.round(cuts[i]);
                int b = Math.round(cuts[i + 1]);
                if (b > a) {
                    d.fill(a, row, b, row + 1, argb);
                }
            }
        }
    }

    private void drawReadouts(Draw d, Theme t, Palette p, Overlay o) {
        boolean zoomBadge = zoom() > 1.001F && o.readouts[Corner.TOP_RIGHT.ordinal()].isEmpty() && w >= 40 && h >= 20;
        if (zoomBadge) {
            float z = zoom();
            o.readouts[Corner.TOP_RIGHT.ordinal()].add(
                    (z < 10F ? dev.dryaides.minuit.internal.Fmt.fixed(z, 1) : String.valueOf(Math.round(z))) + "x");
        }
        int face = Shapes.alpha(p.shadow(), 0xB0);
        float s = scaleNow();
        int top = y;
        int bottom = y + h;
        if (mapHeight() * s < h) {
            top = Math.round(toScreenY(0F));
            bottom = Math.round(toScreenY(mapHeight()));
        }
        int left = x;
        int right = x + w;
        if (!wrap && mapWidth() * s < w) {
            left = Math.round(sx(0F, s));
            right = Math.round(sx(mapWidth(), s));
        }
        for (Corner c : Corner.values()) {
            List<String> lines = o.readouts[c.ordinal()];
            boolean east = c == Corner.TOP_RIGHT || c == Corner.BOTTOM_RIGHT;
            boolean south = c == Corner.BOTTOM_LEFT || c == Corner.BOTTOM_RIGHT;
            for (int i = 0; i < lines.size(); i++) {
                String text = d.ellipsize(lines.get(i), Math.max(8, w / 2 - 10));
                int tw = d.width(text);
                int bx = east ? right - tw - 8 : left + 4;
                int row = south ? lines.size() - 1 - i : i;
                int by = south ? bottom - 4 - (row + 1) * (LINE + 1) : top + 4 + row * (LINE + 1);
                t.frame().plate(d, p, bx, by, tw + 4, LINE + 1, face, 0);
                d.text(text, bx + 2, by + 2, 0xFFFFFFFF);
            }
        }
    }

    /** The pointer counts as gone (the map went back to loading): the mod's readout gets NaN once. */
    private void leaveHover() {
        if (!hoverInside) {
            return;
        }
        hoverInside = false;
        hoverX = Float.NaN;
        hoverY = Float.NaN;
        if (onHover != null) {
            onHover.at(Float.NaN, Float.NaN);
        }
    }

    private void hover(int mx, int my) {
        boolean inside = active && mx >= x && mx < x + w && my >= y && my < y + h;
        if (onHover == null) {
            hoverInside = inside;
            return;
        }
        if (inside) {
            float hx = toMapX(mx);
            float hy = toMapY(my);
            if (!hoverInside || hx != hoverX || hy != hoverY) {
                hoverX = hx;
                hoverY = hy;
                onHover.at(hx, hy);
            }
        } else if (hoverInside) {
            hoverX = Float.NaN;
            hoverY = Float.NaN;
            onHover.at(Float.NaN, Float.NaN);
        }
        hoverInside = inside;
    }

    /** The id of the marker drawn last frame within 5 px of a screen point, nearest first, or null. */
    @Incubating
    public String markerAt(double mx, double my) {
        Marker m = markerNear(mx, my);
        return m == null ? null : m.id;
    }

    private Marker markerNear(double mx, double my) {
        Marker best = null;
        double bestD = HIT * HIT + 1;
        int mw = mapWidth();
        int step = wrap && mw > 0 ? Math.max(1, Math.round(mw * scaleNow())) : 0;
        for (int i = 0; i < shownMarkers.size(); i++) {
            double dx = mx - shownAt[i * 2];
            if (step > 0) {
                dx = wrapDelta((float) dx, step);
            }
            double dy = my - shownAt[i * 2 + 1];
            double dd = dx * dx + dy * dy;
            if (dd < bestD) {
                bestD = dd;
                best = shownMarkers.get(i);
            }
        }
        return best;
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        Marker m = holding ? null : markerNear(mx, my);
        if (m != null && m.tip != null) {
            return List.of(m.tip);
        }
        return tooltip;
    }

    // ---- input ----

    @Override
    protected boolean navigable() {
        return visible && active;
    }

    @Override
    protected boolean activate() {
        if (!visible || !active || onClick == null) {
            return false;
        }
        BaseComponent.click();
        onClick.at(wrap ? wrapX(centerX(), mapWidth()) : centerX(), centerY());
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!visible || !active || button != 0 || !isOver(mx, my)) {
            return false;
        }
        holding = true;
        dragged = false;
        pressX = mx;
        pressY = my;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!holding) {
            return false;
        }
        if (!dragged && Math.abs(mx - pressX) + Math.abs(my - pressY) >= DRAG_START) {
            dragged = true;
            follow = null;
        }
        if (dragged) {
            float s = fitScale() * zoom();
            go(zoom(), centerX() - (float) (dx / s), centerY() - (float) (dy / s), false);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (!holding) {
            return false;
        }
        holding = false;
        if (dragged || !visible || !active || !isOver(mx, my)) {
            return true;
        }
        Marker m = onMarkerClick != null ? markerNear(mx, my) : null;
        if (m != null) {
            BaseComponent.click();
            onMarkerClick.accept(m.id);
        } else if (onClick != null) {
            BaseComponent.click();
            onClick.at(toMapX(mx), toMapY(my));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!visible || !active || !isOver(mx, my) || mapWidth() <= 0) {
            return false;
        }
        float target = Math.max(minZoom, Math.min(maxZoom, (float) (zoom() * Math.pow(WHEEL_STEP, amount))));
        if (target == zoom()) {
            // at a limit the wheel goes on to what holds the map, a page that scrolls
            return false;
        }
        zoomAt(mx, my, target);
        return true;
    }

    /** Zooms keeping the map point under the pointer where it is; a followed marker stays in the middle instead. */
    private void zoomAt(double mx, double my, float target) {
        float z = Math.max(minZoom, Math.min(maxZoom, target));
        if (follow != null) {
            go(z, centerX(), centerY(), true);
            return;
        }
        float f = fitScale();
        float ox = (float) (mx - (x + w / 2D));
        float oy = (float) (my - (y + h / 2D));
        float u = centerX() + ox / (f * zoom());
        float v = centerY() + oy / (f * zoom());
        go(z, u - ox / (f * z), v - oy / (f * z), true);
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (!visible || !active || !keyboardOn()) {
            return false;
        }
        float s = fitScale() * zoom();
        float stepX = w * PAN_STEP / s;
        float stepY = h * PAN_STEP / s;
        switch (key) {
            case LEFT -> pan(-stepX, 0F);
            case RIGHT -> pan(stepX, 0F);
            case UP -> pan(0F, -stepY);
            case DOWN -> pan(0F, stepY);
            case HOME -> resetView();
            case ENTER, SPACE -> {
                return activate();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void pan(float dx, float dy) {
        follow = null;
        go(zoom(), centerX() + dx, centerY() + dy, true);
    }

    @Override
    public boolean charTyped(int codePoint) {
        if (!visible || !active || !keyboardOn()) {
            return false;
        }
        switch (codePoint) {
            case '+', '=' -> zoomAt(x + w / 2D, y + h / 2D, zoom() * KEY_STEP);
            case '-' -> zoomAt(x + w / 2D, y + h / 2D, zoom() / KEY_STEP);
            case '0' -> resetView();
            default -> {
                return false;
            }
        }
        return true;
    }
}
