import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A hovered cut text at three moments of its scroll: a settings page title too long for its band, and a button
 * label too long for its button, hovered by a pointer on the button's corner, off the text. Not a site scene.
 *
 * <pre>
 *   java -Dbench.px=3 -cp "build/testbench;$CP;$MC" CutScrollBench out/dir [family chroma dark|light]
 * </pre>
 */
public final class CutScrollBench {
    /** In the start pause, two seconds into the motion, and in the end pause. */
    private static final long[] MOMENTS = {500, 2500, 4500};
    private static final long FRAME_MS = 50;

    private CutScrollBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/cutscroll");
        dir.mkdirs();
        String family = args.length > 1 ? args[1] : "bubbly";
        String chroma = args.length > 2 ? args[2] : "cream";
        ThemeChoice.Variant variant = args.length > 3 && args[3].equals("light")
                ? ThemeChoice.Variant.LIGHT : ThemeChoice.Variant.DARK;
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        Theme theme = Themes.resolve(Themes.SLATE, new ThemeChoice(family, chroma, variant));
        BenchDraw.McFont font = new BenchDraw.McFont();

        SettingsModel model = new SettingsModel();
        boolean[] on = {true};
        Setting<Boolean> s = model.add(Setting.of("on", true, () -> on[0], v -> on[0] = v));
        SettingsPanel page = new SettingsPanel(theme, null, 0, 0, model,
                "Theme of Voice Parrots and their Talking Friends of the Great Northern Jungle Expedition", () -> { }, null);
        page.tab("world", Icon.SETTINGS, "World").group("Display").toggle(s, "Show HUD", "The bars over the game");
        model.begin();
        shoot(dir, "title", page.width(), page.height(), d -> page.draw(d, 40, 14, 0F), font, family, variant);
        shoot(dir, "title-away", page.width(), page.height(), d -> page.draw(d, -1, -1, 0F), font, family, variant);

        PanelComponent row = new PanelComponent(theme, (key, a) -> key, 0, 0) {
            {
                add(new ButtonComponent(new Box("b", 10, 10, 90, 20), "Download the whole world map", () -> { }));
            }

            @Override
            public int width() {
                return 110;
            }

            @Override
            public int height() {
                return 40;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
                this.theme.frame().panel(d, this.theme.palette(), 0, 0, 110, 40);
            }
        };
        shoot(dir, "button", 110, 40, d -> row.draw(d, 12, 28, 0F), font, family, variant);
        shoot(dir, "button-away", 110, 40, d -> row.draw(d, -1, -1, 0F), font, family, variant);
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    /** Draws frame after frame on a stepped clock, as the game would, and keeps the frame at each moment. */
    private static void shoot(File dir, String name, int w, int h, Consumer<Draw> frame, BenchDraw.McFont font,
                              String family, ThemeChoice.Variant variant) throws java.io.IOException {
        long[] now = {1_000_000L};
        long start = now[0];
        HostState.clock(() -> now[0]);
        for (long moment : MOMENTS) {
            BenchDraw.MockDraw d = null;
            while (now[0] - start <= moment) {
                d = new BenchDraw.MockDraw(font, w, h);
                d.backdrop();
                frame.accept(d);
                now[0] += FRAME_MS;
            }
            d.save(new File(dir, name + "-" + moment + "ms-" + family + "-" + variant.id() + "-x" + BenchDraw.PX + ".png"));
            if (name.endsWith("away")) {
                break;
            }
        }
        HostState.clock(System::currentTimeMillis);
    }
}
