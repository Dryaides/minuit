import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.DonutChartComponent;
import dev.dryaides.minuit.widget.ScrollComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.ToggleGroupComponent;
import dev.dryaides.minuit.internal.ThemeFiles;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The fixes for 2.2.0, one scene each: the donut's tooltip on a slice whose name the centre
 * shows whole (Iron), the text on the six accent fills in light and dark, and a toggle group scrolled 40 px in a
 * scroll box (labels must stay on their buttons).
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" FixBench build/testbench-shots/fix
 * </pre>
 * Run from the repository root, compiled with the other benches (add testbench/FixBench.java to run.sh's javac).
 */
public final class FixBench {

    private static final String[] ACCENTS = {"blue", "green", "orange", "rose", "violet", "midnight"};

    private FixBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/fix");
        dir.mkdirs();
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        BenchDraw.McFont font = new BenchDraw.McFont();
        Theme light = Themes.resolve(Themes.SLATE, new ThemeChoice("soft", "minimalist", ThemeChoice.Variant.LIGHT));
        Theme dark = Themes.resolve(Themes.SLATE, new ThemeChoice("soft", "minimalist", ThemeChoice.Variant.DARK));
        for (Theme theme : List.of(light, dark)) {
            String tag = theme == light ? "light" : "dark";
            donut(font, theme, new File(dir, "donut-tip-iron-" + tag + ".png"));
            accents(font, theme == light ? ThemeChoice.Variant.LIGHT : ThemeChoice.Variant.DARK,
                    new File(dir, "accent-ink-" + tag + ".png"));
            scrolled(font, theme, new File(dir, "scrolled-toggles-" + tag + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    /** The site's Storage card: Iron and Gold had no tooltip before, Copper and Diamond did. */
    private static void donut(BenchDraw.McFont font, Theme theme, File out) {
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 260, 140);
        d.backdrop();
        theme.frame().panel(d, theme.palette(), 0, 0, 260, 140);
        DonutChartComponent donut = new DonutChartComponent(new Box("storage", 8, 8, 200, 90))
                .slice("Iron", 420).slice("Gold", 130).slice("Copper", 260).slice("Diamond", 40);
        donut.draw(d, theme, -1, -1, 0F);
        int[] at = find(donut, "Iron");
        donut.draw(d, theme, at[0], at[1], 0F);
        List<String> tip = donut.tooltipAt(at[0], at[1]);
        if (tip != null) {
            d.tooltip(tip, at[0], at[1]);
        } else {
            System.out.println("donut: no tooltip on Iron");
        }
        d.save(out);
    }

    private static int[] find(DonutChartComponent donut, String name) {
        for (int y = donut.y(); y < donut.y() + donut.h(); y++) {
            for (int x = donut.x(); x < donut.x() + donut.w(); x++) {
                List<String> tip = donut.tooltipAt(x, y);
                if (tip != null && !tip.isEmpty() && tip.get(0).equals(name)) {
                    return new int[] {x, y};
                }
            }
        }
        return new int[] {donut.x() + donut.w() / 4, donut.y() + donut.h() / 2};
    }

    /** A primary button and a toggle group with its first segment on, under each shipped accent. */
    private static void accents(BenchDraw.McFont font, ThemeChoice.Variant variant, File out) {
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 250, 24 * ACCENTS.length + 8);
        d.backdrop();
        Theme base = Themes.resolve(Themes.SLATE, new ThemeChoice("soft", "minimalist", variant));
        base.frame().panel(d, base.palette(), 0, 0, 250, 24 * ACCENTS.length + 8);
        for (int i = 0; i < ACCENTS.length; i++) {
            Theme theme = Themes.resolve(Themes.SLATE,
                    new ThemeChoice("soft", "minimalist", variant).withAccent(ACCENTS[i]));
            int y = 6 + i * 24;
            new ButtonComponent(new Box("b" + i, 8, y, 80, 18), ACCENTS[i], () -> { })
                    .role(ButtonComponent.Role.PRIMARY).draw(d, theme, -1, -1, 0F);
            new ToggleGroupComponent(new Box("g" + i, 100, y + 1, 140, 16), List.of("Light", "Dark", "Glass"),
                    ToggleGroupComponent.Mode.SINGLE, Set.of(0), on -> { }).draw(d, theme, -1, -1, 0F);
        }
        d.save(out);
    }

    /** The theme page bug: a scroll box moved 40 px, the toggle group's labels on its buttons. */
    private static void scrolled(BenchDraw.McFont font, Theme theme, File out) {
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 240, 80);
        d.backdrop();
        theme.frame().panel(d, theme.palette(), 0, 0, 240, 80);
        ScrollComponent scroll = new ScrollComponent(new Box("body", 6, 6, 228, 68));
        scroll.add(new ToggleGroupComponent(new Box("variants", 10, 56, 200, 16),
                List.of("Light", "Dark", "Glass", "Auto"), ToggleGroupComponent.Mode.SINGLE, Set.of(1), on -> { }));
        scroll.add(new ButtonComponent(new Box("accent", 10, 96, 120, 18), "Accent row", () -> { }));
        scroll.add(new ToggleGroupComponent(new Box("more", 10, 136, 200, 16),
                List.of("One", "Two", "Three"), ToggleGroupComponent.Mode.SINGLE, Set.of(0), on -> { }));
        scroll.draw(d, theme, -1, -1, 0F);
        scroll.setScroll(40);
        d.backdrop();
        theme.frame().panel(d, theme.palette(), 0, 0, 240, 80);
        scroll.draw(d, theme, -1, -1, 0F);
        d.save(out);
    }
}
