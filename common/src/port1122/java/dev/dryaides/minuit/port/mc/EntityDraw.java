package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.EntityView;
import dev.dryaides.minuit.client.GuiDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import dev.dryaides.minuit.internal.EntityPose;
import dev.dryaides.minuit.internal.ModelBounds;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Draws an {@link EntityView} in a box with the transform of 1.20.1's {@code renderEntityInInventory}, on
 * the GL matrix: 1.12.2's {@code GuiInventory.drawEntityOnScreen} takes a living entity only and turns it
 * toward the mouse. The yaw is core's (180 faces the viewer). The entity's angles are set for the draw and
 * put back after. Client only, not API.
 */
public final class EntityDraw {

    /** Entities made from an id, once per world, never spawned in it. */
    private static final Map<String, Entity> MADE = new HashMap<>();
    private static World madeIn;
    /** Each entity's recorded model, kept while the shape it was recorded with stays the same. */
    private static final Map<Entity, Measure> MEASURED = new WeakHashMap<>();
    private static final Set<Class<?>> FAILED = new HashSet<>();
    private static final Set<Class<?>> LOGGED = new HashSet<>();
    private static final org.apache.logging.log4j.Logger LOG = org.apache.logging.log4j.LogManager.getLogger("minuit");

    private EntityDraw() {
    }

    /** False with no world (the title screen) or an unknown id, so the caller draws its stand-in. */
    public static boolean draw(GuiDraw d, EntityView view, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        Minecraft mc = Minecraft.getMinecraft();
        if (view.isBlock()) {
            return block(d, view.type(), x0, y0, x1, y1);
        }
        Entity entity = view.entity() instanceof Entity ? (Entity) view.entity()
                : view.isPlayer() ? mc.player : made(mc.world, view.type());
        if (entity == null) {
            return false;
        }
        d.scissor(x0, y0, x1, y1);
        if (entity instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) entity;
            float body = living.renderYawOffset;
            float bodyO = living.prevRenderYawOffset;
            float head = living.rotationYawHead;
            float headO = living.prevRotationYawHead;
            float yRot = living.rotationYaw;
            float yRotO = living.prevRotationYaw;
            float xRot = living.rotationPitch;
            float xRotO = living.prevRotationPitch;
            living.renderYawOffset = living.prevRenderYawOffset = 0F;
            living.rotationYawHead = living.prevRotationYawHead = 0F;
            living.rotationYaw = living.prevRotationYaw = 0F;
            living.rotationPitch = living.prevRotationPitch = 0F;
            fitAndRender(entity, x0, y0, x1, y1, yaw, pitch);
            living.renderYawOffset = body;
            living.prevRenderYawOffset = bodyO;
            living.rotationYawHead = head;
            living.prevRotationYawHead = headO;
            living.rotationYaw = yRot;
            living.prevRotationYaw = yRotO;
            living.rotationPitch = xRot;
            living.prevRotationPitch = xRotO;
        } else {
            fitAndRender(entity, x0, y0, x1, y1, yaw, pitch);
        }
        d.endScissor();
        return true;
    }

    /** Measures with the angles at 0, as {@link #draw} leaves them, so the measure and the draw share one frame. */
    private static void fitAndRender(Entity entity, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        ModelBounds model = measured(entity);
        EntityPose at = model != null
                ? EntityPose.of(x0, y0, x1, y1, model, yaw, pitch)
                : EntityPose.ofHitbox(x0, y0, x1, y1, entity.width, entity.height, pitch);
        render(entity, (x0 + x1) / 2F, (y0 + y1) / 2F, at, yaw);
    }

    /** The 1.20.1 transform, turned in the outer matrix about the model's middle; lights as drawEntityOnScreen sets them. */
    private static void render(Entity entity, float x, float y, EntityPose at, float yaw) {
        GlStateManager.enableColorMaterial();
        GlStateManager.enableDepth();
        // The lights are fixed in eye space, so they are set under vanilla's matrix (x mirrored, z kept); this draw
        // mirrors z, which would put both lights behind the model.
        GlStateManager.pushMatrix();
        GlStateManager.scale(-1F, 1F, 1F);
        GlStateManager.rotate(180F, 0F, 0F, 1F);
        GlStateManager.rotate(135F, 0F, 1F, 0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 50F);
        GlStateManager.scale(at.size(), at.size(), -at.size());
        GlStateManager.rotate(180F, 0F, 0F, 1F);
        GlStateManager.rotate((float) Math.toDegrees(at.tilt()), 1F, 0F, 0F);
        GlStateManager.rotate(-yaw, 0F, 1F, 0F);
        GlStateManager.translate(-at.pivotX(), -at.pivotY(), -at.pivotZ());
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        manager.setPlayerViewY(180F);
        manager.setRenderShadow(false);
        // renderEntity does not set the lightmap coordinates (only renderEntityStatic does), so they keep the last GUI value.
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        // The models carry no vertex colour, so they take the current GL colour, which the GUI's last coloured quad
        // left at its own colour (the uploader only clears the cache). Only renderEntityStatic resets it to white.
        GlStateManager.color(1F, 1F, 1F, 1F);
        manager.renderEntity(entity, 0D, 0D, 0D, 0F, 1F, false);
        manager.setRenderShadow(true);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.disableDepth();
    }

    private static Entity made(World world, String type) {
        if (world == null) {
            return null;
        }
        if (world != madeIn) {
            MADE.clear();
            MEASURED.clear();
            madeIn = world;
        }
        return MADE.computeIfAbsent(type, id -> {
            ResourceLocation parsed = GameIds.id(id);
            return parsed == null ? null : EntityList.createEntityByIDFromName(parsed, world);
        });
    }

    /** What changes a model's shape and shows from outside: hitbox, sneaking, worn and held items. */
    private static final class Shape {
        private final float width;
        private final float height;
        private final boolean sneaking;
        private final List<Object> gear;

        private Shape(float width, float height, boolean sneaking, List<Object> gear) {
            this.width = width;
            this.height = height;
            this.sneaking = sneaking;
            this.gear = gear;
        }

        static Shape of(Entity entity) {
            List<Object> gear = new ArrayList<>();
            if (entity instanceof EntityLivingBase) {
                EntityLivingBase living = (EntityLivingBase) entity;
                for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
                    gear.add(living.getItemStackFromSlot(slot).getItem());
                }
            }
            return new Shape(entity.width, entity.height, entity.isSneaking(), gear);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Shape)) {
                return false;
            }
            Shape other = (Shape) o;
            return Float.compare(this.width, other.width) == 0 && Float.compare(this.height, other.height) == 0
                    && this.sneaking == other.sneaking && this.gear.equals(other.gear);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.width, this.height, this.sneaking, this.gear);
        }
    }

    /** {@code bounds} is null when the recording failed or came back unusable. */
    private static final class Measure {
        private final Shape shape;
        private final ModelBounds bounds;

        private Measure(Shape shape, ModelBounds bounds) {
            this.shape = shape;
            this.bounds = bounds;
        }
    }

    /** The model recorded once per shape, or null for the hitbox fit. */
    private static ModelBounds measured(Entity entity) {
        Shape shape = Shape.of(entity);
        Measure known = MEASURED.get(entity);
        if (known != null && known.shape.equals(shape)) {
            return known.bounds;
        }
        ModelBounds bounds = new ModelBounds();
        try {
            if (!ModelRecorder.record(entity, bounds)) {
                bounds = null;
            }
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(entity.getClass())) {
                LOG.warn("minuit: could not measure the model of {}, the preview fits its hitbox", entity.getClass().getName(), e);
            }
            bounds = null;
        }
        if (bounds != null && !bounds.usable()) {
            bounds = null;
        }
        if (bounds != null && LOGGED.add(entity.getClass())) {
            LOG.info("minuit: {} model centre ({}, {}, {}), half height {}, radius {}", entity.getClass().getName(),
                    bounds.centreX(), bounds.centreY(), bounds.centreZ(), bounds.halfHeight(), bounds.radius());
        }
        MEASURED.put(entity, new Measure(shape, bounds));
        return bounds;
    }

    /** The block's item model, scaled to the box. */
    private static boolean block(GuiDraw d, String id, int x0, int y0, int x1, int y1) {
        ItemStack stack = GameIds.stack(id);
        if (stack.isEmpty()) {
            return false;
        }
        float scale = Math.min(x1 - x0, y1 - y0) / 16F;
        d.push(x0 + (x1 - x0 - 16 * scale) / 2F, y0 + (y1 - y0 - 16 * scale) / 2F, scale);
        d.renderItem(stack, 0, 0);
        d.pop();
        return true;
    }
}
