package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import dev.dryaides.minuit.internal.TileRaster;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.CameraRoll;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.SurfaceSink;
import dev.dryaides.minuit.internal.port.WorldView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The HUD layer of {@link WorldBubbles}, under the chat: a {@link WorldView} over the 26.x client; and the world pass
 * of surface tags. Render thread only.
 */
public final class BubbleLayer {
    /** Below this the quad is hardly seen but its depth would still cut translucent things drawn behind it. */
    private static final int MIN_ALPHA = 16;

    private static final int FULL_BRIGHT = 0xF000F0;

    private BubbleLayer() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (WorldBubbles.quiet() && !WorldTags.any()) {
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

    /**
     * Surface tags as flat quads on their faces, from the loader's submit event after entities: {@code pose} is in
     * camera space as the loaders hand it over, {@code camera} the render camera. The collector draws later in the
     * frame, so each quad keeps its own copy of the corners. Map-in-a-frame render type: depth tested, polygon
     * offset, full bright; a panel's strings follow in the game font, polygon offset too.
     */
    public static void surfaces(PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (WorldTags.surfacesIdle()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 at = camera.pos;
        TileRaster.measure(client.font::width);
        WorldTags.surfaces(new Game(client), partial, new SurfaceSink() {
            @Override
            public void quad(String texture, int argb, double[] corners) {
                Identifier id = GameIds.id(texture);
                if (id == null || argb >>> 24 < MIN_ALPHA) {
                    return;
                }
                float[] xyz = new float[12];
                for (int i = 0; i < 12; i += 3) {
                    xyz[i] = (float) (corners[i] - at.x);
                    xyz[i + 1] = (float) (corners[i + 1] - at.y);
                    xyz[i + 2] = (float) (corners[i + 2] - at.z);
                }
                collector.submitCustomGeometry(pose, RenderTypes.textPolygonOffset(id), (p, vc) -> {
                    vertex(vc, p, xyz, 0, argb, 0F, 1F);
                    vertex(vc, p, xyz, 3, argb, 1F, 1F);
                    vertex(vc, p, xyz, 6, argb, 1F, 0F);
                    vertex(vc, p, xyz, 9, argb, 0F, 0F);
                });
            }

            @Override
            public void text(String text, int argb, double[] origin, float yaw, float pitch, float scale) {
                pose.pushPose();
                pose.last().pose()
                        .translate((float) (origin[0] - at.x), (float) (origin[1] - at.y), (float) (origin[2] - at.z))
                        .rotateY((float) Math.toRadians(yaw)).rotateX((float) Math.toRadians(pitch))
                        .scale(scale, -scale, scale);
                collector.submitText(pose, 0F, 0F, FormattedCharSequence.forward(text, Style.EMPTY), false,
                        Font.DisplayMode.POLYGON_OFFSET, FULL_BRIGHT, argb, 0, 0);
                pose.popPose();
            }
        });
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float[] xyz, int at, int argb, float u, float v) {
        vc.addVertex(pose, xyz[at], xyz[at + 1], xyz[at + 2]).setColor(255, 255, 255, argb >>> 24).setUv(u, v)
                .setLight(FULL_BRIGHT);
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
            return new CameraPose(eye.x, eye.y, eye.z, yaw, pitch, CameraRoll.degrees(), GameAccess.fov(GameScreens.camera(), partial),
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
        public boolean sneaking() {
            return client.player != null && client.player.isShiftKeyDown();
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
