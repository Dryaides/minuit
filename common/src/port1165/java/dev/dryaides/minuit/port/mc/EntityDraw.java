package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import dev.dryaides.minuit.EntityView;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.internal.EntityPose;
import dev.dryaides.minuit.internal.ModelBounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Draws an {@link EntityView} in a box, from the calls 1.20.1's {@code InventoryScreen.renderEntityInInventory}
 * makes, on the frame's pose: the 1.16.5 helper takes a {@code LivingEntity} only and draws through the
 * GL matrix. The entity's angles are set for the draw and put back after, as the inventory does.
 * Client only, not API.
 */
public final class EntityDraw {

    /** Full brightness, the light the inventory draws its player with. */
    private static final int LIGHT = 15728880;
    /** 1.17+ {@code Lighting.INVENTORY_DIFFUSE_LIGHT_0} and {@code _1}, the lights its inventory entity is drawn under. */
    private static final Vector3f ENTITY_LIGHT_0 = unit(0.2F, -1.0F, -1.0F);
    private static final Vector3f ENTITY_LIGHT_1 = unit(-0.2F, -1.0F, 0.0F);

    /** Entities made from an id, once per level, never added to it. */
    private static final Map<String, Entity> MADE = new HashMap<>();
    private static Level madeIn;
    /** Each entity's recorded model, kept while the shape it was recorded with stays the same. */
    private static final Map<Entity, Measure> MEASURED = new WeakHashMap<>();
    private static final Set<EntityType<?>> FAILED = new HashSet<>();
    private static final Set<EntityType<?>> LOGGED = new HashSet<>();
    private static final org.apache.logging.log4j.Logger LOG = org.apache.logging.log4j.LogManager.getLogger("minuit");

    private EntityDraw() {
    }

    private static Vector3f unit(float x, float y, float z) {
        Vector3f v = new Vector3f(x, y, z);
        v.normalize();
        return v;
    }

    /** False with no level (the title screen) or an unknown id, so the caller draws its stand-in. */
    public static boolean draw(GuiDraw d, PoseStack pose, EntityView view, int x0, int y0, int x1, int y1,
                               float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (view.isBlock()) {
            return block(d, view.type(), x0, y0, x1, y1);
        }
        Entity entity = view.entity() instanceof Entity ? (Entity) view.entity() : view.isPlayer() ? mc.player : made(mc.level, view.type());
        if (entity == null) {
            return false;
        }
        d.scissor(x0, y0, x1, y1);
        if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) entity;
            float body = living.yBodyRot;
            float head = living.yHeadRot;
            float headO = living.yHeadRotO;
            float yRot = living.yRot;
            float xRot = living.xRot;
            living.yBodyRot = 0F;
            living.yHeadRot = 0F;
            living.yHeadRotO = 0F;
            living.yRot = 0F;
            living.xRot = 0F;
            fitAndRender(pose, entity, x0, y0, x1, y1, yaw, pitch);
            living.yBodyRot = body;
            living.yHeadRot = head;
            living.yHeadRotO = headO;
            living.yRot = yRot;
            living.xRot = xRot;
        } else {
            fitAndRender(pose, entity, x0, y0, x1, y1, yaw, pitch);
        }
        d.endScissor();
        return true;
    }

    /** Measures with the angles at 0, as {@link #draw} leaves them, so the measure and the draw share one frame. */
    private static void fitAndRender(PoseStack pose, Entity entity, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        ModelBounds model = measured(entity);
        EntityPose at = model != null
                ? EntityPose.of(x0, y0, x1, y1, model, yaw, pitch)
                : EntityPose.ofHitbox(x0, y0, x1, y1, entity.getBbWidth(), entity.getBbHeight(), pitch);
        Quaternion tilt = Vector3f.XP.rotation(at.tilt());
        Quaternion rotation = Vector3f.ZP.rotation((float) Math.PI);
        rotation.mul(tilt);
        rotation.mul(Vector3f.YP.rotationDegrees(-yaw));
        Vector3f pivot = new Vector3f(at.pivotX(), at.pivotY(), at.pivotZ());
        pivot.transform(rotation);
        pivot.mul(-1F);
        render(pose, entity, (x0 + x1) / 2F, (y0 + y1) / 2F, at, pivot, rotation, tilt);
    }

    /** 1.20.1's {@code InventoryScreen.renderEntityInInventory} for any entity, turned in the outer pose about its model's middle. */
    private static void render(PoseStack pose, Entity entity, float x, float y, EntityPose at, Vector3f pivot,
                               Quaternion rotation, Quaternion tilt) {
        pose.pushPose();
        pose.translate(x, y, 50F);
        // PoseStack.scale with mixed signs feeds a negative product to fastInvCubeRoot and breaks the normals;
        // vanilla puts its z mirror on the model-view matrix, which leaves the normals alone.
        pose.last().pose().multiply(Matrix4f.createScaleMatrix(at.size(), at.size(), -at.size()));
        // 1.16.5 lights are fixed-function: vanilla's GL scalef(1, 1, -1) also mirrors the normals' z, so mirror it here.
        pose.last().normal().mul(Matrix3f.createScaleMatrix(1F, 1F, -1F));
        pose.translate(pivot.x(), pivot.y(), pivot.z());
        pose.mulPose(rotation);
        // 1.16.5 draws its inventory player under the GUI's 3D item lights, which leave the faces toward the viewer
        // and the right side at ambient. 1.17 added the entity lights below; the normals here are mirrored on z,
        // so the lights are too, to light each face as 1.17+ does.
        RenderSystem.setupLevelDiffuseLighting(ENTITY_LIGHT_0, ENTITY_LIGHT_1, Matrix4f.createScaleMatrix(1F, 1F, -1F));
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        tilt.conj();
        dispatcher.overrideCameraOrientation(tilt);
        dispatcher.setRenderShadow(false);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderSystem.runAsFancy(() -> dispatcher.render(entity, 0D, 0D, 0D, 0F, 1F, pose, buffers, LIGHT));
        buffers.endBatch();
        dispatcher.setRenderShadow(true);
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    private static Entity made(Level level, String type) {
        if (level == null) {
            return null;
        }
        if (level != madeIn) {
            MADE.clear();
            MEASURED.clear();
            madeIn = level;
        }
        return MADE.computeIfAbsent(type, id -> EntityType.byString(id)
                .map(entityType -> entityType.create(level)).orElse(null));
    }

    /** What changes a model's shape and shows from outside: hitbox, pose, worn and held items. */
    private static final class Shape {
        private final float width;
        private final float height;
        private final Object pose;
        private final List<Object> gear;

        private Shape(float width, float height, Object pose, List<Object> gear) {
            this.width = width;
            this.height = height;
            this.pose = pose;
            this.gear = gear;
        }

        static Shape of(Entity entity) {
            List<Object> gear = new ArrayList<>();
            if (entity instanceof LivingEntity) {
                LivingEntity living = (LivingEntity) entity;
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    gear.add(living.getItemBySlot(slot).getItem());
                }
            }
            return new Shape(entity.getBbWidth(), entity.getBbHeight(), entity.getPose(), gear);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Shape)) {
                return false;
            }
            Shape other = (Shape) o;
            return Float.compare(this.width, other.width) == 0 && Float.compare(this.height, other.height) == 0
                    && this.pose == other.pose && this.gear.equals(other.gear);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.width, this.height, this.pose, this.gear);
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

        Shape shape() {
            return this.shape;
        }

        ModelBounds bounds() {
            return this.bounds;
        }
    }

    /** The model recorded once per shape, or null for the hitbox fit. */
    private static ModelBounds measured(Entity entity) {
        Shape shape = Shape.of(entity);
        Measure known = MEASURED.get(entity);
        if (known != null && known.shape().equals(shape)) {
            return known.bounds();
        }
        ModelBounds bounds = new ModelBounds();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        try {
            dispatcher.render(entity, 0D, 0D, 0D, 0F, 1F, new PoseStack(), ModelRecorder.source(bounds), LIGHT);
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(entity.getType())) {
                LOG.warn("minuit: could not measure the model of {}, the preview fits its hitbox", entity.getType(), e);
            }
            bounds = null;
        } finally {
            dispatcher.setRenderShadow(true);
        }
        if (bounds != null && !bounds.usable()) {
            bounds = null;
        }
        if (bounds != null && LOGGED.add(entity.getType())) {
            LOG.info("minuit: {} model centre ({}, {}, {}), half height {}, radius {}", entity.getType(), bounds.centreX(),
                    bounds.centreY(), bounds.centreZ(), bounds.halfHeight(), bounds.radius());
        }
        MEASURED.put(entity, new Measure(shape, bounds));
        return bounds;
    }

    /** The block's item model, scaled to the box: the block display path is not spiked yet. */
    private static boolean block(GuiDraw d, String id, int x0, int y0, int x1, int y1) {
        ResourceLocation parsed = GameIds.id(id);
        ItemStack stack = parsed == null ? ItemStack.EMPTY
                : GameIds.ITEMS.getOptional(parsed).map(ItemStack::new).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) {
            return false;
        }
        float scale = Math.min(x1 - x0, y1 - y0) / 16F;
        // depth unscaled, so the block keeps the depth an item has and later layers still cover it
        d.push(x0 + (x1 - x0 - 16 * scale) / 2F, y0 + (y1 - y0 - 16 * scale) / 2F, scale);
        d.renderItem(stack, 0, 0);
        d.pop();
        return true;
    }
}
