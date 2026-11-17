package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

/**
 * A row of numbered steps, each with a short label under it: tiers of an upgrade, levels of a reward.
 *
 * <pre>{@code
 * add(new TierLadderComponent(at(new Box("tiers", 10, 10, 150, 24)), 5)
 *         .labels(List.of("x2", "x4", "x8", "x16", "x32"))
 *         .current(2));
 * }</pre>
 *
 * <p>Steps before {@link #current(int)} are done, that one is current, the one after it is next and the rest are
 * locked. A marker holds a roman numeral, or an icon from {@link #icons(List)}. {@code current(steps)} marks all
 * done. A step's label is cut with dots when its cell is too narrow; a row too narrow for its markers shrinks
 * them to the cell. It shows and takes no input.
 *
 * <p>{@link #compact()} draws one line {@value #COMPACT_HEIGHT} px high: an optional {@link #lead} icon and short
 * label, then small markers. The step labels move to the tooltip of the step under the mouse, so two ladders fit
 * side by side in a narrow panel:
 *
 * <pre>{@code
 * add(new TierLadderComponent(at(new Box("nether", 10, 10, 70, TierLadderComponent.COMPACT_HEIGHT)), 5)
 *         .compact().lead(netherIcon, null).labels(List.of("x2", "x4", "x8", "x16", "x32")).current(2));
 * }</pre>
 */
@Incubating
public class TierLadderComponent extends BaseComponent {
    /** What a step shows. */
    public enum State { DONE, CURRENT, NEXT, LOCKED }

    /** Width and height of a marker. */
    public static final int MARKER = 13;
    /** The marker size when icons are set, so a 16-px item fits. */
    private static final int MARKER_ICON = 18;
    /** The height of a row with labels: marker, gap and one line of text. */
    public static final int HEIGHT = MARKER + 3 + 8;
    /** Width and height of a marker in a {@link #compact()} row. */
    public static final int COMPACT_MARKER = 9;
    /** The height of a {@link #compact()} row: a marker and the current step's one-pixel ring above and below. */
    public static final int COMPACT_HEIGHT = COMPACT_MARKER + 2;
    private static final int LEAD_GAP = 3;

    private static final int LABEL_GAP = 3;
    private static final int LINK_GAP = 2;
    private static final int[] ROMAN_VALUE = {10, 9, 5, 4, 1};
    private static final String[] ROMAN_TEXT = {"X", "IX", "V", "IV", "I"};

    private final int steps;
    private final List<String> labels = new ArrayList<>();
    private final List<IconArt> icons = new ArrayList<>();
    private int current;
    private boolean compact;
    private IconArt leadIcon;
    private String leadText;
    private int rowLeft;
    private int rowCell;

    public TierLadderComponent(Box box, int steps) {
        super(box);
        this.steps = Math.max(1, steps);
    }

    /** One short label per step, under its marker; a short list leaves the last steps without one. */
    public TierLadderComponent labels(List<String> texts) {
        labels.clear();
        if (texts != null) {
            for (String text : texts) {
                labels.add(text == null ? "" : text);
            }
        }
        return this;
    }

    /**
     * An icon per marker in place of the numeral; a null or short list keeps numerals for the missing ones. With
     * labels the markers shrink to keep them in a row shorter than 29 px (an 18 px marker, the gap and the text),
     * and an icon that no longer fits shows its numeral.
     */
    public TierLadderComponent icons(List<? extends IconArt> art) {
        icons.clear();
        if (art != null) {
            icons.addAll(art);
        }
        return this;
    }

    /**
     * One line of {@value #COMPACT_MARKER} px markers, centred in the box's height; the step labels show in the
     * tooltip of the step under the mouse, and a numeral wider than its marker is left out.
     */
    @Incubating
    public TierLadderComponent compact() {
        this.compact = true;
        return this;
    }

    /**
     * A {@link #compact()} row's leading icon and short label, either null for none, drawn before the steps in
     * the text colour; an icon taller than the row is left out.
     */
    @Incubating
    public TierLadderComponent lead(IconArt icon, String label) {
        this.leadIcon = icon;
        this.leadText = label == null || label.isEmpty() ? null : label;
        return this;
    }

    /** The step in progress, 0 for the first; the step count marks every step done. */
    public TierLadderComponent current(int current) {
        this.current = Math.max(0, Math.min(steps, current));
        return this;
    }

    public int current() {
        return current;
    }

    public int steps() {
        return steps;
    }

    public State state(int step) {
        if (step < current) {
            return State.DONE;
        }
        if (step == current) {
            return State.CURRENT;
        }
        return step == current + 1 ? State.NEXT : State.LOCKED;
    }

    @Override
    public TierLadderComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /** 1 to 39 as a roman numeral; any other number as digits. */
    public static String roman(int n) {
        if (n < 1 || n > 39) {
            return Integer.toString(n);
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < ROMAN_VALUE.length; i++) {
            while (n >= ROMAN_VALUE[i]) {
                out.append(ROMAN_TEXT[i]);
                n -= ROMAN_VALUE[i];
            }
        }
        return out.toString();
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Palette p = t.palette();
        if (compact) {
            renderCompact(d, t, p);
            return;
        }
        int cell = w / steps;
        int size = Math.min(icons.isEmpty() ? MARKER : MARKER_ICON, Math.min(cell, h));
        if (!labels.isEmpty() && h >= MARKER + LABEL_GAP + 8) {
            size = Math.min(size, h - LABEL_GAP - 8);
        }
        boolean labelled = !labels.isEmpty() && h >= size + LABEL_GAP + 8;
        int top = y + (labelled ? 0 : (h - size) / 2);
        for (int i = 0; i < steps; i++) {
            int cx = x + cell * i + cell / 2;
            int left = cx - size / 2;
            State state = state(i);
            if (i + 1 < steps) {
                link(d, p, left + size, cx + cell - size / 2, top + size / 2, i < current);
            }
            marker(d, t, p, state, i, left, top, size);
            String label = i < labels.size() ? labels.get(i) : "";
            if (labelled && !label.isEmpty()) {
                String shown = d.ellipsize(label, cell);
                d.text(shown, cx - Math.max(0, d.width(shown) - 1) / 2, top + size + LABEL_GAP, labelInk(p, state));
            }
        }
    }

    private void renderCompact(Draw d, Theme t, Palette p) {
        int left = x;
        int mid = y + h / 2;
        if (leadIcon != null && leadIcon.height() <= h) {
            leadIcon.draw(d, left, y + (h - leadIcon.height()) / 2, p.text(), 1F);
            left += leadIcon.width() + LEAD_GAP;
        }
        if (leadText != null) {
            String shown = d.ellipsize(leadText, Math.max(0, x + w - left - steps * COMPACT_MARKER));
            if (!shown.isEmpty()) {
                d.text(shown, left, mid - 4, p.text());
                left += d.width(shown) - 1 + LEAD_GAP;
            }
        }
        int cell = Math.max(1, (x + w - left) / steps);
        int size = Math.min(COMPACT_MARKER, Math.min(cell, h - 2));
        this.rowLeft = left;
        this.rowCell = cell;
        if (size <= 0) {
            return;
        }
        int top = y + (h - size) / 2;
        for (int i = 0; i < steps; i++) {
            int cx = left + cell * i + cell / 2;
            int ml = cx - size / 2;
            if (i + 1 < steps) {
                link(d, p, ml + size, cx + cell - size / 2, top + size / 2, i < current);
            }
            marker(d, t, p, state(i), i, ml, top, size);
        }
    }

    /** In a {@link #compact()} row: the hovered step's numeral and label, then the lines set with {@code tooltip}. */
    @Override
    public List<String> tooltipAt(double mx, double my) {
        List<String> base = super.tooltipAt(mx, my);
        if (!compact || rowCell <= 0 || !isOver(mx, my) || mx < rowLeft) {
            return base;
        }
        int i = (int) ((mx - rowLeft) / rowCell);
        String label = i < labels.size() ? labels.get(i) : "";
        if (i >= steps || label.isEmpty()) {
            return base;
        }
        List<String> out = new ArrayList<>();
        out.add(roman(i + 1) + "  " + label);
        if (base != null) {
            out.addAll(base);
        }
        return out;
    }

    private void link(Draw d, Palette p, int from, int to, int at, boolean done) {
        int a = from + LINK_GAP;
        int b = to - LINK_GAP;
        if (b > a) {
            d.fill(a, at, b, at + 1, done ? p.markInk() : p.track());
        }
    }

    private void marker(Draw d, Theme t, Palette p, State state, int i, int left, int top, int size) {
        int face = switch (state) {
            case DONE -> p.good();
            case CURRENT -> p.primary();
            case NEXT -> FormLook.quietFace(p);
            case LOCKED -> FormLook.disabledFace(p);
        };
        if (state == State.CURRENT && size >= 7) {
            t.frame().plate(d, p, left - 1, top - 1, size + 2, size + 2, 0, p.markInk());
        }
        t.frame().plate(d, p, left, top, size, size, face, 0);
        int ink = state == State.LOCKED ? p.disabledText() : Ink.on(p, face);
        IconArt icon = i < icons.size() ? icons.get(i) : null;
        if (icon != null && icon.width() <= size && icon.height() <= size) {
            icon.draw(d, left + (size - icon.width()) / 2, top + (size - icon.height()) / 2, ink, 1F);
            return;
        }
        String text = roman(i + 1);
        if (d.width(text) - 1 > size - 2) {
            if (compact) {
                return;
            }
            text = d.ellipsize(text, size - 2);
        }
        d.text(text, left + (size - Math.max(0, d.width(text) - 1)) / 2, top + (size - 7) / 2, ink);
    }

    private static int labelInk(Palette p, State state) {
        return switch (state) {
            case CURRENT -> p.text();
            case DONE, NEXT -> p.textSoft();
            case LOCKED -> p.disabledText();
        };
    }
}
