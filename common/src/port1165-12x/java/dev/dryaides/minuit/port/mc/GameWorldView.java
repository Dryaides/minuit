package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.Projection;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.CameraRoll;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

/**
 * The {@link WorldView} over the 1.16.5 to 1.21.1 clients, shared by the bubble layer and the tag tick. These have
 * no {@code projectPointToScreen}, so points go through core's {@link Projection} from the main camera
 * as the world was drawn this frame (third person included).
 */
public final class GameWorldView implements WorldView {

    /** The FOV the world render used this frame, written by {@code GameRendererFovMixin}; 0 until a frame is drawn. */
    public static volatile double renderFov;

    private final Minecraft client;
    private final int guiWidth;
    private final int guiHeight;
    private final float partial;

    public GameWorldView(Minecraft client, int guiWidth, int guiHeight, float partial) {
        this.client = client;
        this.guiWidth = guiWidth;
        this.guiHeight = guiHeight;
        this.partial = partial;
    }

    private static Object lastLevel;

    /**
     * Client tick end. A level that went away since the last tick (disconnect) drops the tags; entering a level is
     * {@code WorldTagInputMixin}'s, at {@code setLevel}, so a tag added later in that tick stays.
     */
    public static void tick() {
        Minecraft client = Minecraft.getInstance();
        if (client.level != lastLevel) {
            if (client.level == null) {
                WorldTags.levelChanged(false);
            }
            lastLevel = client.level;
        }
        if (client.level == null) {
            return;
        }
        WorldTags.tick(new GameWorldView(client, client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight(), 1F));
    }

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

    /** The camera itself, not the camera entity's eye: in third person they differ. */
    @Override
    public CameraPose camera(float partial) {
        Camera camera = client.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        double fov = renderFov > 0 ? renderFov : GameBasics.fov();
        return new CameraPose(eye.x, eye.y, eye.z, camera.getYRot(), camera.getXRot(), CameraRoll.degrees(), fov, guiWidth, guiHeight);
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
        return Projection.ndc(camera(this.partial), x, y, z);
    }

    @Override
    public boolean clear(double x0, double y0, double z0, double x1, double y1, double z1) {
        Entity viewer = client.getCameraEntity();
        if (client.level == null || viewer == null) {
            return true;
        }
        return client.level.clip(new ClipContext(new Vec3(x0, y0, z0), new Vec3(x1, y1, z1),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer)).getType() == HitResult.Type.MISS;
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
        return client.gameRenderer.getMainCamera().getPosition().distanceTo(hit.getLocation());
    }
}
