package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.ButtonComponent;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.Palette.Role;
import dev.dryaides.minuit.Span;
import dev.dryaides.minuit.Tip;

/** The rich tooltip card: a set-bonus reference rebuilt, then smaller cards. */
public final class TooltipCardDemo implements Demo {
    private static final int RED = 0xFF5545;
    private static final int ORANGE = 0xFFA030;
    private static final int TEAL = 0x40E0D0;
    private static final int PINK = 0xFF4FA0;

    private static ItemView item(String id) {
        return ItemView.of("minecraft:" + id);
    }

    private static Span value(String text, int rgb) {
        return Span.rgb(text, rgb);
    }

    private static Span soft(String text) {
        return Span.of(text, Role.TEXT_SOFT);
    }

    /** Anchor button under a hovering pointer, so the scene shows the card the way a screen would. */
    private static void show(Scene s, Tip tip) {
        s.add(new ButtonComponent(new Box("a", 8, 8, 40, 16), "Hover", () -> { }).tooltip(tip));
        s.move(14, 14);
        s.keepHeight();
        s.settle(1500);
    }

    static Tip setBonus() {
        return Tip.card()
            .decor(Role.GOOD, Tip.Decor.BORDER)
            .center()
            .line(Span.of("Honeyguard Hood", Role.ACCENT).bold())
            .rule(Tip.RuleStyle.ORNAMENT)
            .line(Span.chip("UNCOMMON", Role.GOOD), Span.of(" Light Helmet", Role.TEXT_SOFT))
            .gap(4)
            .line(value("-13 POWER", RED))
            .left()
            .gap(2)
            .line(item("golden_apple"), value("+57", RED), soft(" Max Health"))
            .line(item("golden_chestplate"), value("+4", ORANGE), soft(" Armor"))
            .line(item("sugar"), value("+1.4%", TEAL), soft(" Move Speed"))
            .rule()
            .line(item("redstone"), value("+12%", PINK), soft(" Crit Damage"))
            .rule()
            .row(Span.of("HONEYGUARD SET 2/4", Role.ACCENT),
                Span.icon(item("golden_helmet")), Span.icon(item("iron_chestplate")),
                Span.icon(item("iron_leggings")).dim(), Span.icon(item("iron_boots")).dim())
            .line(Span.chip("2", Role.GOOD), Span.of(" +10% Max Health", Role.TEXT))
            .line(Span.chip("4", Role.TEXT_FAINT).dim(),
                Span.of(" +20% Max Health, Kills heal 2.1% of your health", Role.TEXT).dim())
            .gap(2)
            .hint("{Shift} for more details", Role.TEXT_SOFT)
            .hint("{Alt} to compare", Role.TEXT_SOFT)
            .rule()
            .hint("{mouse:right} Into the goblin's sack", Role.ACCENT)
            .build();
    }

    @Override
    public void states(Stage stage) {
        stage.state("set bonus card (owner reference)", 230, 200, s -> show(s, setBonus()));
        stage.state("rule styles", 230, 120, s -> show(s, Tip.card()
            .line(Span.of("Plain", Role.TEXT_SOFT))
            .rule()
            .line(Span.of("Dashed", Role.TEXT_SOFT))
            .rule(Tip.RuleStyle.DASHED)
            .rule("Set bonus")
            .rule(Tip.RuleStyle.DASHED, "Locked")
            .line(Span.of("Ornament", Role.TEXT_SOFT))
            .rule(Tip.RuleStyle.ORNAMENT)
            .line(Span.of("End", Role.TEXT_SOFT))
            .build()));
        stage.state("decor: border and header band", 230, 110, s -> show(s, Tip.card()
            .decor(Role.GOOD, Tip.Decor.BORDER, Tip.Decor.BAND)
            .icon(item("golden_helmet"))
            .title("Honeyguard Hood")
            .badge("UNCOMMON", Role.GOOD)
            .row(soft("Armor"), value("+4", ORANGE))
            .row(soft("Max Health"), value("+57", RED))
            .build()));
        stage.state("decor: glow and corners, rarity colour", 230, 110, s -> show(s, Tip.card()
            .decor(0xFF55FF, Tip.Decor.GLOW, Tip.Decor.CORNERS, Tip.Decor.BAND)
            .center()
            .line(Span.rgb("Wand of Ages", 0xFF55FF).bold())
            .rule(Tip.RuleStyle.ORNAMENT)
            .line(soft("Epic"))
            .left()
            .line(item("blaze_powder"), value("+30%", ORANGE), soft(" Spell Power"))
            .build()));
        stage.state("item with value rows", 230, 110, s -> show(s, Tip.card()
            .icon(item("iron_sword"))
            .title("Iron Sword")
            .badge("COMMON")
            .row(soft("Attack Damage"), value("6.0", ORANGE))
            .row(soft("Attack Speed"), value("1.6", TEAL))
            .row(soft("Durability"), Span.of("250 / 250", Role.TEXT))
            .build()));
        stage.state("key hint row", 230, 80, s -> show(s, Tip.card()
            .line(Span.of("Honey Block", Role.TEXT).bold())
            .hint("{Shift} details  {Ctrl+mouse:left} pick", Role.TEXT_SOFT)
            .hint("{mouse:right} Sell", Role.ACCENT)
            .build()));
        stage.state("tip text no lone word", 230, 80, s -> show(s, Tip.card()
            .width(147)
            .line("Supporters get 5 a day and 30 a month instead of 2 and 5.")
            .build()));
        stage.state("title longer than the card", 230, 110, s -> show(s, Tip.card()
            .title("Enchanted Netherite Pickaxe of the Endless Deep Mines")
            .line(Span.of("Mines faster.", Role.TEXT_SOFT))
            .build()));
        stage.state("long text under an icon", 230, 110, s -> show(s, Tip.card()
            .line(item("honey_bottle"), Span.of("Drinking this restores a little health and cures poison, but the "
                + "bottle shatters when you use it a second time.", Role.TEXT_SOFT))
            .line(Span.chip("4", Role.GOOD), Span.of(" Kills heal 2.1% of your health, up to 20% over a minute", Role.TEXT))
            .build()));
    }
}
