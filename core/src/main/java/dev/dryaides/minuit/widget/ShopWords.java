package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Words;

final class ShopWords {

    private ShopWords() {
    }

    static String missing(Words words, Currency currency, long amount) {
        return withArgs(words, "minuit.shop.short", currency.text(amount) + " " + currency.name() + " missing",
                currency.text(amount), currency.name());
    }

    static String left(Words words, int stock) {
        return withArgs(words, "minuit.shop.left", stock + " left", stock);
    }

    static String stock(Words words, int stock) {
        return withArgs(words, "minuit.shop.stock", "Stock " + stock, stock);
    }

    static String add(Words words, String key, int count) {
        return key + " " + withArgs(words, "minuit.shop.add_n", "Add " + count, count);
    }

    static String bought(Words words, int quantity, String name, String total, String currency) {
        return withArgs(words, "minuit.shop.bought", (quantity + " x " + name + ", " + total + " " + currency).trim(),
                quantity, name, total, currency);
    }

    static String boughtMany(Words words, int count, String total, String currency) {
        return withArgs(words, "minuit.shop.bought.many", (count + " items, " + total + " " + currency).trim(),
                count, total, currency);
    }

    private static String withArgs(Words words, String key, String english, Object... args) {
        if (words != null) {
            String found = words.get(key, args);
            if (!found.equals(key)) {
                return found;
            }
        }
        return english;
    }
}
