package dev.dryaides.minuit.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

final class ThemeKeyMapping {

    private ThemeKeyMapping() {
    }

    static KeyMapping create(String name) {
        return new KeyMapping(name, InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    }
}
