import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.ToastSpec;
import dev.dryaides.minuit.internal.GameToasts;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;
import dev.dryaides.minuit.internal.showcase.McScenes;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The game's three advancement toasts as minuit draws them at the "Toasts: themed" setting: a task whose name wraps
 * to two lines (shown 2 s in, after the title has faded), a goal and a challenge (accent stripe), in
 * Vanilla light, Slate teal dark and Bubbly light. One shot per family.
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" GameToastBench build/testbench-shots/game-toasts
 * </pre>
 * Run from the repository root, compiled with the other benches (add testbench/GameToastBench.java to run.sh's javac).
 */
public final class GameToastBench {

    private static final int GAP = 6;

    private GameToastBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/game-toasts");
        dir.mkdirs();
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        dev.dryaides.minuit.widget.ItemLookup.plugIn(McScenes.LOOKUP);
        HostState.clock(() -> 100_000L);
        BenchDraw.McFont font = new BenchDraw.McFont();

        // Names, frames and icons as the game's en_us and advancement files give them.
        ToastSpec task = GameToasts.advancement("Advancement Made!", "The City at the End of the Game",
                ItemView.of("minecraft:purpur_block"));
        ToastSpec goal = GameToasts.advancement("Goal Reached!", "Sky's the Limit", ItemView.of("minecraft:elytra"));
        ToastSpec challenge = GameToasts.advancement("Challenge Complete!", "Monsters Hunted",
                ItemView.of("minecraft:diamond_sword"));

        for (String look : new String[] {"vanilla//light", "slate/teal/dark", "bubbly//light"}) {
            Theme theme = theme(look);
            BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 160 + 2 * GAP, 3 * 32 + 4 * GAP);
            d.backdrop();
            GameToasts.drawAdvancement(d, theme, task, GameToasts.Kind.TASK, GAP, GAP, 2000);
            GameToasts.drawAdvancement(d, theme, goal, GameToasts.Kind.GOAL, GAP, 2 * GAP + 32, 2000);
            GameToasts.drawAdvancement(d, theme, challenge, GameToasts.Kind.CHALLENGE, GAP, 3 * GAP + 64, 2000);
            d.save(new File(dir, "advancements-" + look.replace("//", "/").replace('/', '-') + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    /**
     * {@code family}, {@code family/chroma} or {@code family/chroma/variant}; an empty chroma is the family's first,
     * no variant the chroma's own.
     */
    private static Theme theme(String look) {
        String[] parts = look.split("/");
        ThemeFamily family = Themes.family(null, parts[0]);
        ThemeFamily.Chroma chroma = parts.length > 1 && !parts[1].isEmpty() ? family.chroma(parts[1]) : family.first();
        ThemeChoice.Variant variant = parts.length > 2
                ? ThemeChoice.Variant.valueOf(parts[2].toUpperCase(java.util.Locale.ROOT)) : chroma.auto();
        return new Theme(parts[0], chroma.palette(variant), family.frame());
    }
}
