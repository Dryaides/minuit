package dev.dryaides.minuit.dev;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudCamera;
import dev.dryaides.minuit.widget.HudCombo;
import dev.dryaides.minuit.widget.HudCompass;
import dev.dryaides.minuit.widget.HudDamageNumbers;
import dev.dryaides.minuit.widget.HudEventLog;
import dev.dryaides.minuit.widget.HudEventLog.Tone;
import dev.dryaides.minuit.widget.HudLayer;
import dev.dryaides.minuit.widget.HudWaypoint;
import dev.dryaides.minuit.draw.ItemView;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Generic over the command source so both loaders' client
 * dispatchers take it.
 */
public final class DevHud {

    private static final String MOD = "minuit_dev";
    private static final int WAYPOINT_COLOR = 0xFFE0B030;

    private static double wx;
    private static double wy;
    private static double wz;
    private static int hits;

    private DevHud() {
    }

    public static <S> LiteralArgumentBuilder<S> command() {
        return LiteralArgumentBuilder.<S>literal("minuit_devhud")
                .then(LiteralArgumentBuilder.<S>literal("on").executes(c -> run(DevHud::on)))
                .then(LiteralArgumentBuilder.<S>literal("off").executes(c -> run(DevHud::off)))
                .then(LiteralArgumentBuilder.<S>literal("hit").executes(c -> run(DevHud::hit)))
                .then(LiteralArgumentBuilder.<S>literal("loot").executes(c -> run(DevHud::loot)))
                .then(LiteralArgumentBuilder.<S>literal("waypoint").executes(c -> run(DevHud::waypoint)));
    }

    private static int run(Runnable action) {
        Minecraft.getInstance().execute(action);
        return 1;
    }

    private static void on() {
        HudLayer layer = HudLayer.main();
        layer.add(new FollowingCompass());
        layer.add(new HudWaypoint(MOD, "marks"));
        layer.add(new HudDamageNumbers(MOD, "hits"));
        layer.add(new HudCombo(MOD, "combo", HudAnchor.TOP_RIGHT));
        layer.add(new HudEventLog(MOD, "events", HudAnchor.BOTTOM_RIGHT));
        waypoint();
    }

    private static void off() {
        for (String id : new String[] {"compass", "marks", "hits", "combo", "events"}) {
            HudLayer.main().remove(MOD, id);
        }
    }

    private static void waypoint() {
        Player player = Minecraft.getInstance().player;
        if (player == null || !(HudLayer.main().get(MOD, "marks") instanceof HudWaypoint marks)) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        wx = eye.x + 12;
        wy = eye.y;
        wz = eye.z - 20;
        marks.waypoint("camp", wx, wy, wz, "Camp", WAYPOINT_COLOR);
    }

    private static void hit() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        Entity target = null;
        double best = 16 * 16;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e != player && e instanceof LivingEntity) {
                double d = e.distanceToSqr(player);
                if (d < best) {
                    best = d;
                    target = e;
                }
            }
        }
        double x;
        double y;
        double z;
        if (target != null) {
            x = target.getX();
            y = target.getY() + target.getBbHeight();
            z = target.getZ();
        } else {
            Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(5));
            x = at.x;
            y = at.y;
            z = at.z;
        }
        hits++;
        float crit = 10F + hits * 3;
        if (HudLayer.main().get(MOD, "hits") instanceof HudDamageNumbers numbers) {
            numbers.hit(x, y, z, crit, true).hit(x + 0.4, y - 0.4, z, 2.5F, false);
        }
        if (HudLayer.main().get(MOD, "combo") instanceof HudCombo combo) {
            combo.hit(crit).hit(2.5F);
        }
    }

    private static void loot() {
        if (HudLayer.main().get(MOD, "events") instanceof HudEventLog log) {
            log.post("gold", Tone.GOOD, ItemView.of("minecraft:gold_nugget"), 3, "Gold");
            log.post("gold", Tone.GOOD, ItemView.of("minecraft:gold_nugget"), 3, "Gold");
            log.post("level", Tone.ACCENT, null, 0, "Level up! Sword reached level 2");
        }
    }

    private static final class FollowingCompass extends HudCompass {

        FollowingCompass() {
            super(MOD, "compass", HudAnchor.TOP_CENTER, 200);
        }

        @Override
        protected boolean needsCamera() {
            return true;
        }

        @Override
        protected void update(Draw d, float partial) {
            HudCamera cam = HudLayer.main().camera();
            if (cam.ready()) {
                heading(headingOfYaw(cam.yaw()));
                float dist = Math.round(Math.sqrt((wx - cam.x()) * (wx - cam.x()) + (wz - cam.z()) * (wz - cam.z())));
                marker("camp", bearing(cam.x(), cam.z(), wx, wz), dist, WAYPOINT_COLOR);
            }
            super.update(d, partial);
        }
    }
}
