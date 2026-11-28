package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.KeyCategory;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

final class ThemeKeyMapping {

    // Not registered here: NeoForge registers it through RegisterKeyMappingsEvent, Fabric through the vanilla list.
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(KeyCategory.NAMESPACE, KeyCategory.PATH));

    private ThemeKeyMapping() {
    }

    static KeyMapping create(String name, int key) {
        return new KeyMapping(name, key, CATEGORY);
    }
}
