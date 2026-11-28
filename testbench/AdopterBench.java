import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;

import java.io.File;
import java.lang.reflect.Method;

/**
 * Draws an adopter mod's panel to a PNG with no game running, in Minecraft's own font, so a layout can be checked
 * (text that fits, boxes that overlap) before starting a client. The adopter writes one class with
 * {@code public static BaseComponent bench(Theme theme, int width, int height)} that builds the panel from its core
 * code, puts its classes on the classpath with minuit's core and the Minecraft jar, and runs:
 *
 * <pre>
 *   java -cp "build/testbench;core classes;my mod classes;minecraft.jar" AdopterBench my.mod.MyPanelBench out.png 427 240 slate dark
 * </pre>
 *
 * The last two words are a theme family and a variant (light or dark), {@code slate dark} when left out. The run
 * prints every string the panel drew, one per line, with its position.
 */
public final class AdopterBench {

    private AdopterBench() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("usage: AdopterBench <class with static bench(Theme, int, int)> <out.png> [w h] [family variant]");
            return;
        }
        int w = args.length > 3 ? Integer.parseInt(args[2]) : 427;
        int h = args.length > 3 ? Integer.parseInt(args[3]) : 240;
        String family = args.length > 4 ? args[4] : "slate";
        ThemeChoice.Variant variant = args.length > 5 && args[5].equalsIgnoreCase("light")
                ? ThemeChoice.Variant.LIGHT : ThemeChoice.Variant.DARK;
        Theme theme = Themes.resolve(Themes.SLATE, new ThemeChoice(family, "default", variant));
        Method bench = Class.forName(args[0]).getMethod("bench", Theme.class, int.class, int.class);
        BaseComponent panel = (BaseComponent) bench.invoke(null, theme, w, h);
        BenchMock.MockDraw d = new BenchMock.MockDraw(new BenchMock.McFont(), w, h);
        d.backdrop();
        panel.draw(d, theme, -1, -1, 0F);
        File out = new File(args[1]);
        if (out.getAbsoluteFile().getParentFile() != null) {
            out.getAbsoluteFile().getParentFile().mkdirs();
        }
        d.save(out);
        for (BenchMock.Drawn text : d.texts) {
            System.out.println(text);
        }
        System.out.println("wrote " + out.getAbsolutePath());
    }
}
