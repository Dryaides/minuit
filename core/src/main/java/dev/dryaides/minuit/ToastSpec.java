package dev.dryaides.minuit;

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
 */
public record ToastSpec(String title, String body, IconArt icon, int millis, String key, boolean stacked, Count count,
                        AlertComponent.Variant variant) {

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
        return new ToastSpec(this.title, this.body, icon, this.millis, this.key, this.stacked, this.count, this.variant);
    }

    public ToastSpec millis(int ms) {
        return new ToastSpec(this.title, this.body, this.icon, ms, this.key, this.stacked, this.count, this.variant);
    }

    public ToastSpec key(String key) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, key, this.stacked, this.count, this.variant);
    }

    /**
     * A severity: success for a done action, error for a failed one (with {@code BaseComponent.sound().deny()}),
     * warning, info. Null, the default, keeps the plain toast.
     */
    @Incubating
    public ToastSpec variant(AlertComponent.Variant variant) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked, this.count, variant);
    }

    /** True to show the title and two body lines together, with no title fade. */
    @Incubating
    public ToastSpec stacked(boolean stacked) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, stacked, this.count, this.variant);
    }

    /** A number counting up from 0 to {@code to} over {@link #COUNT_MS} under the title; the body follows it. */
    @Incubating
    public ToastSpec count(long to, String unit) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked,
                new Count(to, unit, COUNT_MS), this.variant);
    }

    /**
     * As {@link #count(long, String)} for an amount with a fraction: 0.5 counts up through "0.1", "0.3" to "0.5"
     * with one decimal.
     */
    @Incubating
    public ToastSpec count(double to, int decimals, String unit) {
        return new ToastSpec(this.title, this.body, this.icon, this.millis, this.key, this.stacked,
                new Count(to, unit, COUNT_MS, v -> AmountFormat.compact(v, decimals)), this.variant);
    }
}
