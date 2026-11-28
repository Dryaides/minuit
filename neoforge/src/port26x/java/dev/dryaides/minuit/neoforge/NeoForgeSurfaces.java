package dev.dryaides.minuit.neoforge;

import dev.dryaides.minuit.port.mc.BubbleLayer;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The in-world tag surfaces, submitted with the level's custom geometry. */
final class NeoForgeSurfaces {

    private NeoForgeSurfaces() {
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener(SubmitCustomGeometryEvent.class, event -> BubbleLayer.surfaces(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState));
    }
}
