package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.BaseComponent;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The layout problems found while the last root panel drew, for a dev, the Inspector's red outlines and the bench
 * (and later the editor). The only kind today is a text cut with an ellipsis; overlap and off-panel come later.
 * On with {@code -Dminuit.layoutCheck=true} or with the Inspector ({@code -Dminuit.inspect=true}), or by
 * {@link #enable} for a bench; off, every entry point returns on one boolean read and nothing is allocated.
 * Boxes are in the root panel's coordinates, except findings from a draw outside any panel ({@link #inPanel}
 * false), which are in the draw's own. Not API.
 */
public final class LayoutFindings {
    public static final int CUT = 0;

    private static volatile boolean on = Boolean.getBoolean("minuit.layoutCheck") || Inspector.ENABLED;
    private static final System.Logger LOG = System.getLogger("minuit");
    private static volatile Consumer<String> sink = line -> LOG.log(System.Logger.Level.INFO, line);
    private static final Set<String> logged = new HashSet<>();

    private static int count;
    private static float[] boxes = new float[64];
    private static int[] kinds = new int[16];
    private static String[] fulls = new String[16];
    private static String[] shown = new String[16];
    private static String[] languages = new String[16];
    private static int[] steps = new int[16];
    private static boolean[] panel = new boolean[16];
    private static BaseComponent[] components = new BaseComponent[16];

    private LayoutFindings() {
    }

    public static boolean enabled() {
        return on;
    }

    /** Turns the check on or off; a bench or a test does, a player cannot. */
    public static void enable(boolean now) {
        on = now;
    }

    /** Where the one-line-per-case dev log goes; the game's log by default. */
    public static void logTo(Consumer<String> to) {
        sink = to;
    }

    /** Forgets the session's logged cases, so a bench run logs each again. */
    public static void forgetLogged() {
        synchronized (logged) {
            logged.clear();
        }
    }

    /** Starts a frame: drops the last frame's findings. */
    public static synchronized void begin() {
        Arrays.fill(components, 0, count, null);
        count = 0;
    }

    /** A text cut to {@code shown} from {@code full} in a box of {@code w} by {@code h} at ({@code x}, {@code y}). */
    public static void cut(BaseComponent component, boolean inPanel, float x, float y, float w, float h,
                           String shown, String full) {
        if (!on) {
            return;
        }
        String language = HostState.language();
        int step = HostState.uiScaleSteps();
        synchronized (LayoutFindings.class) {
            if (count == fulls.length) {
                int n = count * 2;
                boxes = Arrays.copyOf(boxes, n * 4);
                kinds = Arrays.copyOf(kinds, n);
                fulls = Arrays.copyOf(fulls, n);
                LayoutFindings.shown = Arrays.copyOf(LayoutFindings.shown, n);
                languages = Arrays.copyOf(languages, n);
                steps = Arrays.copyOf(steps, n);
                panel = Arrays.copyOf(panel, n);
                components = Arrays.copyOf(components, n);
            }
            int at = count * 4;
            boxes[at] = x;
            boxes[at + 1] = y;
            boxes[at + 2] = w;
            boxes[at + 3] = h;
            kinds[count] = CUT;
            fulls[count] = full;
            LayoutFindings.shown[count] = shown;
            languages[count] = language;
            steps[count] = step;
            panel[count] = inPanel;
            components[count] = component;
            count++;
        }
        String who = component == null ? "?" : component.getClass().getSimpleName();
        String key = who + '\0' + full + '\0' + Math.round(w) + '\0' + language + '\0' + step;
        boolean fresh;
        synchronized (logged) {
            fresh = logged.add(key);
        }
        if (fresh) {
            sink.accept("layout: text cut in " + who + " box " + Math.round(w) + "x" + Math.round(h) + " at "
                    + Math.round(x) + "," + Math.round(y) + " lang=" + language + " uiScaleStep=" + step
                    + " full=\"" + full + "\" shown=\"" + shown + "\"");
        }
    }

    public static synchronized int size() {
        return count;
    }

    public static synchronized int kind(int i) {
        return kinds[i];
    }

    public static synchronized String full(int i) {
        return fulls[i];
    }

    public static synchronized String shown(int i) {
        return shown[i];
    }

    public static synchronized String language(int i) {
        return languages[i];
    }

    public static synchronized int uiScaleStep(int i) {
        return steps[i];
    }

    public static synchronized boolean inPanel(int i) {
        return panel[i];
    }

    public static synchronized BaseComponent component(int i) {
        return components[i];
    }

    /** x, y, width, height of finding {@code i}. */
    public static synchronized float box(int i, int part) {
        return boxes[i * 4 + part];
    }
}
