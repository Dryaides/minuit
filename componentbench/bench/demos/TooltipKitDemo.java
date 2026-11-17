package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Currency;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Icon;
import dev.dryaides.minuit.Palette.Role;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Span;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.Tip;
import dev.dryaides.minuit.TipCardComponent;
import dev.dryaides.minuit.TipLayout;
import dev.dryaides.minuit.TipStat;
import dev.dryaides.minuit.Rarity;
import dev.dryaides.minuit.TipFrame;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.TipRuns;

/**
 * The tooltip kit, lots 1 to 5: stat lines, pass or fail marks, value lines, level pills and tags, the header with
 * a framed picture, a badge or a title bar, the short and long forms, after the
 * the tooltip_rpg_stats_* and tooltip_badges_* references. Stats with no icon in {@link Icon} yet (health,
 * defense, attack, ranged, mana, water, energy) draw without one.
 */
public final class TooltipKitDemo implements Demo {
    private static final Currency GOLD = Currency.of("gold", null);
    private static final Currency SILVER = Currency.of("silver", null);
    private static final Currency COPPER = Currency.of("copper", null);

    /** The game's own box drawn by minuit, whatever the bench family. */
    private static final class GameBox extends TipCardComponent {
        GameBox(Box box, Tip tip) {
            super(box, tip);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            super.render(d, null, mx, my, hovered);
        }
    }

    /** A tip drawn with reduced motion on, in the game's box when {@code game}. */
    private static final class Reduced extends TipCardComponent {
        private final boolean game;

        Reduced(Box box, Tip tip, boolean game) {
            super(box, tip);
            this.game = game;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            HostState.reducedMotion(true);
            try {
                super.render(d, game ? null : theme, mx, my, hovered);
            } finally {
                HostState.reducedMotion(false);
            }
        }
    }

    /** The parts as the game's tooltip pipeline draws them on an item: on the game's face, text shadowed. */
    private static class GamePipeline extends TipCardComponent {
        GamePipeline(Box box, Tip tip) {
            super(box, tip);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            TipLayout l = TipLayout.of(d, tip(), null);
            w = l.partsWidth() + 8;
            h = l.partsHeight() + 8;
            d.fill(x, y, x + w, y + h, 0xF0100010);
            l.drawParts(d, x + 4, y + 4);
        }
    }

    /** The first run a port hands the game's pipeline for a tip with an item part, drawn as {@link GamePipeline}. */
    private static final class FirstRun extends GamePipeline {
        FirstRun(Box box, Tip tip) {
            super(box, TipRuns.split(tip).get(0).own());
        }
    }

    static Tip withItem() {
        return Tip.card().iconFramed(Icon.FLAME.glyph16()).title("Ember Blade").subtitle("Sword")
                .titleInk(Role.BAD).titleChip(Span.chip("RARE", Role.LINK)).badge("NEW").badgeFill(Role.GOOD)
                .frame(TipFrame.rarity(Rarity.RARE))
                .line(Span.of("Forged in the Nether", Role.TEXT_SOFT))
                .item(ItemView.of("minecraft:iron_sword"))
                .build();
    }

    static Tip stats() {
        return Tip.card().title("Ember Blade")
                .line("§7When in Main Hand:")
                .stat(TipStat.of("Attack", "+7"))
                .stat(TipStat.of("Fire damage", "+3").icon(Icon.FLAME.glyph16()))
                .stat(TipStat.of("Speed", "-20").icon(Icon.ARROW_UP.glyph16()))
                .stat(TipStat.of("Accuracy", "+5").iconAfter(Icon.TARGET.glyph16()))
                .gap(4)
                .stat(TipStat.of("Health", "+3").valueFirst())
                .stat(TipStat.of("Damage", "3-5"))
                .stat(TipStat.of("Durability", "120").icon(Icon.WRENCH.glyph16(), Role.TEXT_SOFT))
                .build();
    }

    static Tip requirements() {
        return Tip.card().title("Requires")
                .stat(TipStat.of("Class", "Warrior").plain().mark(true))
                .stat(TipStat.of("Level", "20").plain().mark(false))
                .line(Span.of("Quest done ", Role.TEXT_SOFT), Span.mark(true))
                .build();
    }

    static Tip value() {
        return Tip.card().title("Old Pouch")
                .money("Value:", Span.amount(GOLD, 3).tint(Role.WARN), Span.amount(SILVER, 12).tint(Role.TEXT_SOFT),
                        Span.amount(COPPER, 40).tint(Role.ACCENT))
                .money("Sells for", GOLD, 1250)
                .build();
    }

    static Tip levels() {
        return Tip.card().title("Enchantments")
                .line(Span.of("Sharpness ", Palette.Role.TEXT), Span.level("I", 1, 5))
                .line(Span.of("Smite ", Palette.Role.TEXT), Span.level("III", 3, 5))
                .line(Span.of("Looting ", Palette.Role.TEXT), Span.level("V", 5, 5))
                .line(Span.of("Mending ", Palette.Role.TEXT), Span.chip("MAX", 0x8B0000))
                .build();
    }

    static Tip tags(int width) {
        return Tip.card().title("Ember Blade").width(width)
                .line(Span.bracketed("Legendary", 0xFFAA00), Span.of(" Sword", Role.TEXT_SOFT))
                .tags(Span.chip("Legendary", 0xFFD700), Span.chip("Sword", Role.LINK), Span.chip("Fire", Role.BAD),
                        Span.chip("Two hands", Role.SECTION))
                .build();
    }

    static Tip picture() {
        return Tip.card().iconFramed(Icon.FLAME.glyph16()).title("Ember Blade").subtitle("Sword")
                .line(Span.of("Forged in the Nether", Role.TEXT_SOFT))
                .build();
    }

    static Tip badged() {
        return Tip.card().iconFramed(Icon.TARGET.glyph16()).title("Smithing Template").badge("TRIM")
                .badgeFill(0x8B0000)
                .line(Span.of("Dune Armor Trim", Role.TEXT_SOFT))
                .build();
    }

    static Tip bar(String name, int rgb) {
        return Tip.card().title(name + " Sword").decor(rgb, Tip.Decor.BAR, Tip.Decor.BORDER)
                .line(Span.bracketed(name, rgb), Span.of(" item description", Role.TEXT_SOFT))
                .build();
    }

    static Tip expanding() {
        return Tip.card().title("Ember Blade")
                .stat(TipStat.of("Attack", "+7"))
                .held()
                .line(Span.of("Sets the target on fire for 4 seconds.", Role.TEXT_SOFT))
                .always()
                .stat(TipStat.of("Fire damage", "+3").icon(Icon.FLAME.glyph16()))
                .held()
                .line(Span.of("Doubled against frozen mobs.", Role.TEXT_SOFT))
                .build();
    }

    static Tip rare(Rarity r) {
        return Tip.card().title(r.name().charAt(0) + r.name().substring(1).toLowerCase() + " Ring")
                .frame(TipFrame.rarity(r))
                .line(Span.of("A band of old silver", Role.TEXT_SOFT))
                .build();
    }

    static Tip rareFixed(String name, int rgb) {
        return Tip.card().title(name + " Ring")
                .frame(TipFrame.of(rgb))
                .line(Span.of("A band of old silver", Role.TEXT_SOFT))
                .build();
    }

    static Tip marked(String letter) {
        return Tip.card().title("Relic Shard").frame(TipFrame.of(Role.WARN).looks(Tip.Decor.BORDER, Tip.Decor.CORNERS))
                .cornerMark(letter)
                .line(Span.of("Found in a desert well", Role.TEXT_SOFT))
                .build();
    }

    static Tip shining() {
        return Tip.card().title("Star Blade")
                .frame(TipFrame.of(0xFFAA00).named("relic").looks(Tip.Decor.BORDER).shine(true))
                .stat(TipStat.of("Attack", "+9"))
                .line(Span.of("Hums under the night sky", Role.TEXT_SOFT))
                .build();
    }

    static Tip chipped() {
        return Tip.card().title("Ember Blade").titleChip(Span.chip("RARE", Role.LINK))
                .line(Span.of("Forged in the Nether", Role.TEXT_SOFT))
                .build();
    }

    /** The shining tip in the game box and a family frame, {@code ms} after it first showed. */
    private static void shineAt(Stage stage, String name, int ms) {
        stage.state(name, 300, 60, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), shining()));
            s.add(new TipCardComponent(new Box("b", 154, 8, 0, 0), shining()));
            s.move(-100, -100);
            s.waitMs(ms);
            s.settle(0);
        });
    }

    @Override
    public void states(Stage stage) {
        stage.state("stat lines in the game box", 300, 120, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), stats()));
            s.add(new GamePipeline(new Box("b", 160, 8, 0, 0), stats()));
        });
        stage.state("stat lines in a family frame", 160, 120,
                s -> s.add(new TipCardComponent(new Box("a", 8, 8, 0, 0), stats())));
        stage.state("requirement lines with pass and fail", 300, 60, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), requirements()));
            s.add(new TipCardComponent(new Box("b", 150, 8, 0, 0), requirements()));
        });
        stage.state("value line with three coins", 360, 50, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), value()));
            s.add(new TipCardComponent(new Box("b", 184, 8, 0, 0), value()));
        });
        stage.state("level pills after lines", 260, 70, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), levels()));
            s.add(new TipCardComponent(new Box("b", 134, 8, 0, 0), levels()));
        });
        stage.state("rarity and kind tags on one row", 420, 50, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), tags(220)));
            s.add(new TipCardComponent(new Box("b", 214, 8, 0, 0), tags(220)));
        });
        stage.state("tags wrapping in a narrow tip", 230, 70, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), tags(90)));
            s.add(new TipCardComponent(new Box("b", 118, 8, 0, 0), tags(90)));
        });
        stage.state("header with picture", 300, 60, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), picture()));
            s.add(new TipCardComponent(new Box("b", 154, 8, 0, 0), picture()));
        });
        stage.state("header with badge", 360, 60, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), badged()));
            s.add(new TipCardComponent(new Box("b", 184, 8, 0, 0), badged()));
        });
        stage.state("coloured title bar", 400, 170, s -> {
            String[] names = {"Uncommon", "Rare", "Epic", "Legendary"};
            int[] colours = {0x55FF55, 0x5555FF, 0xAA00AA, 0xFFAA00};
            for (int i = 0; i < names.length; i++) {
                s.add(new GameBox(new Box("a" + i, 8, 8 + 40 * i, 0, 0), bar(names[i], colours[i])));
                s.add(new TipCardComponent(new Box("b" + i, 204, 8 + 40 * i, 0, 0), bar(names[i], colours[i])));
            }
        });
        stage.state("short form with the hint", 300, 70, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), expanding().form(false)));
            s.add(new TipCardComponent(new Box("b", 154, 8, 0, 0), expanding().form(false)));
        });
        stage.state("long form with the key held", 460, 90, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), expanding().form(true)));
            s.add(new TipCardComponent(new Box("b", 234, 8, 0, 0), expanding().form(true)));
        });
        stage.state("frame by rarity", 560, 90, s -> {
            Rarity[] rarities = {Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY};
            for (int i = 0; i < rarities.length; i++) {
                s.add(new GameBox(new Box("a" + i, 8 + 138 * i, 8, 0, 0), rare(rarities[i])));
                s.add(new TipCardComponent(new Box("b" + i, 8 + 138 * i, 48, 0, 0), rare(rarities[i])));
            }
        });
        stage.state("frame by rarity fixed hues", 700, 90, s -> {
            String[] names = {"Common", "Uncommon", "Rare", "Epic", "Legendary"};
            int[] hues = {0xAAAAAA, 0x55FF55, 0x6B8CFF, 0xC050FF, 0xFFAA00};
            for (int i = 0; i < names.length; i++) {
                s.add(new GameBox(new Box("a" + i, 8 + 138 * i, 8, 0, 0), rareFixed(names[i], hues[i])));
                s.add(new TipCardComponent(new Box("b" + i, 8 + 138 * i, 48, 0, 0), rareFixed(names[i], hues[i])));
            }
        });
        stage.state("corner marks", 320, 70, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), marked("R")));
            s.add(new TipCardComponent(new Box("b", 164, 8, 0, 0), marked("R")));
        });
        shineAt(stage, "shine entering the top edge", 96);
        shineAt(stage, "shine half way across", 256);
        shineAt(stage, "shine down the sides", 752);
        stage.state("shine with reduced motion", 300, 60, s -> {
            s.add(new Reduced(new Box("a", 8, 8, 0, 0), shining(), true));
            s.add(new Reduced(new Box("b", 154, 8, 0, 0), shining(), false));
            s.move(-100, -100);
            s.waitMs(256);
            s.settle(0);
        });
        stage.state("kit header through the game pipeline", 300, 60, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), TipRuns.withoutItems(withItem())));
            s.add(new FirstRun(new Box("b", 154, 8, 0, 0), withItem()));
        });
        stage.state("padded card with a frame", 340, 80, s -> {
            s.add(new TipCardComponent(new Box("a", 8, 8, 0, 0), marked("R")));
            s.add(new TipCardComponent(new Box("b", 172, 8, 0, 0), marked("R")).padding(8));
        });
        stage.state("title chip", 300, 50, s -> {
            s.add(new GameBox(new Box("a", 8, 8, 0, 0), chipped()));
            s.add(new TipCardComponent(new Box("b", 154, 8, 0, 0), chipped()));
        });
    }
}
