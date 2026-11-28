package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.KeyCategory;
import net.minecraft.client.KeyMapping;

final class ThemeKeyMapping {

    private ThemeKeyMapping() {
    }

    static KeyMapping create(String name, int key) {
        return new KeyMapping(name, key, KeyCategory.LANG_KEY);
    }
}
