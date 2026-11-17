package dev.dryaides.minuit;

/**
 * Writes a large whole amount short: 25000 as "25K", 5000000000 as "5B". It cuts, never rounds up, so a value
 * just under a unit never reads as the next one ("999.9K", not "1000K"). Fits {@code LongFunction<String>}, so
 * {@code Currency.format(AmountFormat::compact)} gives a currency short amounts.
 *
 * <pre>{@code
 * AmountFormat.compact(25_000);        // "25K"
 * AmountFormat.compact(1_250_000);     // "1.2M"
 * AmountFormat.compact(1_250_000, 2);  // "1.25M"
 * }</pre>
 */
@Incubating
public final class AmountFormat {
    private static final String[] SUFFIX = {"", "K", "M", "B", "T", "Qa", "Qi"};
    private static final int MAX_DECIMALS = 3;

    /** Units of a tech mod's energy and fluids; any string works as a unit. */
    public static final String FE = "FE";
    public static final String RF = "RF";
    public static final String MB = "mB";
    public static final String B = "B";

    private AmountFormat() {
    }

    /** The whole amount with a comma between thousands: 3250 as "3,250". */
    public static String exact(long amount) {
        String digits = Long.toString(amount);
        boolean negative = amount < 0;
        if (negative) {
            digits = digits.substring(1);
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                out.append(',');
            }
            out.append(digits.charAt(i));
        }
        return (negative ? "-" : "") + out;
    }

    /** {@link #exact(long)} and the unit: 3250 and {@link #MB} as "3,250 mB". */
    public static String exact(long amount, String unit) {
        return exact(amount) + " " + unit;
    }

    /** An amount against a capacity: "3,250 / 8,000 mB". */
    public static String exact(long amount, long capacity, String unit) {
        return exact(amount) + " / " + exact(capacity) + " " + unit;
    }

    /** {@link #compact(long)} and the unit: 1,250,000 and {@link #FE} as "1.2M FE". */
    public static String compact(long amount, String unit) {
        return compact(amount) + " " + unit;
    }

    /** Millibuckets as buckets from one bucket up, two decimals at most: 750 as "750 mB", 3250 as "3.25 B". */
    public static String fluid(long millibuckets) {
        if (Math.abs(millibuckets) < 1000) {
            return millibuckets + " " + MB;
        }
        return bucketText(millibuckets);
    }

    private static String bucketText(long mb) {
        long whole = mb / 1000;
        long frac = Math.abs(mb % 1000) / 10;
        String f = frac == 0 ? "" : frac % 10 == 0 ? "." + frac / 10 : "." + (frac < 10 ? "0" : "") + frac;
        return whole + f + " " + B;
    }

    /** One decimal at most, none when it is zero. Amounts under 1000 are written whole. */
    public static String compact(long amount) {
        return compact(amount, 1);
    }

    /**
     * An amount that may hold a fraction: under 1000 with up to {@code decimals} (0 to 3) decimals, trailing zeros
     * dropped ({@code 0.5} as "0.5", {@code 2.0} as "2"); from 1000 as {@link #compact(long, int)}.
     */
    @Incubating
    public static String compact(double amount, int decimals) {
        int keep = Math.max(0, Math.min(MAX_DECIMALS, decimals));
        if (Double.isNaN(amount) || Math.abs(amount) >= 999.5) {
            return compact(Double.isNaN(amount) ? 0L : Math.round(amount), keep);
        }
        java.math.BigDecimal v = java.math.BigDecimal.valueOf(amount).setScale(keep, java.math.RoundingMode.HALF_UP);
        v = v.stripTrailingZeros();
        if (v.signum() == 0) {
            return "0";
        }
        return v.scale() < 0 ? v.setScale(0).toPlainString() : v.toPlainString();
    }

    /** As {@link #compact(long)} with up to {@code decimals} (0 to 3) decimals; trailing zeros are dropped. */
    public static String compact(long amount, int decimals) {
        boolean negative = amount < 0;
        long a = amount == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(amount);
        int keep = Math.max(0, Math.min(MAX_DECIMALS, decimals));
        int tier = 0;
        long unit = 1;
        while (tier + 1 < SUFFIX.length && a / unit >= 1000) {
            unit *= 1000;
            tier++;
        }
        StringBuilder out = new StringBuilder();
        if (negative) {
            out.append('-');
        }
        out.append(a / unit);
        if (tier > 0 && keep > 0) {
            long step = unit;
            for (int i = 0; i < keep; i++) {
                step /= 10;
            }
            long frac = a % unit / step;
            if (frac > 0) {
                String digits = Long.toString(frac);
                StringBuilder f = new StringBuilder();
                for (int i = digits.length(); i < keep; i++) {
                    f.append('0');
                }
                f.append(digits);
                int end = f.length();
                while (f.charAt(end - 1) == '0') {
                    end--;
                }
                out.append('.').append(f, 0, end);
            }
        }
        return out.append(SUFFIX[tier]).toString();
    }
}
