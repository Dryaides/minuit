import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The settings kit, one shot each in slate/teal dark and vanilla light: buttons with a shortcut cap (plain, hovered,
 * primary, with an icon, disabled), a settings page after two edits (the undo count and the per-row reset), the
 * search across tabs, a stepped slider with labelled notches, launcher rows under section headers, and a colour row
 * with "Auto".
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" SettingsKitBench build/testbench-shots/settingskit
 * </pre>
 * Run from the repository root, compiled with the other benches (add testbench/SettingsKitBench.java to run.sh's javac).
 */
public final class SettingsKitBench {

    private static long now = 100_000L;

    private SettingsKitBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/settingskit");
        dir.mkdirs();
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        HostState.clock(() -> now);
        BenchDraw.McFont font = new BenchDraw.McFont();
        Theme dark = Themes.resolve(Themes.SLATE, new ThemeChoice("slate", "teal", ThemeChoice.Variant.DARK));
        Theme light = Themes.resolve(Themes.SLATE, new ThemeChoice("vanilla", "vanilla", ThemeChoice.Variant.LIGHT));
        for (Theme theme : List.of(dark, light)) {
            String tag = theme == dark ? "dark" : "light";
            shortcuts(font, theme, new File(dir, "button-shortcut-" + tag + ".png"));
            page(font, theme, null, new File(dir, "settings-changed-" + tag + ".png"));
            page(font, theme, "skin", new File(dir, "settings-search-" + tag + ".png"));
            launchers(font, theme, new File(dir, "settings-launchers-" + tag + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    private static void shortcuts(BenchDraw.McFont font, Theme theme, File out) {
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 260, 92);
        d.backdrop();
        theme.frame().panel(d, theme.palette(), 0, 0, 260, 92);
        new ButtonComponent(new Box("a", 8, 8, 110, 20), "Open", () -> { }).shortcut("F6").draw(d, theme, -1, -1, 0F);
        ButtonComponent hover = new ButtonComponent(new Box("b", 130, 8, 110, 20), "Open", () -> { }).shortcut("F6");
        hover.draw(d, theme, 150, 14, 0F);
        now += 500;
        hover.draw(d, theme, 150, 14, 0F);
        new ButtonComponent(new Box("c", 8, 36, 110, 20), "Workspaces", () -> { }).shortcut("F7")
                .role(ButtonComponent.Role.PRIMARY).draw(d, theme, -1, -1, 0F);
        new ButtonComponent(new Box("d", 130, 36, 110, 20), "Settings", () -> { }).icon(Icon.SETTINGS)
                .shortcut("O").draw(d, theme, -1, -1, 0F);
        new ButtonComponent(new Box("e", 8, 64, 110, 20), "Open", () -> { }).shortcut("F6")
                .disabled(true, "Needs a world").draw(d, theme, -1, -1, 0F);
        ButtonComponent.small(new Box("f", 130, 66, 60, 16), "Undo", () -> { }).shortcut("Z")
                .draw(d, theme, -1, -1, 0F);
        d.save(out);
    }

    /** A page of two tabs; two settings edited after the page opened. With a query, the search shows its results. */
    private static void page(BenchDraw.McFont font, Theme theme, String query, File out) {
        SettingsModel model = new SettingsModel();
        boolean[] hud = {true};
        int[] detail = {2};
        int[] distance = {8};
        boolean[] skin = {true};
        int[] cape = {0};
        Setting<Boolean> hudS = model.add(Setting.of("hud", true, () -> hud[0], v -> hud[0] = v));
        Setting<Integer> detailS = model.add(Setting.of("detail", 2, () -> detail[0], v -> detail[0] = v));
        Setting<Integer> distanceS = model.add(Setting.of("distance", 8, () -> distance[0], v -> distance[0] = v));
        Setting<Boolean> skinS = model.add(Setting.of("skin", true, () -> skin[0], v -> skin[0] = v));
        Setting<Integer> capeS = model.add(Setting.of("cape", 0, () -> cape[0], v -> cape[0] = v));
        String[] notches = {"Off", "Low", "Mid", "High"};
        SettingsPanel panel = new SettingsPanel(theme, null, 0, 0, model, "Camera", () -> { }, null)
                .tab("view", Icon.SETTINGS, "View")
                .group("Display")
                .toggle(hudS, "Show HUD", "The bars and the hotbar over the game")
                .steps(detailS, "Detail", "How much the far land shows", 0, 3, 1, i -> notches[i])
                .steps(distanceS, "Distance", "Chunks drawn around you", 2, 16, 2, i -> String.valueOf(i))
                .tab("skin", Icon.USERS, "Player")
                .group("Skin")
                .toggle(skinS, "Show skin layers", "The hat and jacket layers of your skin")
                .choice(capeS, "Cape", "Which cape you wear", "None", "Own", "Event")
                .tracks();
        model.begin();
        detailS.set(3);
        skinS.set(false);
        if (query != null) {
            for (BaseComponent wd : panel.widgets()) {
                if (wd instanceof TextFieldComponent field) {
                    field.focused(true);
                    query.codePoints().forEach(field::charTyped);
                    field.focused(false);
                    break;
                }
            }
        }
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, panel.width(), panel.height());
        d.backdrop();
        now += 1000;
        panel.draw(d, -1, -1, 0F);
        d.save(out);
    }

    /** Launcher rows under section headers, and a colour row with "Auto". */
    private static void launchers(BenchDraw.McFont font, Theme theme, File out) {
        SettingsModel model = new SettingsModel();
        int[] outline = {0xFF3FA7D6};
        Setting<Integer> outlineS = model.add(Setting.of("outline", 0xFF3FA7D6, () -> outline[0], v -> outline[0] = v));
        SettingsPanel panel = new SettingsPanel(theme, null, 0, 0, model, "Studio", () -> { }, null)
                .tab("more", Icon.SETTINGS, "More")
                .group("Workspaces")
                .action("Pose editor", "Pose the player model frame by frame", "Open", () -> { })
                .action("Skin painter", "Paint over your skin with layers", "Open", () -> { })
                .group("Look")
                .color(outlineS, "Outline colour", "The line around the picked block",
                        new int[] {0xFF3FA7D6, 0xFFE0B040, 0xFFD05050, 0xFF60C060})
                .autoColor("Auto", "Follows the theme's accent")
                .tracks();
        model.begin();
        outlineS.set(0xFFE0B040);
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, panel.width(), panel.height());
        d.backdrop();
        now += 1000;
        panel.draw(d, -1, -1, 0F);
        d.save(out);
    }
}
