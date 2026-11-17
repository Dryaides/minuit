package dev.dryaides.minuit.internal;

import java.util.Locale;

/**
 * The CLDR plural category of a whole count, for the languages Minecraft ships. Not API.
 * Categories: zero, one, two, few, many, other. Unknown languages use the English rule.
 */
public final class Plurals {

    private Plurals() {
    }

    /** {@code language} is a game code such as {@code en_us} or {@code pl_pl}, or a bare {@code pl}. */
    public static String category(String language, long count) {
        long n = Math.abs(count);
        long mod10 = n % 10;
        long mod100 = n % 100;
        switch (base(language)) {
            case "ja", "zh", "ko", "vi", "th", "id", "ms", "lzh":
                return "other";
            case "pt":
                if (isPortugal(language)) {
                    return n == 1 ? "one" : n != 0 && n % 1_000_000 == 0 ? "many" : "other";
                }
                return n <= 1 ? "one" : n != 0 && n % 1_000_000 == 0 ? "many" : "other";
            case "fr":
                return n <= 1 ? "one" : n != 0 && n % 1_000_000 == 0 ? "many" : "other";
            case "ru", "uk", "be":
                if (mod10 == 1 && mod100 != 11) {
                    return "one";
                }
                if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
                    return "few";
                }
                return "many";
            case "pl":
                if (n == 1) {
                    return "one";
                }
                if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
                    return "few";
                }
                return "many";
            case "cs", "sk":
                return n == 1 ? "one" : n >= 2 && n <= 4 ? "few" : "other";
            case "ar":
                if (n == 0) {
                    return "zero";
                }
                if (n == 1) {
                    return "one";
                }
                if (n == 2) {
                    return "two";
                }
                if (mod100 >= 3 && mod100 <= 10) {
                    return "few";
                }
                return mod100 >= 11 ? "many" : "other";
            case "lt":
                if (mod10 == 1 && (mod100 < 11 || mod100 > 19)) {
                    return "one";
                }
                return mod10 >= 2 && (mod100 < 11 || mod100 > 19) ? "few" : "other";
            case "lv":
                if (mod10 == 0 || mod100 >= 11 && mod100 <= 19) {
                    return "zero";
                }
                return mod10 == 1 && mod100 != 11 ? "one" : "other";
            case "ro":
                if (n == 1) {
                    return "one";
                }
                return n == 0 || mod100 >= 1 && mod100 <= 19 ? "few" : "other";
            case "mk", "is":
                return mod10 == 1 && mod100 != 11 ? "one" : "other";
            case "hr", "sr", "bs":
                if (mod10 == 1 && mod100 != 11) {
                    return "one";
                }
                return mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14) ? "few" : "other";
            case "sl":
                if (mod100 == 1) {
                    return "one";
                }
                if (mod100 == 2) {
                    return "two";
                }
                return mod100 == 3 || mod100 == 4 ? "few" : "other";
            case "he":
                return n == 1 ? "one" : n == 2 ? "two" : "other";
            case "ga":
                return n == 1 ? "one" : n == 2 ? "two" : n >= 3 && n <= 6 ? "few" : n >= 7 && n <= 10 ? "many" : "other";
            case "cy":
                return n == 0 ? "zero" : n == 1 ? "one" : n == 2 ? "two" : n == 3 ? "few" : n == 6 ? "many" : "other";
            default:
                return n == 1 ? "one" : "other";
        }
    }

    private static boolean isPortugal(String language) {
        String code = language.toLowerCase(Locale.ROOT);
        return code.endsWith("_pt") || code.endsWith("-pt");
    }

    private static String base(String language) {
        if (language == null) {
            return "en";
        }
        String code = language.toLowerCase(Locale.ROOT);
        int cut = code.indexOf('_');
        if (cut < 0) {
            cut = code.indexOf('-');
        }
        return cut < 0 ? code : code.substring(0, cut);
    }
}
