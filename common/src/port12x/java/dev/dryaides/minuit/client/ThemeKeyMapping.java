package dev.dryaides.minuit.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dryaides.minuit.internal.KeyCategory;
import net.minecraft.client.KeyMapping;

final class ThemeKeyMapping {

    private ThemeKeyMapping() {
    }

    static KeyMapping create(String name) {
        return new KeyMapping(name, InputConstants.UNKNOWN.getValue(), KeyCategory.LANG_KEY);
    }
}
