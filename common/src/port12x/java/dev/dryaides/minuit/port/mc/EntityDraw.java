package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.EntityView;
import dev.dryaides.minuit.internal.EntityPose;
import dev.dryaides.minuit.internal.ModelBounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Draws an {@link EntityView} in a box, from the calls {@code InventoryScreen.renderEntityInInventory}
 * makes, written out because that helper takes a {@code LivingEntity} only. The entity's angles are set
 * for the draw and put back after, as the inventory does. Client only, not API.
 */
public final class EntityDraw {

    /** Full brightness, the light the inventory draws its player with. */
    private static final int LIGHT = 15728880;

    /** Entities made from an id, once per level, never added to it. */
    private static final Map<String, Entity> MADE = new HashMap<>();
    private static Level madeIn;
    /** Each entity's recorded model, kept while the shape it was recorded with stays the same. */
    private static final Map<Entity, Measure> MEASURED = new WeakHashMap<>();
    private static final Set<EntityType<?>> FAILED = new HashSet<>();
    private static final Set<EntityType<?>> LOGGED = new HashSet<>();
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("minuit");

    private EntityDraw() {
    }

    /** False with no level (the title screen) or an unknown id, so the caller draws its stand-in. */
    public static boolean draw(Draw d, GuiGraphics g, EntityView view, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (view.isBlock()) {
            return block(g, view.type(), x0, y0, x1, y1, yaw, pitch);
        }
        Entity entity = view.entity() instanceof Entity live ? live : view.isPlayer() ? mc.player : made(mc.level, view.type());
        if (entity == null) {
            return false;
        }
        // Draw.scissor, as GuiGraphics.enableScissor ignores the pose (a scaled or moved stage) before 26.x
        d.scissor(x0, y0, x1, y1);
        if (entity instanceof LivingEntity living) {
            float body = living.yBodyRot;
            float head = living.yHeadRot;
            float headO = living.yHeadRotO;
            float yRot = living.getYRot();
            float xRot = living.getXRot();
            living.yBodyRot = 0F;
            living.yHeadRot = 0F;
            living.yHeadRotO = 0F;
            living.setYRot(0F);
            living.setXRot(0F);
            fitAndRender(g, entity, x0, y0, x1, y1, yaw, pitch);
            living.yBodyRot = body;
            living.yHeadRot = head;
            living.yHeadRotO = headO;
            living.setYRot(yRot);
            living.setXRot(xRot);
        } else {
            fitAndRender(g, entity, x0, y0, x1, y1, yaw, pitch);
        }
        d.endScissor();
        return true;
    }

    /** Measures with the angles at 0, as {@link #draw} leaves them, so the measure and the draw share one frame. */
    private static void fitAndRender(GuiGraphics g, Entity entity, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        ModelBounds model = measured(entity);
        EntityPose pose = model != null
                ? EntityPose.of(x0, y0, x1, y1, model, yaw, pitch)
                : EntityPose.ofHitbox(x0, y0, x1, y1, entity.getBbWidth(), entity.getBbHeight(), pitch);
        Quaternionf tilt = new Quaternionf().rotateX(pose.tilt());
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt).rotateY((float) Math.toRadians(-yaw));
        Vector3f pivot = rotation.transform(new Vector3f(pose.pivotX(), pose.pivotY(), pose.pivotZ())).negate();
        render(g, entity, (x0 + x1) / 2F, (y0 + y1) / 2F, pose, pivot, rotation, tilt);
    }

    /** {@code InventoryScreen.renderEntityInInventory} for any entity, turned in the outer pose about its model's middle. */
    private static void render(GuiGraphics g, Entity entity, float x, float y, EntityPose pose, Vector3f pivot,
                               Quaternionf rotation, Quaternionf tilt) {
        g.pose().pushPose();
        g.pose().translate(x, y, 50F);
        PoseScale.mirrored(g.pose(), pose.size());
        g.pose().translate(pivot.x, pivot.y, pivot.z);
        g.pose().mulPose(rotation);
        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        tilt.conjugate();
        dispatcher.overrideCameraOrientation(tilt);
        dispatcher.setRenderShadow(false);
        RenderSystem.runAsFancy(() -> dispatcher.render(entity, 0D, 0D, 0D, 0F, 1F, g.pose(), g.bufferSource(), LIGHT));
        g.flush();
        dispatcher.setRenderShadow(true);
        g.pose().popPose();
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
    private record Shape(float width, float height, Object pose, List<Object> gear) {
        static Shape of(Entity entity) {
            List<Object> gear = new ArrayList<>();
            if (entity instanceof LivingEntity living) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    gear.add(living.getItemBySlot(slot).getItem());
                }
            }
            return new Shape(entity.getBbWidth(), entity.getBbHeight(), entity.getPose(), gear);
        }
    }

    /** {@code bounds} is null when the recording failed or came back unusable. */
    private record Measure(Shape shape, ModelBounds bounds) {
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

    /**
     * The block's item model, scaled to the box and turned by the same angles as an entity (210 is the
     * model's own GUI view): the block display path is not spiked yet.
     */
    private static boolean block(GuiGraphics g, String id, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        ResourceLocation parsed = GameIds.id(id);
        ItemStack stack = parsed == null ? ItemStack.EMPTY
                : GameIds.ITEMS.getOptional(parsed).map(ItemStack::new).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) {
            return false;
        }
        float scale = Math.min(x1 - x0, y1 - y0) / 16F;
        g.pose().pushPose();
        // depth unscaled, so the block keeps the depth an item has and later layers still cover it
        g.pose().translate((x0 + x1) / 2F, (y0 + y1) / 2F, 100F);
        g.pose().scale(scale, scale, 1F);
        g.pose().mulPose(new Quaternionf().rotateX((float) Math.toRadians(-pitch)).rotateY((float) Math.toRadians(yaw - 210F)));
        // renderItem moves to (8, 8, 150) before drawing: the turn pivots on the model's centre
        g.pose().translate(-8F, -8F, -150F);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        return true;
    }
}
