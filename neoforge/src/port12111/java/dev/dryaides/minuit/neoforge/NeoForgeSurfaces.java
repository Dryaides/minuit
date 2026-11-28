package dev.dryaides.minuit.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The in-world tag surfaces. NeoForge 21.11 has no custom geometry event: the game's submit storage still takes
 * submits after the opaque blocks, before it submits and draws the entities, so the surfaces join that draw.
 */
final class NeoForgeSurfaces {

    private NeoForgeSurfaces() {
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.AfterOpaqueBlocks.class, event -> BubbleLayer.surfaces(
                new PoseStack(), Minecraft.getInstance().gameRenderer.getSubmitNodeStorage(),
                event.getLevelRenderState().cameraRenderState));
    }
}
