package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The HUD layer of {@link WorldBubbles}, under the chat: a {@link WorldView} over the 26.x client. Client only, render thread only. */
public final class BubbleLayer {

    private BubbleLayer() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (WorldBubbles.said().isEmpty() && !WorldTags.any()) {
            return;
        }
        GuiDraw d = new GuiDraw(graphics);
        BubbleFrame.draw(d, new Game(Minecraft.getInstance()), delta.getGameTimeDeltaPartialTick(false));
    }

    /** End of a client tick: ages the world tags and refreshes their occlusion. */
    public static void tick() {
        Minecraft client = Minecraft.getInstance();
        if (!client.isPaused()) {
            WorldTags.tick(new Game(client));
        }
    }

    private record Game(Minecraft client) implements WorldView {

        @Override
        public boolean inWorld() {
            return client.level != null && client.player != null;
        }

        @Override
        public Speaker speaker(int entityId, float partial) {
            Entity speaker = client.level.getEntity(entityId);
            if (speaker == null) {
                return null;
            }
            Vec3 at = speaker.getPosition(partial);
            return new Speaker(at.x, at.y, at.z, speaker.getEyeHeight(), speaker.getBbHeight(), speaker.isAlive(),
                    speaker.shouldShowName(), speaker instanceof Player, speaker == client.getCameraEntity());
        }

        @Override
        public CameraPose camera(float partial) {
            Entity camera = client.getCameraEntity();
            Vec3 eye = camera == null ? Vec3.ZERO : camera.getEyePosition(partial);
            float yaw = camera == null ? 0F : camera.getViewYRot(partial);
            float pitch = camera == null ? 0F : camera.getViewXRot(partial);
            return new CameraPose(eye.x, eye.y, eye.z, yaw, pitch, GameScreens.camera().getFov(),
                    client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
        }

        @Override
        public boolean firstPerson() {
            return client.options.getCameraType().isFirstPerson();
        }

        @Override
        public int guiScale() {
            return (int) client.getWindow().getGuiScale();
        }

        @Override
        public double[] project(double x, double y, double z) {
            Vec3 ndc = client.gameRenderer.projectPointToScreen(new Vec3(x, y, z));
            return new double[] {ndc.x, ndc.y, ndc.z};
        }

        @Override
        public void project(double x, double y, double z, double[] out) {
            Vec3 ndc = client.gameRenderer.projectPointToScreen(new Vec3(x, y, z));
            out[0] = ndc.x;
            out[1] = ndc.y;
            out[2] = ndc.z;
        }

        @Override
        public boolean clear(double x0, double y0, double z0, double x1, double y1, double z1) {
            return client.level.clip(new ClipContext(new Vec3(x0, y0, z0), new Vec3(x1, y1, z1),
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, client.getCameraEntity())).getType() == HitResult.Type.MISS;
        }

        @Override
        public double crosshairHitDistance() {
            HitResult hit = client.hitResult;
            if (hit == null || hit.getType() == HitResult.Type.MISS) {
                return Double.POSITIVE_INFINITY;
            }
            return hit.getLocation().distanceTo(GameScreens.camera().position());
        }
    }
}
