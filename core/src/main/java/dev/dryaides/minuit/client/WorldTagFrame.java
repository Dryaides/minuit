package dev.dryaides.minuit.client;

import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.internal.ThemeGeneration;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.WorldView;

import java.util.Arrays;
import java.util.Comparator;

/** One frame of {@link WorldTags}: cull, project, size, fade, aim, then draw far to near. Render thread only. */
final class WorldTagFrame {

    static final int CAP = 64;

    private static final Comparator<WorldTag> NEAR_FIRST = Comparator.comparingDouble(t -> t.distance);
    private static WorldTag[] shown = new WorldTag[16];
    private static int count;
    private static int themeGeneration = Integer.MIN_VALUE;
    private static final double[] POINT = new double[3];
    private static final double[] NDC = new double[3];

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
        if (shown.length < all.length) {
            shown = new WorldTag[all.length];
        }
        int n = 0;
        for (WorldTag t : all) {
            if (!t.seeThrough && !t.clear || !t.anchor.resolve(view, partial, POINT)) {
                continue;
            }
            if (!t.backFace && !t.anchor.seenFrom(camera.x(), camera.y(), camera.z())) {
                continue;
            }
            double dx = POINT[0] - camera.x();
            double dy = POINT[1] - camera.y();
            double dz = POINT[2] - camera.z();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float alpha = alpha(distance, t.range, t.fade);
            if (alpha <= 0F) {
                continue;
            }
            view.project(POINT[0], POINT[1], POINT[2], NDC);
            if (NDC[2] > 1.0 || Math.abs(NDC[0]) > 1.1 || Math.abs(NDC[1]) > 1.1) {
                continue;
            }
            t.distance = distance;
            t.alpha = alpha;
            t.scale = scale(t, distance, camera, guiScale);
            t.screenX = (float) ((NDC[0] + 1.0) / 2.0 * camera.guiWidth());
            t.screenY = (float) ((1.0 - NDC[1]) / 2.0 * camera.guiHeight());
            shown[n++] = t;
        }
        Arrays.sort(shown, 0, n, NEAR_FIRST);
        Arrays.fill(shown, Math.min(n, CAP), n, null);
        count = Math.min(n, CAP);
        WorldTags.aimed = aim(camera.guiWidth() / 2.0, camera.guiHeight() / 2.0, view.crosshairHitDistance());
    }

    /** The nearest placed tag whose rectangle on screen holds the crosshair and that is nearer than what the crosshair hits. */
    private static WorldTag aim(double cx, double cy, double hitDistance) {
        for (int i = 0; i < count; i++) {
            WorldTag t = shown[i];
            if (t.distance >= hitDistance) {
                return null;
            }
            double halfW = t.width() * t.scale / 2.0;
            double halfH = t.height() * t.scale / 2.0;
            if (Math.abs(cx - t.screenX) <= halfW && Math.abs(cy - t.screenY) <= halfH) {
                return t;
            }
        }
        return null;
    }

    static void draw(Draw d, WorldView view, float partial) {
        int generation = ThemeGeneration.get();
        boolean newThemes = generation != themeGeneration;
        themeGeneration = generation;
        CameraPose camera = view.camera(partial);
        WorldTag aimed = WorldTags.aimed;
        for (int i = count - 1; i >= 0; i--) {
            WorldTag t = shown[i];
            if (newThemes || t.theme == null) {
                t.theme = WorldTags.themeFor(t.modId);
            }
            float s = t.scale;
            int w = t.width();
            int h = t.height();
            int left = Math.round(t.screenX / s - w / 2F);
            int top = Math.round(t.screenY / s - h / 2F);
            boolean isAimed = t == aimed;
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
}
