package dev.dryaides.minuit.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dryaides.minuit.internal.KeyCategory;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

final class ThemeKeyMapping {

    // Not registered here: NeoForge registers it through RegisterKeyMappingsEvent, Fabric through the vanilla list.
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(KeyCategory.NAMESPACE, KeyCategory.PATH));

    private ThemeKeyMapping() {
    }

    static KeyMapping create(String name) {
        return new KeyMapping(name, InputConstants.UNKNOWN.getValue(), CATEGORY);
    }
}
