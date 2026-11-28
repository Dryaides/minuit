import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.ThemeFiles;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * A settings page header with 0 to 3 of the mod's header buttons, in one look: where the title band ends and how
 * far apart the buttons sit. Not a site scene.
 *
 * <pre>
 *   java -Dbench.px=3 -cp "build/testbench;$CP;$MC" HeaderBench out/dir [family chroma dark|light]
 * </pre>
 */
public final class HeaderBench {

    private HeaderBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/header");
        dir.mkdirs();
        String family = args.length > 1 ? args[1] : "bubbly";
        String chroma = args.length > 2 ? args[2] : "cream";
        ThemeChoice.Variant variant = args.length > 3 && args[3].equals("light")
                ? ThemeChoice.Variant.LIGHT : ThemeChoice.Variant.DARK;
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        Theme theme = Themes.resolve(Themes.SLATE, new ThemeChoice(family, chroma, variant));
        BenchDraw.McFont font = new BenchDraw.McFont();
        String[] labels = {"Export", "Defaults", "Help"};
        for (int n = 0; n <= 3; n++) {
            SettingsModel model = new SettingsModel();
            boolean[] on = {true};
            Setting<Boolean> s = model.add(Setting.of("on", true, () -> on[0], v -> on[0] = v));
            SettingsPanel panel = new SettingsPanel(theme, null, 0, 0, model, "World options", () -> { }, null);
            for (int i = 0; i < n; i++) {
                panel.headerButton(labels[i], null, () -> { });
            }
            panel.tab("world", Icon.SETTINGS, "World").group("Display").toggle(s, "Show HUD", "The bars over the game")
                    .tab("player", Icon.USERS, "Player");
            model.begin();
            BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, panel.width(), panel.height());
            d.backdrop();
            panel.draw(d, -1, -1, 0F);
            d.save(new File(dir, "header-" + n + "-" + family + "-" + variant.id() + "-x" + BenchDraw.PX + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }
}
