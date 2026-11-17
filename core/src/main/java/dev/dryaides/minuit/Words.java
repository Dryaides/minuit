package dev.dryaides.minuit;

/**
 * Translation, as the kit sees it. In game it is {@code I18n::get}; on the bench it is a lang file
 * read from disk. Either way a panel gets finished strings and never a {@code Component}.
 */
@FunctionalInterface
public interface Words {

    String get(String key, Object... args);

    /**
     * The {@code key + ".none"} entry for 0 and {@code key + ".one"} for 1 when they exist, else
     * {@code key}, so a player never reads "(s)".
     */
    default String plural(String key, long count, Object... args) {
        String specific = count == 0 ? key + ".none" : count == 1 ? key + ".one" : null;
        if (specific != null) {
            String text = get(specific, args);
            if (!text.equals(specific)) {
                return text;
            }
        }
        return get(key, args);
    }

    /**
     * The game language's code, such as {@code en_us} or {@code pl_pl}, which picks the plural rule of
     * {@link #count}. The default reads the game's own {@code language.code} entry; a missing entry reads as
     * English.
     */
    @Incubating
    default String language() {
        String code = get("language.code");
        return code == null || code.equals("language.code") ? "en_us" : code;
    }

    /**
     * The string for {@code count} things, with the forms of the game's language: {@code key + ".none"} for 0 when
     * it exists, else {@code key + "." + category} where the category is the language's plural form for that count
     * ({@code zero}, {@code one}, {@code two}, {@code few}, {@code many} or {@code other}, as in the Unicode CLDR
     * tables), else {@code key}. With no {@code args} the count itself is the one argument, so
     * {@code "room.count.other": "%s rooms"} reads "3 rooms".
     */
    @Incubating
    default String count(String key, long count, Object... args) {
        Object[] given = args.length == 0 ? new Object[] {count} : args;
        if (count == 0) {
            String none = get(key + ".none", given);
            if (!none.equals(key + ".none")) {
                return none;
            }
        }
        String category = dev.dryaides.minuit.internal.Plurals.category(language(), count);
        String form = key + "." + category;
        String text = get(form, given);
        if (!text.equals(form)) {
            return text;
        }
        if (!category.equals("other")) {
            String other = get(key + ".other", given);
            if (!other.equals(key + ".other")) {
                return other;
            }
        }
        return get(key, given);
    }
}
