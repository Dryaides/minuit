package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/**
 * A whole mod settings screen from a description of the config: its sections, and per value a title and, for a
 * number, its range. Each value gets the row its type calls for: a toggle for a {@code Boolean}, a slider for an
 * {@code Integer}, {@code Float} or {@code Double}, a choice for an enum, a text field for a {@code String}, a key
 * field for a {@link KeyBinding}. Every row has its reset to default; the bar under the rows holds "Reset all",
 * "Done" and "Cancel".
 *
 * <pre>{@code
 * SettingsModel model = new SettingsModel();
 * Setting<Boolean> vertigo = model.add(Setting.of("vertigo", true, cfg::vertigo, cfg::vertigo));
 * Setting<Integer> intensity = model.add(Setting.of("intensity", 100, cfg::intensity, cfg::intensity));
 * Setting<Mode> mode = model.add(Setting.of("mode", Mode.SMOOTH, cfg::mode, cfg::mode));
 * SettingsFile file = SettingsFile.of("vertige", model).load();
 * model.onChange(file::save);
 *
 * SettingsTemplate settings = SettingsTemplate.of("Vertige", model)
 *         .row(vertigo, "Vertigo")
 *         .row(intensity, "Intensity").range(0, 150, 5).unit("%")
 *         .row(mode, "Camera", "How the view tips toward the drop");
 *
 * // in the screen's init, with MinuitScreen.parent(previous) set so closing goes back there:
 * model.begin();
 * SettingsPanel page = settings.panel(theme, words, width, height, this::onClose);
 * }</pre>
 *
 * <p>The shape follows the size. Up to {@link SettingsPanel#SMALL_ROWS} rows (section titles included) make one
 * short compact list, each section a group title, with no rail and no search. Past that, several sections each get
 * an entry of the rail over one scrolling list, with the search field over the rail; one long section gets the
 * search field alone.
 *
 * <p>"Done" and the cross close; "Cancel" first puts every value back as it was at {@link SettingsModel#begin()},
 * through the model, so its change listener saves the restored values. The host calls {@code begin()} when the
 * screen opens, as for any {@link SettingsPanel}.
 */
@Incubating
public final class SettingsTemplate {

    private final String title;
    private final SettingsModel model;
    private final List<Section> sections = new ArrayList<>();
    private Entry last;

    private static final class Section {
        final String title;
        final List<Entry> entries = new ArrayList<>();

        Section(String title) {
            this.title = title;
        }
    }

    private static final class Entry {
        final Setting<?> setting;
        final String title;
        final String desc;
        Double min;
        Double max;
        Double step;
        String unit = "";
        String details;
        Function<Object, String> labels;

        Entry(Setting<?> setting, String title, String desc) {
            this.setting = setting;
            this.title = title;
            this.desc = desc;
        }
    }

    private SettingsTemplate(String title, SettingsModel model) {
        this.title = title == null ? "" : title;
        this.model = Objects.requireNonNull(model, "model");
    }

    /** {@code title} heads the panel; the settings given to {@link #row} belong to {@code model}. */
    public static SettingsTemplate of(String title, SettingsModel model) {
        return new SettingsTemplate(title, model);
    }

    /** Starts a section; rows declared before the first one go to an untitled section. */
    public SettingsTemplate section(String title) {
        this.sections.add(new Section(title == null ? "" : title));
        this.last = null;
        return this;
    }

    public SettingsTemplate row(Setting<?> setting, String title) {
        return row(setting, title, null);
    }

    /** {@code desc} shows under the title in a roomy list and as the row's tooltip in a compact one. */
    public SettingsTemplate row(Setting<?> setting, String title, String desc) {
        Objects.requireNonNull(setting, "setting");
        if (!this.model.settings().contains(setting)) {
            throw new IllegalArgumentException("setting " + setting.id() + " is not in this template's model");
        }
        kind(setting);
        if (this.sections.isEmpty()) {
            this.sections.add(new Section(""));
        }
        this.last = new Entry(setting, title, desc);
        this.sections.get(this.sections.size() - 1).entries.add(this.last);
        return this;
    }

    /** The slider's ends and step, for the number row declared last; a number row has no default range. */
    public SettingsTemplate range(double min, double max, double step) {
        Entry e = last("range");
        if (!(e.setting.defaultValue() instanceof Number)) {
            throw new IllegalStateException("range: " + e.setting.id() + " is not a number");
        }
        if (!(max > min) || !(step > 0)) {
            throw new IllegalArgumentException("range: " + min + " .. " + max + " by " + step);
        }
        e.min = min;
        e.max = max;
        e.step = step;
        return this;
    }

    /** Text after the number's value: {@code "%"}, {@code " s"}, {@code " blocks"}. */
    public SettingsTemplate unit(String unit) {
        last("unit").unit = unit == null ? "" : unit;
        return this;
    }

    /** The names an enum row shows; by default the constant's name in sentence case ({@code FAST_FALL}: "Fast fall"). */
    @SuppressWarnings("unchecked")
    public <E extends Enum<E>> SettingsTemplate labels(Function<E, String> label) {
        Entry e = last("labels");
        if (!(e.setting.defaultValue() instanceof Enum)) {
            throw new IllegalStateException("labels: " + e.setting.id() + " is not an enum");
        }
        e.labels = v -> label.apply((E) v);
        return this;
    }

    /** A tooltip on the row's title, after its description. */
    public SettingsTemplate details(String text) {
        last("details").details = text;
        return this;
    }

    /** Number of value rows declared. */
    public int rows() {
        int n = 0;
        for (Section s : this.sections) {
            n += s.entries.size();
        }
        return n;
    }

    /**
     * The settings panel, centred on a {@code screenW} x {@code screenH} screen. Call it again for a new theme or
     * size: the model keeps the opening snapshot, the scroll and the search.
     *
     * @param close closes the screen; with {@code MinuitScreen.parent(...)} set, that returns to the parent
     */
    public SettingsPanel panel(Theme theme, Words words, int screenW, int screenH, Runnable close) {
        Objects.requireNonNull(close, "close");
        SettingsPanel panel = new SettingsPanel(theme, words, SettingsPanel.left(screenW), SettingsPanel.top(screenH),
                this.model, this.title, close, null);
        fill(panel, close);
        return panel.centredIn(screenW, screenH);
    }

    void fill(SettingsPanel panel, Runnable close) {
        List<Section> shown = new ArrayList<>();
        for (Section s : this.sections) {
            if (!s.entries.isEmpty()) {
                shown.add(s);
            }
        }
        boolean titled = shown.size() > 1;
        boolean small = rows() + (titled ? shown.size() : 0) <= SettingsPanel.SMALL_ROWS;
        panel.tab("settings", this.title);
        if (!small && titled) {
            panel.railSections(true);
        } else if (!small) {
            panel.search(true);
        }
        int index = 0;
        for (Section s : shown) {
            if (titled && small) {
                panel.group(s.title);
            } else if (titled) {
                panel.section("s" + index, s.title);
            }
            index++;
            for (Entry e : s.entries) {
                add(panel, e);
            }
        }
        panel.resetAllButton()
                .bottomButton(words(panel, "minuit.settings.done", "Done"), null, close)
                .bottomButton(words(panel, "minuit.settings.cancel", "Cancel"),
                        words(panel, "minuit.settings.cancel_tip",
                                "Closes and puts back every setting as it was when the page opened"),
                        () -> {
                            this.model.undoChanges();
                            close.run();
                        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(SettingsPanel panel, Entry e) {
        Object def = e.setting.defaultValue();
        String desc = e.desc;
        switch (kind(e.setting)) {
            case TOGGLE -> panel.toggle((Setting<Boolean>) e.setting, e.title, desc);
            case TEXT -> panel.text((Setting<String>) e.setting, e.title, desc);
            case KEY -> panel.keybind((Setting<KeyBinding>) e.setting, e.title, desc);
            case CHOICE -> {
                Function<Object, String> label = e.labels != null ? e.labels : SettingsTemplate::sentence;
                panel.choice((Setting) e.setting, e.title, desc, (Function) label);
            }
            case NUMBER -> {
                if (e.min == null) {
                    throw new IllegalStateException("number row " + e.setting.id() + " needs range(min, max, step)");
                }
                double min = e.min;
                double max = e.max;
                double step = e.step;
                String unit = e.unit;
                if (def instanceof Integer) {
                    panel.slider((Setting<Integer>) e.setting, e.title, desc, (int) min, (int) max,
                            Math.max(1, (int) step), v -> v + unit);
                } else if (def instanceof Float) {
                    int places = places(step);
                    panel.slider((Setting<Float>) e.setting, e.title, desc, (float) min, (float) max, (float) step,
                            v -> String.format(Locale.ROOT, "%." + places + "f", v) + unit);
                } else {
                    int places = places(step);
                    panel.slider((Setting<Double>) e.setting, e.title, desc, min, max, step,
                            v -> String.format(Locale.ROOT, "%." + places + "f", v) + unit);
                }
            }
        }
        if (e.details != null && !e.details.isEmpty()) {
            panel.details(e.details);
        }
    }

    private enum Kind { TOGGLE, NUMBER, CHOICE, TEXT, KEY }

    private static Kind kind(Setting<?> setting) {
        Object def = setting.defaultValue();
        if (def instanceof Boolean) {
            return Kind.TOGGLE;
        }
        if (def instanceof Integer || def instanceof Float || def instanceof Double) {
            return Kind.NUMBER;
        }
        if (def instanceof Enum) {
            return Kind.CHOICE;
        }
        if (def instanceof String) {
            return Kind.TEXT;
        }
        if (def instanceof KeyBinding) {
            return Kind.KEY;
        }
        throw new IllegalArgumentException("setting " + setting.id() + ": no row for "
                + (def == null ? "a null default" : def.getClass().getSimpleName()));
    }

    static int places(double step) {
        java.math.BigDecimal d = new java.math.BigDecimal(Double.toString(step)).stripTrailingZeros();
        return Math.max(0, Math.min(4, d.scale()));
    }

    private static String sentence(Object constant) {
        String name = ((Enum<?>) constant).name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private Entry last(String call) {
        if (this.last == null) {
            throw new IllegalStateException(call + ": declare a row first");
        }
        return this.last;
    }

    private static String words(SettingsPanel panel, String key, String fallback) {
        String text = panel.words == null ? null : panel.words.get(key);
        return text == null || text.equals(key) ? fallback : text;
    }
}
