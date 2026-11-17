package dev.dryaides.minuit.client;

import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.ThemeGeneration;
import dev.dryaides.minuit.internal.TileRaster;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.SurfaceSink;
import dev.dryaides.minuit.internal.port.WorldView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * One frame of {@link WorldTags}: cull, project, size, fade, aim, then draw far to near on the HUD; surface tags
 * also go to the world pass as textured quads. Render thread only.
 */
final class WorldTagFrame {

    static final int CAP = 64;

    private static final Comparator<WorldTag> NEAR_FIRST = Comparator.comparingDouble(t -> t.distance);
    static WorldTag[] shown = new WorldTag[16];
    static int count;
    private static int themeGeneration = Integer.MIN_VALUE;
    private static final double[] POINT = new double[3];
    private static final double[] NDC = new double[3];
    private static final double[] LOOK = new double[3];
    private static final double[] UV = new double[2];
    private static final double[] CORNERS = new double[12];
    private static final Map<String, int[]> SPENT = new HashMap<>();
    private static final TileRaster RASTER = new TileRaster();
    private static final List<WorldTag> BAKED = new ArrayList<>();
    private static int bakedGeneration = Integer.MIN_VALUE;

    private WorldTagFrame() {
    }

    /** 1 up to {@code range - fade}, then down to 0 at {@code range}; 0 past it. */
    static float alpha(double distance, double range, double fade) {
        if (distance > range) {
            return 0F;
        }
        if (fade <= 0 || distance <= range - fade) {
            return 1F;
        }
        return (float) ((range - distance) / fade);
    }

    /**
     * GUI pixels drawn per tag pixel, rounded to whole screen pixels so pixel art stays crisp. With a world width,
     * the tag spans what {@code worldWidth} blocks span at that distance: the view's height covers
     * {@code 2 * distance * tan(fov / 2)} blocks over {@code guiHeight} pixels.
     */
    static float scale(WorldTag t, double distance, CameraPose camera, int guiScale) {
        double s = t.size;
        if (t.worldWidth > 0) {
            double blocksHigh = 2 * Math.max(distance, 1.0E-3) * Math.tan(Math.toRadians(camera.fov()) / 2);
            s = Math.max(0.5, t.worldWidth / blocksHigh * camera.guiHeight() / Math.max(1, t.width()));
        }
        return Math.max(1, Math.round(s * guiScale)) / (float) guiScale;
    }

    static void place(WorldView view, float partial) {
        WorldTag[] all = WorldTags.all();
        CameraPose camera = view.camera(partial);
        int guiScale = Math.max(1, view.guiScale());
        boolean sneaking = view.sneaking();
        boolean host = WorldTags.surfaceHost;
        int generation = ThemeGeneration.get();
        boolean newThemes = generation != themeGeneration;
        themeGeneration = generation;
        if (shown.length < all.length) {
            shown = new WorldTag[all.length];
        }
        int n = 0;
        for (WorldTag t : all) {
            if (newThemes || t.theme == null) {
                t.theme = WorldTags.themeFor(t.modId);
            }
            t.flat = host && t.mode == WorldTag.Mode.SURFACE && t.anchor.kind == WorldAnchor.Kind.FACE;
            if (t.hideWhileSneaking && sneaking || !t.anchor.resolve(view, partial, POINT)) {
                continue;
            }
            boolean seen = t.anchor.seenFrom(camera.x(), camera.y(), camera.z());
            // a flat tag is hidden by the depth buffer and never shows its back; a billboard by the tick's raycast
            boolean hidden = t.flat ? !seen : (!t.seeThrough && !t.clear) || (!t.backFace && !seen);
            if (hidden) {
                continue;
            }
            double dx = POINT[0] - camera.x();
            double dy = POINT[1] - camera.y();
            double dz = POINT[2] - camera.z();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float alpha = alpha(distance, t.range, t.fade);
            if (alpha <= 0F || t.horizontalRange > 0 && dx * dx + dz * dz > t.horizontalRange * t.horizontalRange) {
                continue;
            }
            if (t.flat) {
                // the label hangs under the tile: project the middle of its bottom edge
                double half = SurfaceGeometry.height(t) / 2;
                WorldAnchor.Face f = t.anchor.face;
                view.project(POINT[0] - f.vx * half, POINT[1] - f.vy * half, POINT[2] - f.vz * half, NDC);
                t.scale = 1F;
            } else {
                view.project(POINT[0], POINT[1], POINT[2], NDC);
                if (NDC[2] > 1.0 || Math.abs(NDC[0]) > 1.1 || Math.abs(NDC[1]) > 1.1) {
                    continue;
                }
                t.scale = scale(t, distance, camera, guiScale);
            }
            t.distance = distance;
            t.alpha = alpha;
            boolean behind = NDC[2] > 1.0;
            t.screenX = behind ? Float.NaN : (float) ((NDC[0] + 1.0) / 2.0 * camera.guiWidth());
            t.screenY = behind ? Float.NaN : (float) ((1.0 - NDC[1]) / 2.0 * camera.guiHeight());
            shown[n++] = t;
        }
        Arrays.sort(shown, 0, n, NEAR_FIRST);
        count = keep(n);
        aim(camera, view.crosshairHitDistance());
    }

    /** Keeps the first tags in near order within each mod's budget and the cap; returns how many. */
    private static int keep(int n) {
        for (int[] spent : SPENT.values()) {
            spent[0] = 0;
        }
        int kept = 0;
        for (int i = 0; i < n && kept < CAP; i++) {
            WorldTag t = shown[i];
            int budget = WorldTags.budgetOf(t.modId);
            if (budget > 0) {
                int[] spent = SPENT.computeIfAbsent(t.modId, k -> new int[1]);
                if (spent[0] >= budget) {
                    continue;
                }
                spent[0]++;
            }
            shown[kept++] = t;
        }
        Arrays.fill(shown, kept, n, null);
        return kept;
    }

    /**
     * The placed tag the crosshair meets first, nearer than what the crosshair hits: a billboard whose rectangle on
     * screen holds the screen centre (at its anchor's distance), a surface tag whose rectangle on its face the view
     * ray crosses from the front (at the ray's distance).
     */
    private static void aim(CameraPose camera, double hitDistance) {
        double cx = camera.guiWidth() / 2.0;
        double cy = camera.guiHeight() / 2.0;
        SurfaceGeometry.look(camera.yaw(), camera.pitch(), LOOK);
        WorldTag best = null;
        double bestDistance = hitDistance;
        for (int i = 0; i < count; i++) {
            WorldTag t = shown[i];
            if (t.flat) {
                double d = SurfaceGeometry.hit(t.anchor, SurfaceGeometry.width(t), SurfaceGeometry.height(t),
                        camera.x(), camera.y(), camera.z(), LOOK[0], LOOK[1], LOOK[2], UV);
                if (d >= 0 && d < bestDistance) {
                    best = t;
                    bestDistance = d;
                    t.hoverX = Math.min(t.width() - 1, (int) Math.floor(UV[0] * t.width()));
                    t.hoverY = Math.min(t.height() - 1, (int) Math.floor(UV[1] * t.height()));
                }
            } else if (t.distance < bestDistance) {
                double halfW = t.width() * t.scale / 2.0;
                double halfH = t.height() * t.scale / 2.0;
                if (Math.abs(cx - t.screenX) <= halfW && Math.abs(cy - t.screenY) <= halfH) {
                    best = t;
                    bestDistance = t.distance;
                }
            }
        }
        WorldTags.aimed = best;
    }

    static void draw(Draw d, WorldView view, float partial) {
        CameraPose camera = view.camera(partial);
        WorldTag aimed = WorldTags.aimed;
        for (int i = count - 1; i >= 0; i--) {
            WorldTag t = shown[i];
            boolean isAimed = t == aimed;
            if (t.flat) {
                if (isAimed) {
                    label(d, t);
                }
                continue;
            }
            float s = t.scale;
            int w = t.width();
            int h = t.height();
            int left = Math.round(t.screenX / s - w / 2F);
            int top = Math.round(t.screenY / s - h / 2F);
            d.push(0F, 0F, s);
            d.pushAlpha(t.alpha);
            BaseComponent c = t.content;
            if (c != null) {
                int shiftX = left - c.x;
                int shiftY = top - c.y;
                int mx = isAimed ? Math.round(camera.guiWidth() / 2F / s) - shiftX : Integer.MIN_VALUE / 2;
                int my = isAimed ? Math.round(camera.guiHeight() / 2F / s) - shiftY : Integer.MIN_VALUE / 2;
                d.push(shiftX, shiftY, 1F);
                c.draw(d, t.theme, mx, my, partial);
                d.pop();
            } else {
                d.push(left, top, 1F);
                t.painter.paint(d, t.theme, t.painterBox, isAimed);
                d.pop();
            }
            String hint = t.hint;
            if (isAimed && hint != null && !hint.isEmpty()) {
                d.shadowText(hint, left + (w - d.width(hint)) / 2, top + h + 2, t.theme.palette().text());
            }
            d.popAlpha();
            d.pop();
        }
    }

    /** The aimed surface tag's text: its hint lines on the theme's plate, centred 2 GUI px under the tile. */
    private static void label(Draw d, WorldTag t) {
        String hint = t.hint;
        if (hint == null || hint.isEmpty() || Float.isNaN(t.screenY)) {
            return;
        }
        String[] lines = hint.split("\n");
        int textW = 0;
        for (String line : lines) {
            textW = Math.max(textW, d.width(line));
        }
        Palette p = t.theme.palette();
        int w = textW + 8;
        int h = lines.length * 10 + 4;
        int left = Math.round(t.screenX - w / 2F);
        int top = Math.round(t.screenY) + 2;
        d.pushAlpha(t.alpha);
        t.theme.frame().plate(d, p, left, top, w, h, p.surface(), p.surfaceEdge());
        for (int i = 0; i < lines.length; i++) {
            d.text(lines[i], left + (w - d.width(lines[i])) / 2, top + 3 + i * 10, p.text());
        }
        d.popAlpha();
    }

    /** The world pass: frees the textures of gone tags, places and aims, then one quad per surface tag drawn. */
    static void surfaces(WorldView view, float partial, SurfaceSink sink) {
        ImageSource source = ImageFamily.source();
        sweep(source);
        if (WorldTags.all().length == 0) {
            return;
        }
        if (!view.inWorld()) {
            WorldTags.aimed = null;
            return;
        }
        place(view, partial);
        if (source == null) {
            return;
        }
        WorldTag aimed = WorldTags.aimed;
        for (int i = 0; i < count; i++) {
            WorldTag t = shown[i];
            if (!t.flat) {
                continue;
            }
            String texture = tile(t, t == aimed, partial, source);
            SurfaceGeometry.corners(t.anchor, SurfaceGeometry.width(t), SurfaceGeometry.height(t), CORNERS);
            sink.quad(texture, Math.round(t.alpha * 255F) << 24 | 0xFFFFFF, CORNERS);
        }
    }

    /** Draws the tag's tile into the raster and bakes it when its pixels changed; returns its texture. */
    private static String tile(WorldTag t, boolean aimed, float partial, ImageSource source) {
        int w = Math.max(1, t.width());
        int h = Math.max(1, t.height());
        TileRaster r = RASTER;
        r.begin(w, h);
        Theme theme = t.theme;
        if (t.backing && theme != null) {
            Palette p = theme.palette();
            theme.frame().raised(r, p, 0, 0, w, h, aimed ? p.raisedHover() : p.raised(), aimed);
        }
        BaseComponent c = t.content;
        if (c != null) {
            int mx = aimed ? t.hoverX + c.x : Integer.MIN_VALUE / 2;
            int my = aimed ? t.hoverY + c.y : Integer.MIN_VALUE / 2;
            r.push(-c.x, -c.y, 1F);
            c.draw(r, theme, mx, my, partial);
            r.pop();
        } else {
            t.painter.paint(r, theme, t.painterBox, aimed);
        }
        if (t.tileTexture != null && r.same(t.tile)) {
            return t.tileTexture;
        }
        int[] pixels = r.copy();
        t.tileTexture = source.bake("worldtag/" + t.serial, new ImageSource.Pixels(w, h, pixels));
        t.tile = pixels;
        if (!BAKED.contains(t)) {
            BAKED.add(t);
        }
        return t.tileTexture;
    }

    static boolean holdsTextures() {
        return !BAKED.isEmpty();
    }

    /**
     * Frees, on the render thread, the texture of each tag removed or no longer flat. After a resource reload the
     * source already freed them all: the tags only forget theirs.
     */
    private static void sweep(ImageSource source) {
        int generation = ImageFamily.generation();
        if (generation != bakedGeneration) {
            bakedGeneration = generation;
            for (WorldTag t : BAKED) {
                t.tile = null;
                t.tileTexture = null;
            }
            BAKED.clear();
            return;
        }
        for (Iterator<WorldTag> it = BAKED.iterator(); it.hasNext(); ) {
            WorldTag t = it.next();
            if (WorldTags.get(t.modId, t.id) != t || t.mode != WorldTag.Mode.SURFACE) {
                if (source != null && t.tileTexture != null) {
                    source.drop(t.tileTexture);
                }
                t.tile = null;
                t.tileTexture = null;
                it.remove();
            }
        }
    }
}
