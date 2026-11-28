package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudCountdown;
import dev.dryaides.minuit.widget.HudKeyHints;
import dev.dryaides.minuit.widget.HudLayer;
import dev.dryaides.minuit.widget.HudMode;
import dev.dryaides.minuit.widget.HudPanel;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.widget.HudScoreBar;
import dev.dryaides.minuit.widget.HudTitle;
import dev.dryaides.minuit.widget.VanillaHud;
import dev.dryaides.minuit.internal.HostState;
import java.util.List;
import java.util.function.Supplier;

/** The newer HUD parts over a plain game frame, one group per state. */
public final class HudPartsDemo implements Demo {
    private static final int W = 320;
    private static final int H = 180;

    @Override
    public void states(Stage stage) {
        frame(stage, "panel with head and tint", () -> new HudPart[] {
                new HudPanel("demo", "p", HudAnchor.TOP_LEFT, 3).title("Arena").head(Mc.skin("Alex")).tint(0xFFC0443C)
                        .line(0, "Wave 3 of 5").line(1, "12 players left").line(2, "A very long status line that must be cut"),
                new HudPanel("demo", "q", HudAnchor.BOTTOM_RIGHT, 1).title("Plain").line(0, "No head, no tint")});
        frame(stage, "panel with title colour and icon", () -> new HudPart[] {
                new HudPanel("demo", "t", HudAnchor.TOP_LEFT, 2).title("Hunters").titleColour(0xFF3F6FD9)
                        .icon(dev.dryaides.minuit.draw.IconArt.item("minecraft:iron_sword")).tint(0xFF3F6FD9)
                        .line(0, "4 alive").line(1, "Next wave in 0:20")});
        frame(stage, "score bar", () -> new HudPart[] {
                new HudScoreBar("demo", "s", HudAnchor.TOP_CENTER, 2, 140).team(0, 0xFFC0443C).team(1, 0xFF3F6FD9)
                        .head(0, Mc.skin("Steve")).head(1, Mc.skin("Alex")).score(0, 12).score(1, 7).timer("04:32")});
        frame(stage, "title mid-stay, countdowns", () -> new HudPart[] {
                new HudTitle("demo", "t", HudAnchor.CENTER).show("Round 2", "Capture the flag", 0, 600000, 1000),
                new HudCountdown("demo", "c", HudAnchor.TOP_RIGHT).label("Next wave").remaining(8000).warnUnder(10000),
                new HudCountdown("demo", "d", HudAnchor.BOTTOM_RIGHT).label("Ends in").remaining(95000).warnUnder(10000)});
        frame(stage, "score bar with labels and rosters", () -> new HudPart[] {
                new HudScoreBar("demo", "r", HudAnchor.TOP_CENTER, 2, 220).team(0, 0xFF3F9E4A).team(1, 0xFFC0443C)
                        .label(0, "Chameleons 4/4").label(1, "Hunters 1").score(0, 4).score(1, 1).timer("04:32")
                        .roster(0, List.of(new HudScoreBar.Member(Mc.skin("Alex"), 0xFF3F9E4A),
                                new HudScoreBar.Member(Mc.skin("Steve"), 0xFFE0B030),
                                new HudScoreBar.Member(Mc.skin("Alex"), 0xFF3F9E4A),
                                new HudScoreBar.Member(Mc.skin("Steve"), 0xFF3F9E4A),
                                new HudScoreBar.Member(Mc.skin("Alex"), 0xFFE0B030),
                                new HudScoreBar.Member(Mc.skin("Steve"), 0xFF3F9E4A),
                                new HudScoreBar.Member(Mc.skin("Alex"), 0xFF3F9E4A)))
                        .roster(1, List.of(new HudScoreBar.Member(Mc.skin("Steve"), 0xFFC0443C)))});
        frame(stage, "roster with out players", () -> new HudPart[] {
                new HudScoreBar("demo", "o", HudAnchor.TOP_CENTER, 2, 220).team(0, 0xFF3F9E4A).team(1, 0xFFC0443C)
                        .label(0, "Red 2/4").label(1, "Blue 4/4").score(0, 2).score(1, 4).timer("02:10")
                        .roster(0, List.of(new HudScoreBar.Member(Mc.skin("Alex"), 0xFF3F9E4A),
                                HudScoreBar.Member.out(Mc.skin("Steve")),
                                new HudScoreBar.Member(Mc.skin("Alex"), 0xFF3F9E4A),
                                HudScoreBar.Member.out(Mc.skin("Alex"))))
                        .roster(1, List.of(new HudScoreBar.Member(Mc.skin("Steve"), 0xFFC0443C),
                                new HudScoreBar.Member(Mc.skin("Alex"), 0xFFC0443C)))});
        frame(stage, "panel line colours", () -> new HudPart[] {
                new HudPanel("demo", "l", HudAnchor.TOP_LEFT, 3).title("Hunter").tint(0xFFC0443C)
                        .line(0, "Points: 240").lineColor(0, 0xFFE0B030)
                        .line(1, "Role: Hunter").lineColor(1, 0xFFC0443C)
                        .line(2, "12 players left")});
        frame(stage, "countdown flash", () -> new HudPart[] {
                new HudCountdown("demo", "f", HudAnchor.CENTER).remaining(-1).flash("Whistle!", 600000)});
        frame(stage, "key hints", () -> new HudPart[] {
                new HudKeyHints("demo", "k", HudAnchor.BOTTOM_CENTER, 3).title("Controls")
                        .line(0, "{E} open  {Ctrl+F} find").line(1, "{mouse:left} place  {mouse:scroll} zoom")
                        .line(2, "{Shift+mouse:right} pick up")});
        frame(stage, "key hints with a status word", () -> new HudPart[] {
                new HudKeyHints("demo", "s", HudAnchor.BOTTOM_CENTER, 3).title("Dash")
                        .line(0, "{Q} dash").status(0, "ready", 0xFF4FBF5A)
                        .line(1, "{R} shield").status(1, "12 s", 0)
                        .line(2, "{F} flare")});
        for (HudMode mode : HudMode.values()) {
            frame(stage, "mode " + mode.name().toLowerCase(java.util.Locale.ROOT), mode, () -> new HudPart[] {
                    new HudPanel("demo", "m", HudAnchor.TOP_LEFT, 2).title("Kept in minimal").line(0, "Wave 3 of 5")
                            .line(1, "12 players left").showIn(HudMode.FULL, HudMode.MINIMAL),
                    new HudScoreBar("demo", "s", HudAnchor.TOP_CENTER, 2, 140).team(0, 0xFFC0443C).team(1, 0xFF3F6FD9)
                            .score(0, 12).score(1, 7).timer("04:32"),
                    new HudCountdown("demo", "w", HudAnchor.TOP_RIGHT).label("Woken").warnUnder(10000).remaining(8000)
                            .showIn(HudMode.FULL, HudMode.IMMERSIVE),
                    new HudPanel("demo", "q", HudAnchor.BOTTOM_RIGHT, 1).title("Asleep").line(0, "Never woken")
                            .showIn(HudMode.FULL, HudMode.IMMERSIVE)});
        }
    }

    private static void frame(Stage stage, String name, Supplier<HudPart[]> parts) {
        frame(stage, name, HudMode.FULL, parts);
    }

    /** {@code mode} as the player's pick; HIDDEN as the game's F1. */
    private static void frame(Stage stage, String name, HudMode mode, Supplier<HudPart[]> parts) {
        stage.state(name, W, H, s -> {
            s.noSurface();
            VanillaHud hud = new VanillaHud();
            hud.guiWidth(W);
            hud.guiHeight(H);
            hud.offhand(-1);
            hud.hidden(mode == HudMode.HIDDEN);
            HudLayer layer = new HudLayer();
            for (HudPart part : parts.get()) {
                layer.add(part);
            }
            s.paint((d, t) -> {
                world(d);
                HudMode was = HostState.hudMode();
                HostState.hudMode(mode);
                try {
                    layer.themes(id -> t).render(d, hud, 0F);
                } finally {
                    HostState.hudMode(was);
                }
            });
        });
    }

    private static void world(Draw d) {
        int horizon = H * 11 / 20;
        d.gradient(0, 0, W, horizon, 0xFF7FA8F0, 0xFF7FA8F0, 0xFFB9D2F7, 0xFFB9D2F7);
        d.fill(0, horizon, W, horizon + 4, 0xFF5E9E3A);
        d.gradient(0, horizon + 4, W, H, 0xFF7A5634, 0xFF7A5634, 0xFF4E3620, 0xFF4E3620);
    }
}
