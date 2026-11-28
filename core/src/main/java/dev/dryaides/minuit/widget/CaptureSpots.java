package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * With {@code -Dminuit.spots=true}, the buttons the player can click now, published for scripted test clients: each
 * frame the root panel sets {@code capture.spot.<label>} to the button's centre {@code "x,y"} in window pixels, the
 * point a capture script's {@code clickspot <label>} clicks. The label is lowercased with every run of other
 * characters than letters and digits made one {@code _} ("Add to cart" is {@code add_to_cart}). Buttons sharing a
 * label, such as one per row of a list or one per card of a shop, are numbered in reading order from 1:
 * {@code add_to_cart#1}, {@code add_to_cart#2}...; the bare {@code add_to_cart} is the first one. A button gone
 * since the last frame loses its property. With an overlay open only its buttons are published, as only they take
 * the click; a surface drawing its own panel (a dialog, a drawer, a popover) gives that panel's buttons through
 * {@link BaseComponent#spotStops()}, so a dialog's actions are published under their labels ({@code buy},
 * {@code cancel}).
 */
final class CaptureSpots {

    static final boolean ENABLED = Boolean.getBoolean("minuit.spots");

    private static final String PREFIX = "capture.spot.";
    private static Set<String> last = new HashSet<>();

    private CaptureSpots() {
    }

    static void publish(Draw d, List<BaseComponent> clickable) {
        int gs = d.guiScale();
        if (gs <= 0) {
            return;
        }
        Set<String> now = new HashSet<>();
        Map<String, Integer> seen = new HashMap<>();
        List<ButtonComponent> buttons = new ArrayList<>();
        collect(clickable, buttons, 0);
        for (ButtonComponent b : buttons) {
            if (b.label() == null) {
                continue;
            }
            float cx = b.x() + b.w() / 2F;
            float cy = b.y() + b.h() / 2F;
            String key = key(b.label());
            if (key.isEmpty()) {
                continue;
            }
            int n = seen.merge(key, 1, Integer::sum);
            String at = Math.round((d.atX() + d.atScale() * cx) * gs) + "," + Math.round((d.atY() + d.atScale() * cy) * gs);
            for (String name : n == 1 ? List.of(PREFIX + key, PREFIX + key + "#1") : List.of(PREFIX + key + "#" + n)) {
                System.setProperty(name, at);
                now.add(name);
            }
        }
        for (String gone : last) {
            if (!now.contains(gone)) {
                System.clearProperty(gone);
            }
        }
        last = now;
    }

    private static void collect(List<BaseComponent> stops, List<ButtonComponent> out, int depth) {
        for (BaseComponent w : stops) {
            if (w instanceof ButtonComponent b) {
                out.add(b);
                continue;
            }
            List<BaseComponent> inner = w.spotStops();
            if (depth < 8 && !(inner.size() == 1 && inner.get(0) == w)) {
                collect(inner, out, depth + 1);
            }
        }
    }

    static String key(String label) {
        return label.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "_").replaceAll("^_|_$", "");
    }
}
