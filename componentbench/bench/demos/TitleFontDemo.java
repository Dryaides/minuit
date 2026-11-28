package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.theme.Heading;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.TitleFont;

/** Each picture's theme with the built-in title font switched on through Theme.withTitleFont. */
public final class TitleFontDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("section titles and a primary button", 300, 150, s -> {
            ButtonComponent done = new ButtonComponent(new Box("done", 200, 120, 88, 20), "DONE", () -> { })
                    .role(ButtonComponent.Role.PRIMARY).titleLabel(true);
            ButtonComponent plain = new ButtonComponent(new Box("cancel", 108, 120, 88, 20), "Cancel", () -> { });
            s.paint((d, t) -> {
                Theme titled = t.withTitleFont();
                t.frame().header(d, t.palette(), 0, 0, 300, 22);
                Heading.TITLE.draw(d, titled, "SETTINGS", 8, 6);
                Heading.TITLE.draw(d, titled, "WHAT GETS OUTLINES", 8, 32);
                d.text("Items with an enchantment glow at their edges.", 8, 48, t.palette().textSoft());
                Heading.TITLE.draw(d, titled, "STYLE", 8, 70);
                d.text("Thickness, colour and how fast it pulses.", 8, 86, t.palette().textSoft());
                Heading.SECTION.draw(d, titled, "Body font, bold, for contrast", 8, 102);
                plain.draw(d, titled, -1, -1, 0F);
                done.draw(d, titled, -1, -1, 0F);
            });
        });
        stage.state("the alphabet, digits and accents", 300, 130, s -> s.paint((d, t) -> {
            TitleFont f = TitleFont.builtIn();
            int ink = t.palette().text();
            f.draw(d, "ABCDEFGHIJKLMNOPQRSTUVWXYZ", 8, 8, ink);
            f.draw(d, "abcdefghijklmnopqrstuvwxyz", 8, 24, ink);
            f.draw(d, "0123456789 !?&%:+-=()", 8, 40, ink);
            f.draw(d, "ÀÂÉÈÊËÎÏÔÙÛÜÇŒ ÄÖẞ ÑÁÍÓÚ", 8, 58, ink);
            f.draw(d, "àâéèêëîïôùûüçœ äöß ñáíóú", 8, 76, ink);
            f.draw(d, "ĄĘŁŃŚŹŻ ąęłńśźż", 8, 94, ink);
            d.text("Polish letters: not in the face, drawn with the body font.", 8, 112, t.palette().textSoft());
        }));
        stage.state("at GUI sizes 1x and 2x", 300, 70, s -> s.paint((d, t) -> {
            TitleFont f = TitleFont.builtIn();
            int ink = t.palette().text();
            f.draw(d, "STYLE", 8, 8, ink);
            f.draw(d, "STYLE", 8, 28, ink, 2 * f.capHeight());
            f.draw(d, "Style", 120, 28, ink, 2 * f.capHeight());
        }));
    }
}
