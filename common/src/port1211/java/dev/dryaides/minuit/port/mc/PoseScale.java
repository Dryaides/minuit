package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.PoseStack;

/** The entity preview's z-mirrored scale, as each version's InventoryScreen.renderEntityInInventory applies it. */
final class PoseScale {
    private PoseScale() {
    }

    /** 1.21.1 vanilla calls PoseStack.scale, which flips the normal's z sign only. */
    static void mirrored(PoseStack pose, float size) {
        pose.scale(size, size, -size);
    }
}
