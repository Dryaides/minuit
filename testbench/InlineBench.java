import dev.dryaides.minuit.widget.AlertComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.DialogComponent;
import dev.dryaides.minuit.widget.EditableLabelComponent;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudCountdown;
import dev.dryaides.minuit.widget.HudLayer;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.widget.NoticeComponent;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.ToastArt;
import dev.dryaides.minuit.widget.ToastSpec;
import dev.dryaides.minuit.widget.ToggleComponent;
import dev.dryaides.minuit.widget.VanillaHud;
import dev.dryaides.minuit.widget.WindowComponent;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The 2.2 inline pieces, one shot each in slate/teal dark and vanilla light: a toggle with a caption and a disabled
 * button with its reason as a caption, a button armed by a first click, the notice line, a dialog with a field and
 * its error, the editable title idle and refused, a window with a banner and two trailing tab buttons, a toast with
 * a key hint, and the HUD countdown in steady text mode.
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" InlineBench build/testbench-shots/inline
 * </pre>
 * Run from the repository root, compiled with the other benches (add testbench/InlineBench.java to run.sh's javac).
 */
public final class InlineBench {

    private static long now = 100_000L;

    private InlineBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/inline");
        dir.mkdirs();
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        HostState.clock(() -> now);
        BenchDraw.McFont font = new BenchDraw.McFont();
        Theme dark = Themes.resolve(Themes.SLATE, new ThemeChoice("slate", "teal", ThemeChoice.Variant.DARK));
        Theme light = Themes.resolve(Themes.SLATE, new ThemeChoice("vanilla", "vanilla", ThemeChoice.Variant.LIGHT));
        for (Theme theme : List.of(dark, light)) {
            String tag = theme == dark ? "dark" : "light";
            controls(font, theme, new File(dir, "controls-" + tag + ".png"));
            dialog(font, theme, new File(dir, "dialog-input-" + tag + ".png"));
            title(font, theme, new File(dir, "title-edit-" + tag + ".png"));
            window(font, theme, new File(dir, "window-banner-" + tag + ".png"));
            toast(font, theme, new File(dir, "toast-keyhint-" + tag + ".png"));
            countdown(font, theme, new File(dir, "countdown-text-" + tag + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + dir.getAbsolutePath());
    }

    /** Toggle caption, reason caption, armed button, notice lines. */
    private static void controls(BenchDraw.McFont font, Theme theme, File out) {
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 260, 150);
        d.backdrop();
        theme.frame().panel(d, theme.palette(), 0, 0, 260, 150);
        new ToggleComponent(new Box("t", 8, 8, 200, ToggleComponent.CAPTION_HEIGHT), "Allow spectators", true, v -> { })
                .caption("Players outside the round can watch").draw(d, theme, -1, -1, 0F);
        ButtonComponent start = new ButtonComponent(new Box("s", 8, 36, 90, 20), "Start round", () -> { });
        start.disabled(true, "Needs 2 players").reasonCaption(true);
        start.draw(d, theme, -1, -1, 0F);
        ButtonComponent delete = new ButtonComponent(new Box("d", 120, 36, 90, 20), "Delete", () -> { })
                .clickToConfirm("Sure?", 3000);
        delete.mouseClicked(130, 40, 0);
        delete.mouseReleased(130, 40, 0);
        delete.draw(d, theme, -1, -1, 0F);
        new NoticeComponent(new Box("n1", 8, 80, 240, NoticeComponent.HEIGHT))
                .show(AlertComponent.Variant.SUCCESS, "Map saved").draw(d, theme, -1, -1, 0F);
        new NoticeComponent(new Box("n2", 8, 94, 240, NoticeComponent.HEIGHT))
                .show(AlertComponent.Variant.ERROR, "Only the host can start the round").draw(d, theme, -1, -1, 0F);
        new NoticeComponent(new Box("n3", 8, 108, 240, NoticeComponent.HEIGHT))
                .show(AlertComponent.Variant.INFO, "Invite sent to Steve").draw(d, theme, -1, -1, 0F);
        d.save(out);
    }

    private static void dialog(BenchDraw.McFont font, Theme theme, File out) {
        WindowBench.Panel panel = new WindowBench.Panel(theme, 0, 0, 260, 150, null) {
            {
                DialogComponent ask = add(new DialogComponent(bounds())
                        .title("Room password")
                        .message("This room is locked.")
                        .input("Password", text -> text.equals("cobble") ? null : "Wrong password")
                        .action("Cancel", ButtonComponent.Role.SECONDARY, null)
                        .action("Join", ButtonComponent.Role.PRIMARY, null)
                        .cancelAction(0).defaultAction(1));
                ask.inputField().masked(true).setText("stone");
                ask.open(this);
                ask.inputError("Wrong password");
            }
        };
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 260, 150);
        d.backdrop();
        now += 1000;
        panel.draw(d, -1, -1, 0F);
        d.save(out);
    }

    private static void title(BenchDraw.McFont font, Theme theme, File out) {
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 260, 70);
        d.backdrop();
        theme.frame().panel(d, theme.palette(), 0, 0, 260, 70);
        new EditableLabelComponent(new Box("idle", 8, 8, 160, 16), "Alpha room", name -> null)
                .draw(d, theme, 20, 14, 0F);
        EditableLabelComponent edit = new EditableLabelComponent(new Box("edit", 8, 32, 160, 16), "Alpha room",
                name -> name.isBlank() ? "A room needs a name" : null);
        edit.mouseClicked(20, 38, 0);
        edit.focused(true);
        edit.keyPressed(InputKey.DELETE, false);
        edit.keyPressed(InputKey.ENTER, false);
        edit.draw(d, theme, -1, -1, 0F);
        d.save(out);
    }

    private static void window(BenchDraw.McFont font, Theme theme, File out) {
        WindowComponent.layouts(dev.dryaides.minuit.widget.LayoutStore.memory());
        PanelComponent page = new WindowBench.Panel(theme, 0, 0, 220, 60, null);
        WindowComponent win = new WindowComponent("bench:inline", page, new Box("w", 10, 10, 0, 0)).title("Rooms");
        win.tabs(List.of("Rooms", "Room", "Maps"), 1, i -> page);
        win.tabTrailingRow(new ButtonComponent(new Box("help", 0, 0, 16, 16), "?", () -> { }).tooltip("How to play"),
                new ButtonComponent(new Box("star", 0, 0, 16, 16), "*", () -> { }).tooltip("Supporter"));
        win.banner(AlertComponent.Variant.INFO, "You are in room Alpha",
                new ButtonComponent(new Box("open", 0, 0, 0, 0), "Open", () -> { }),
                new ButtonComponent(new Box("leave", 0, 0, 0, 0), "Leave", () -> { }).role(ButtonComponent.Role.DESTRUCTIVE));
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 260, 160);
        d.backdrop();
        win.draw(d, theme, -1, -1, 0F);
        d.save(out);
    }

    private static void toast(BenchDraw.McFont font, Theme theme, File out) {
        List<ToastSpec> specs = List.of(
                ToastSpec.of("Saved", ""),
                ToastSpec.of("Invitation", "Steve invites you"),
                ToastSpec.of("Invitation", "Steve invites you to Alpha").keyHint("{J} Accept  {K} Decline"),
                ToastSpec.of("Round starting", "").keyHint("{R} Ready"),
                ToastSpec.of("Trade offer", "Alex offers twelve emeralds and a saddle for your enchanted diamond pickaxe")
                        .keyHint("{Y} Open"),
                ToastSpec.reward("Quest done", IconArt.item("minecraft:emerald"), 1250, "E").keyHint("{G} Claim"),
                ToastSpec.of("Party", "Alex joined").width(120).keyHint("{P} Party"));
        BenchDraw.MockDraw probe = new BenchDraw.MockDraw(font, 1, 1);
        int h = 4;
        for (ToastSpec spec : specs) {
            h += ToastArt.height(probe, spec, true) + 4;
        }
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 180, h);
        d.backdrop();
        int y = 4;
        for (ToastSpec spec : specs) {
            ToastArt.draw(d, theme, spec, 10, y, 2000);
            y += ToastArt.height(d, spec, true) + 4;
        }
        d.save(out);
    }

    private static void countdown(BenchDraw.McFont font, Theme theme, File out) {
        VanillaHud hud = new VanillaHud();
        hud.guiWidth(240);
        hud.guiHeight(80);
        HudLayer.main().themes(id -> theme);
        HudCountdown wait = HudLayer.main().add(new HudCountdown("bench", "wait", HudAnchor.CENTER).label("Starts in"));
        wait.remaining(-1);
        wait.text("Waiting for players");
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, 240, 80);
        d.backdrop();
        HudLayer.main().render(d, hud, 0F);
        d.save(out);
        HudLayer.main().remove("bench", "wait");
    }
}
