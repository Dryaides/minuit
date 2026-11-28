package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.AmountFormat;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.TextMeasure;

/**
 * What a toast says: a title, a body that wraps, an optional 16 px icon. {@link ToastArt} draws it;
 * in game {@code client.Toasts.show} hands it to the game's toast stack.
 *
 * @param body   may be empty
 * @param icon   null for none
 * @param millis how long it stays, before the player's Notification Time option scales it
 * @param key    null, or a key: showing a toast with the key of one still on screen replaces its text
 *               and restarts its time
 * @param stacked true to show the title over two body lines from the start, instead of fading the title out
 * @param count  null, or a number that counts up from 0 under the title (a reward)
 * @param variant null for the plain toast, or a severity: an accent stripe, the title and, with no icon given,
 *                the {@link AlertComponent} icon, all in the theme's colour for it
 * @param width  the card's width in px, 0 for {@link ToastArt#W}; see {@link #width(int)}
 * @param keyHint null, or the line of key caps along the card's bottom; see {@link #keyHint(String)}
 * @param accent 0, or an ARGB colour the card's frame wears; see {@link #accent(int)}
 */
public record ToastSpec(String title, String body, IconArt icon, int millis, String key, boolean stacked, Count count,
                        AlertComponent.Variant variant, int width, InputLine keyHint, int accent) {

    public ToastSpec(String title, String body, IconArt icon, int millis, String key, boolean stacked, Count count,
                     AlertComponent.Variant variant) {
        this(title, body, icon, millis, key, stacked, count, variant, 0, null, 0);
    }

    public ToastSpec(String title, String body, IconArt icon, int millis, String key, boolean stacked, Count count,
                     AlertComponent.Variant variant, int width) {
        this(title, body, icon, millis, key, stacked, count, variant, width, null, 0);
    }

    /**
     * A number that counts up from 0 to {@code amount} over {@code ms}, written by {@code format} and {@code unit}
     * (empty for none): "+1.2M E" with {@link AmountFormat#compact(long)}, "0.5 g" with
     * {@link AmountFormat#compact(double, int)}.
     */
    @Incubating
    public record Count(double amount, String unit, int ms, java.util.function.DoubleFunction<String> format) {
        public Count {
            unit = unit == null ? "" : unit;
            ms = Math.max(0, ms);
            format = format == null ? v -> AmountFormat.compact(Math.round(v)) : format;
        }

        /** A whole amount, written with {@link AmountFormat#compact(long)}. */
        public Count(long to, String unit, int ms) {
            this(to, unit, ms, null);
        }

        /** The amount rounded to a whole number. */
        public long to() {
            return Math.round(this.amount);
        }

        /** The text at {@code shownMs}: eases out, so the last digits settle slowly. */
        public String textAt(long shownMs) {
            float f = this.ms == 0 ? 1F : Math.min(1F, Math.max(0F, shownMs / (float) this.ms));
            float eased = 1F - (1F - f) * (1F - f) * (1F - f);
            double now = f >= 1F ? this.amount : this.amount * eased;
            String n = this.format.apply(now);
            return this.unit.isEmpty() ? n : n + " " + this.unit;
        }
    }

    /** Count-up time for {@link #count(long, String)}. */
    public static final int COUNT_MS = 1200;

    public ToastSpec(String title, String body, IconArt icon, int millis, String key) {
        this(title, body, icon, millis, key, false, null);
    }

    public ToastSpec(String title, String body, IconArt icon, int millis, String key, boolean stacked, Count count) {
        this(title, body, icon, millis, key, stacked, count, null);
    }

    /** 5 seconds, as the game's advancement toast. */
    public static final int DEFAULT_MS = 5000;

    public ToastSpec {
        title = title == null ? "" : title;
        body = body == null ? "" : body;
        millis = Math.max(500, millis);
        width = width <= 0 ? 0 : Math.max(ToastArt.MIN_W, width);
    }

    public static ToastSpec of(String title, String body) {
        return new ToastSpec(title, body, null, DEFAULT_MS, null);
    }

    /** A reward toast: the title, the icon (an item) and {@code amount} counting up under it. */
    @Incubating
    public static ToastSpec reward(String title, IconArt icon, long amount, String unit) {
        return of(title, "").icon(icon).count(amount, unit);
    }

    /** As {@link #reward(String, IconArt, long, String)} for an amount with a fraction, {@code decimals} at most. */
    @Incubating
    public static ToastSpec reward(String title, IconArt icon, double amount, int decimals, String unit) {
        return of(title, "").icon(icon).count(amount, decimals, unit);
    }

    public ToastSpec icon(IconArt icon) {
        return new ToastSpec(this.title, this.body, icon, this.millis, this.key, this.stacked, this.count, this.variant, this.width, this.keyHint, this.accent);
    }

    public ToastSpec millis(int ms) {
        return new ToastSpec(this.title, this.body, this.icon, ms, this.key, this.stacked, this.count, this.variant, this.width, this.keyHint, this.accent);
    }

    public ToastSpec key(String key) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, key, this.stacked, this.count, this.variant, this.width, this.keyHint, this.accent);
    }

    /**
     * A severity: success for a done action, error for a failed one (with {@code BaseComponent.sound().deny()}),
     * warning, info. Null, the default, keeps the plain toast.
     */
    @Incubating
    public ToastSpec variant(AlertComponent.Variant variant) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked, this.count, variant, this.width, this.keyHint, this.accent);
    }

    /**
     * A colour for the card's frame: the theme's frame mixed toward {@code argb} so the toast keeps its family's look
     * and wears the tint at its edge. 0, the default, keeps the plain frame.
     */
    @Incubating
    public ToastSpec accent(int argb) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked, this.count, this.variant, this.width, this.keyHint, argb);
    }

    /**
     * The card's width in px, at least {@link ToastArt#MIN_W}; 0, the default, keeps {@link ToastArt#W}. A narrower
     * card keeps four stacked toasts clear of a wide panel's edge: the title is cut to fit and the body wraps
     * in what is left, the second line ending in an ellipsis. In game the toast stack must report this width
     * too (the loader's toast class reads {@code ToastSpec.width()}).
     */
    @Incubating
    public ToastSpec width(int width) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked, this.count, this.variant, width, this.keyHint, this.accent);
    }

    /** The card's width in px: {@link #width} or {@link ToastArt#W}. */
    @Incubating
    public int cardWidth() {
        return this.width == 0 ? ToastArt.W : this.width;
    }

    /**
     * The card's height in px, measured with {@link TextMeasure#font}: {@link ToastArt#H} for every toast without a
     * {@link #keyHint}; with one, {@link ToastArt#PAD} above and below the title, the body lines wrapped to the card
     * ({@link ToastArt#MAX_BODY_LINES} at most) or the count's number, {@link ToastArt#LINE} each, then
     * {@link ToastArt#GAP} and the key cap row, never under {@link ToastArt#H}. The toast stack must report it in game.
     */
    @Incubating
    public int cardHeight() {
        return ToastArt.height(TextMeasure.draw(), this, true);
    }

    /**
     * A line of key caps and words along the bottom of the card, for a toast the player answers from the game:
     * {@code "{J} Accept  {K} Decline"}, written as {@link InputLine#parse} reads it. The title and the first body
     * line sit above it, with no fade. The mod handles the keys itself. The other setters keep it; null or an empty
     * template removes it. Toasts cannot take a click in game, since the game shows them with no cursor; the key is
     * the way to answer one.
     */
    @Incubating
    public ToastSpec keyHint(String template) {
        InputLine hint = template == null || template.isEmpty() ? null : InputLine.parse(template);
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked, this.count, this.variant,
                this.width, hint, this.accent);
    }

    /** True to show the title and two body lines together, with no title fade. */
    @Incubating
    public ToastSpec stacked(boolean stacked) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, stacked, this.count, this.variant, this.width, this.keyHint, this.accent);
    }

    /** A number counting up from 0 to {@code to} over {@link #COUNT_MS} under the title; the body follows it. */
    @Incubating
    public ToastSpec count(long to, String unit) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked,
                new Count(to, unit, COUNT_MS), this.variant, this.width, this.keyHint, this.accent);
    }

    /**
     * As {@link #count(long, String)} for an amount with a fraction: 0.5 counts up through "0.1", "0.3" to "0.5"
     * with one decimal.
     */
    @Incubating
    public ToastSpec count(double to, int decimals, String unit) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked,
                new Count(to, unit, COUNT_MS, v -> AmountFormat.compact(v, decimals)), this.variant, this.width, this.keyHint, this.accent);
    }
}
