import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudLayer;
import dev.dryaides.minuit.widget.HudRewardReveal;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.LabeledButtonRowComponent;
import dev.dryaides.minuit.widget.RewardReveal;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.VanillaHud;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;
import dev.dryaides.minuit.internal.showcase.McScenes;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The reward reveal on the HUD at three moments (the container opening, the list filling with the coins counting,
 * the end state) and the labelled button row at a wide and a narrow width, in slate/teal dark.
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" RewardBench build/testbench-shots/reward
 * </pre>
 * Run from the repository root, compiled with the other benches (add testbench/RewardBench.java to run.sh's javac).
 */
public final class RewardBench {

    private static long now = 100_000L;

    private RewardBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/reward");
        dir.mkdirs();
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        dev.dryaides.minuit.widget.ItemLookup.plugIn(McScenes.LOOKUP);
        HostState.clock(() -> now);
        ThemeFamily family = Themes.family(null, "slate");
        Theme theme = new Theme("slate", family.chroma("teal").palette(ThemeChoice.Variant.DARK), family.frame());
        BenchDraw.McFont font = new BenchDraw.McFont();

        int w = 320;
        int h = 180;
        VanillaHud hud = new VanillaHud();
        hud.guiWidth(w);
        hud.guiHeight(h);
        HudLayer.main().themes(id -> theme);
        HudRewardReveal reveal = HudLayer.main().add(new HudRewardReveal("bench", "reward", HudAnchor.CENTER));
        long start = now;
        reveal.show(RewardReveal.of("Gold crate").container(ItemView.of("minecraft:chest"))
                .amount(ItemView.of("minecraft:gold_nugget"), "Coins", 1250, "$")
                .line(ItemView.of("minecraft:diamond", 3), "3 Diamonds")
                .line(ItemView.of("minecraft:emerald", 2), "2 Emeralds")
                .amount(ItemView.of("minecraft:experience_bottle"), "Experience", 40, "XP"));
        shot(font, hud, w, h, start + 400, new File(dir, "reveal-1-opening.png"));
        shot(font, hud, w, h, start + HudRewardReveal.OPEN_MS + 2 * HudRewardReveal.LINE_MS + 200, new File(dir, "reveal-2-filling.png"));
        reveal.skip();
        shot(font, hud, w, h, now + 50, new File(dir, "reveal-3-end.png"));
        HudLayer.main().remove("bench", "reward");

        for (int width : new int[] {300, 150}) {
            BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 320, 70);
            d.backdrop();
            LabeledButtonRowComponent row = new LabeledButtonRowComponent(new dev.dryaides.minuit.Box("row", 10, 10, width, 0), "XP boost");
            for (String label : new String[] {"x2", "x5", "x10", "x25"}) {
                row.add(label, () -> { });
            }
            row.draw(d, theme, -1, -1, 0F);
            d.save(new File(dir, "row-" + width + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    private static void shot(BenchDraw.McFont font, VanillaHud hud, int w, int h, long at, File out) {
        now = at;
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, w, h);
        d.backdrop();
        HudLayer.main().render(d, hud, 0F);
        d.save(out);
    }
}
