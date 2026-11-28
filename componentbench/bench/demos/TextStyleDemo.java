package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.AlertComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.RichTextComponent;
import dev.dryaides.minuit.widget.TextStyle;

/** The shared text style: the last-line rule, alignment, justify, spacing, indents and the line limit, all at one width. */
public final class TextStyleDemo implements Demo {
    private static final int W = 160;
    private static final int SW = W + 16;
    /** Four lines at 160 px in the game font, the greedy wrap leaving "baker." alone on the last. */
    private static final String RIVER = "The river bends twice before the village, where the old mill still turns at night and the baker.";
    private static final String TWO = "Your pickaxe is about to break. Repair!";
    private static final String LONG_WORD = "Found deep under the mountain: Supercalifragilisticexpi";
    private static final String LOOSE = "Loot: Supercalifragilistic Extraordinarilylongword and the rest of the haul.";
    private static final String LINKED = "The river bends twice before the village, where the [old mill](https://example.org/mill) "
            + "still turns at night and the baker.";
    /** A link and an underlined span, each holding a space, on lines justify widens. */
    private static final String SPANNING = "The river bends [twice before the](https://example.org/mill) village, where "
            + "the &nold mill still&r turns at night and the baker sings.";
    private static final String PARAGRAPHS = "The river bends twice before the village.\nThe old mill still turns at night.";

    private static final int SH = 64;

    private static void text(Scene s, String text, TextStyle style) {
        s.add(new RichTextComponent(new Box("t", 8, 8, W, SH - 16), text).style(style));
    }

    @Override
    public void states(Stage stage) {
        TextStyle d = TextStyle.DEFAULT;
        TextStyle justify = d.withAlign(TextStyle.Align.JUSTIFY);
        state(stage, "last line pulled down", RIVER, d);
        state(stage, "last line rule off", RIVER, d.withMinLastWords(1));
        state(stage, "two lines short text", TWO, d);
        state(stage, "long word last line", LONG_WORD, d);
        state(stage, "align centre", RIVER, d.withAlign(TextStyle.Align.CENTER));
        state(stage, "align right", RIVER, d.withAlign(TextStyle.Align.RIGHT));
        state(stage, "justify last line left", RIVER, justify);
        state(stage, "justify loose line stays left", LOOSE, justify);
        state(stage, "line and paragraph spacing", PARAGRAPHS, d.withLineSpacing(2).withParagraphSpacing(6));
        state(stage, "first line indent", RIVER, d.withFirstIndent(12));
        state(stage, "max lines with ellipsis", RIVER, d.withMaxLines(2));
        state(stage, "link after justify", LINKED, justify);
        state(stage, "justify underline across gaps", SPANNING, justify);
        state(stage, "long word cut with dots", LONG_WORD, d.withBreakLongWords(false));
        stage.state("alert message justified", SW, 72, s -> s.add(new AlertComponent(new Box("a", 8, 8, W, 0),
                AlertComponent.Variant.INFO, "Mill", RIVER).textStyle(justify).fit()));
    }

    private static void state(Stage stage, String name, String text, TextStyle style) {
        stage.state(name, SW, SH, s -> text(s, text, style));
    }
}
