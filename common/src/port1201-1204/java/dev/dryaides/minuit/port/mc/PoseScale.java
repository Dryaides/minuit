package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.PoseStack;

/** The entity preview's z-mirrored scale, as each version's InventoryScreen.renderEntityInInventory applies it. */
final class PoseScale {
    private PoseScale() {
    }

    /**
     * 1.20.1 to 1.20.4 vanilla multiplies the matrix only (mulPoseMatrix); PoseStack.scale with mixed signs here feeds a
     * negative product to fastInvCubeRoot and darkens the model.
     */
    static void mirrored(PoseStack pose, float size) {
        pose.last().pose().scale(size, size, -size);
    }
}
