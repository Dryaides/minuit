package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.Projection;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.CameraRoll;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The {@link WorldView} over the 1.12.2 client, shared by the bubble layer and the tag tick. Points go through
 * core's {@link Projection}. The camera is the view entity's interpolated feet plus {@code ActiveRenderInfo}'s
 * offset, which holds the eye height and the third-person distance as the world was drawn this frame.
 */
public final class GameWorldView implements WorldView {

    /** The FOV the world render used this frame, fed from Forge's FOV event; 0 until a frame is drawn. */
    public static volatile double renderFov;

    private static World lastWorld;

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

    /** Client tick end. A new {@code WorldClient} (dimension change, respawn, disconnect) drops the tags. */
    public static void tick() {
        Minecraft client = Minecraft.getMinecraft();
        if (client.world != lastWorld) {
            lastWorld = client.world;
            WorldTags.levelChanged();
        }
        if (client.world == null || client.player == null || client.getRenderViewEntity() == null) {
            return;
        }
        ScaledResolution scaled = new ScaledResolution(client);
        WorldTags.tick(new GameWorldView(client, scaled.getScaledWidth(), scaled.getScaledHeight(), 1F));
    }

    private static double lerp(float partial, double from, double to) {
        return from + (to - from) * partial;
    }

    @Override
    public boolean inWorld() {
        return client.world != null && client.player != null && client.getRenderViewEntity() != null;
    }

    @Override
    public Speaker speaker(int entityId, float partial) {
        Entity speaker = client.world.getEntityByID(entityId);
        if (speaker == null) {
            return null;
        }
        return new Speaker(lerp(partial, speaker.lastTickPosX, speaker.posX),
                lerp(partial, speaker.lastTickPosY, speaker.posY), lerp(partial, speaker.lastTickPosZ, speaker.posZ),
                speaker.getEyeHeight(), speaker.height, speaker.isEntityAlive(),
                speaker.getAlwaysRenderNameTagForRender(), speaker instanceof EntityPlayer,
                speaker == client.getRenderViewEntity());
    }

    /** The camera itself, not the view entity's eye: in third person they differ. */
    @Override
    public CameraPose camera(float partial) {
        Entity view = client.getRenderViewEntity();
        Vec3d offset = ActiveRenderInfo.getCameraPosition();
        float yaw = (float) lerp(partial, view.prevRotationYaw, view.rotationYaw);
        float pitch = (float) lerp(partial, view.prevRotationPitch, view.rotationPitch);
        float roll = CameraRoll.degrees();
        if (client.gameSettings.thirdPersonView == 2) {
            yaw += 180F;
            pitch = -pitch;
            roll = -roll;
        }
        double fov = renderFov > 0 ? renderFov : GameScreens.fov();
        return new CameraPose(lerp(partial, view.lastTickPosX, view.posX) + offset.x,
                lerp(partial, view.lastTickPosY, view.posY) + offset.y,
                lerp(partial, view.lastTickPosZ, view.posZ) + offset.z,
                yaw, pitch, roll, fov, guiWidth, guiHeight);
    }

    @Override
    public boolean firstPerson() {
        return client.gameSettings.thirdPersonView == 0;
    }

    @Override
    public int guiScale() {
        return new ScaledResolution(client).getScaleFactor();
    }

    @Override
    public double[] project(double x, double y, double z) {
        return Projection.ndc(camera(this.partial), x, y, z);
    }

    /** {@code rayTraceBlocks} skips blocks without a collision box and ignores fluids, as sight does. */
    @Override
    public boolean clear(double x0, double y0, double z0, double x1, double y1, double z1) {
        if (client.world == null) {
            return true;
        }
        return client.world.rayTraceBlocks(new Vec3d(x0, y0, z0), new Vec3d(x1, y1, z1), false, true, false) == null;
    }

    @Override
    public double crosshairHitDistance() {
        RayTraceResult hit = client.objectMouseOver;
        if (hit == null || hit.typeOfHit == RayTraceResult.Type.MISS || hit.hitVec == null) {
            return Double.POSITIVE_INFINITY;
        }
        CameraPose eye = camera(this.partial);
        double dx = hit.hitVec.x - eye.x();
        double dy = hit.hitVec.y - eye.y();
        double dz = hit.hitVec.z - eye.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
