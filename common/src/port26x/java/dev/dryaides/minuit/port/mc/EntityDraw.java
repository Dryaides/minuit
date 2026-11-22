package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.EntityView;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dryaides.minuit.internal.EntityPose;
import dev.dryaides.minuit.internal.ModelBounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Draws an {@link EntityView} in a box, from the vanilla calls {@code InventoryScreen} uses, since the
 * angle variant of that helper is NeoForge's only. Client only, not API.
 */
public final class EntityDraw {

    /** Entities made from an id, once per level, never added to it. */
    private static final Map<String, Entity> MADE = new HashMap<>();
    private static Level madeIn;
    /** Since 26.2 getId throws on 0 and only adding to a level assigns one; negative ids never come from a server. */
    private static int nextId = -1;
    /** Each entity's recorded model, kept while the shape it was recorded with stays the same. */
    private static final Map<Entity, Measure> MEASURED = new WeakHashMap<>();
    private static final Set<EntityType<?>> FAILED = new HashSet<>();
    private static final Set<EntityType<?>> LOGGED = new HashSet<>();
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("minuit");

    private EntityDraw() {
    }

    /** False with no level (the title screen) or an unknown id, so the caller draws its stand-in. */
    public static boolean draw(GuiGraphicsExtractor g, EntityView view, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (view.isBlock()) {
            return block(g, view.type(), x0, y0, x1, y1);
        }
        Entity entity = view.entity() instanceof Entity live ? live : view.isPlayer() ? mc.player : made(mc.level, view.type());
        if (entity == null) {
            return false;
        }
        EntityRenderState state = mc.getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 0F;
            living.yRot = 0F;
            living.xRot = 0F;
            living.boundingBoxWidth = living.boundingBoxWidth / living.scale;
            living.boundingBoxHeight = living.boundingBoxHeight / living.scale;
            living.scale = 1F;
        }
        ModelBounds model = measured(mc, entity, state);
        EntityPose pose = model != null
                ? EntityPose.of(x0, y0, x1, y1, model, yaw, pitch)
                : EntityPose.ofHitbox(x0, y0, x1, y1, state.boundingBoxWidth, state.boundingBoxHeight, pitch);
        Quaternionf tilt = new Quaternionf().rotateX(pose.tilt());
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt).rotateY((float) Math.toRadians(-yaw));
        Vector3f pivot = rotation.transform(new Vector3f(pose.pivotX(), pose.pivotY(), pose.pivotZ())).negate();
        // The picture-in-picture state ignores the pose stack while the scissor applies it: map the box to the screen.
        Matrix3x2f m = g.pose();
        Vector2f a = m.transformPosition(new Vector2f(x0, y0));
        Vector2f b = m.transformPosition(new Vector2f(x1, y1));
        float scale = (float) Math.hypot(m.m00(), m.m01());
        g.entity(state, pose.size() * scale, pivot, rotation, tilt,
                Math.round(Math.min(a.x, b.x)), Math.round(Math.min(a.y, b.y)), Math.round(Math.max(a.x, b.x)), Math.round(Math.max(a.y, b.y)));
        return true;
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
        return MADE.computeIfAbsent(type, id -> {
            Identifier parsed = GameIds.id(id);
            EntityType<?> entityType = parsed == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(parsed).orElse(null);
            Entity entity = entityType == null ? null : GameScreens.previewEntity(entityType, level);
            if (entity != null) {
                entity.setId(nextId--);
            }
            return entity;
        });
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
    private static ModelBounds measured(Minecraft mc, Entity entity, EntityRenderState state) {
        Shape shape = Shape.of(entity);
        Measure known = MEASURED.get(entity);
        if (known != null && known.shape().equals(shape)) {
            return known.bounds();
        }
        ModelBounds bounds = new ModelBounds();
        try {
            mc.getEntityRenderDispatcher().submit(state, new CameraRenderState(), 0, 0, 0, new PoseStack(),
                    collector(new Recorder(bounds)));
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(entity.getType())) {
                LOG.warn("minuit: could not measure the model of {}, the preview fits its hitbox", entity.getType(), e);
            }
            bounds = null;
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
     * A collector that draws each submission into the recorder at once. A proxy, because its abstract methods
     * differ between 26.1, 26.2 and 26.3; overloads are told apart by their argument types.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static SubmitNodeCollector collector(Recorder recorder) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(EntityDraw.class.getClassLoader(),
                new Class<?>[] {SubmitNodeCollector.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "order":
                            return proxy;
                        case "submitModel":
                            if (args[0] instanceof Model model && args[2] instanceof PoseStack pose) {
                                model.setupAnim(args[1]);
                                model.renderToBuffer(pose, recorder, 0, 0, -1);
                            }
                            return null;
                        case "submitModelPart":
                            ((ModelPart) args[0]).render((PoseStack) args[1], recorder, 0, 0);
                            return null;
                        case "submitCustomGeometry":
                            ((SubmitNodeCollector.CustomGeometryRenderer) args[2]).render(((PoseStack) args[0]).last(), recorder);
                            return null;
                        case "submitItem", "submitBlockModel", "submitMovingBlock":
                            unitBlock(((PoseStack) args[0]).last().pose(), recorder);
                            return null;
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "equals":
                            return proxy == args[0];
                        case "toString":
                            return "minuit model recorder";
                        default:
                            return null;
                    }
                });
    }

    /** Items and blocks are drawn in the unit cube of their pose: its corners stand for the quads. */
    private static void unitBlock(Matrix4f pose, Recorder recorder) {
        Vector3f corner = new Vector3f();
        for (int i = 0; i < 8; i++) {
            pose.transformPosition(i & 1, (i >> 1) & 1, (i >> 2) & 1, corner);
            recorder.addVertex(corner.x, corner.y, corner.z);
        }
    }

    /** Keeps the positions only. setUv3 exists from 26.3 on, so no method here carries @Override. */
    private static final class Recorder implements VertexConsumer {
        private final ModelBounds bounds;

        Recorder(ModelBounds bounds) {
            this.bounds = bounds;
        }

        public VertexConsumer addVertex(float x, float y, float z) {
            this.bounds.add(x, y, z);
            return this;
        }

        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        public VertexConsumer setColor(int color) {
            return this;
        }

        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }

    /** The block's item model, scaled to the box: the block display path is not spiked yet. */
    private static boolean block(GuiGraphicsExtractor g, String id, int x0, int y0, int x1, int y1) {
        Identifier parsed = GameIds.id(id);
        ItemStack stack = parsed == null ? ItemStack.EMPTY
                : GameIds.ITEMS.getOptional(parsed).map(ItemStack::new).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) {
            return false;
        }
        float scale = Math.min(x1 - x0, y1 - y0) / 16F;
        g.pose().pushMatrix();
        g.pose().translate(x0 + (x1 - x0 - 16 * scale) / 2F, y0 + (y1 - y0 - 16 * scale) / 2F);
        g.pose().scale(scale, scale);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
        return true;
    }
}
