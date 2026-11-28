package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.HeldItemCard;
import dev.dryaides.minuit.widget.ItemLookup;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette.Role;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.widget.TipCardComponent;

import java.util.ArrayList;
import java.util.List;

/** The held item's card over the hotbar, as the game's lines of real items turn into it. */
public final class HeldItemCardDemo implements Demo {

    private static final int GREY = 0xAAAAAA;
    private static final int BLUE = 0x5555FF;

    private static List<Span> line(String text, int rgb) {
        return List.of(Span.rgb(text, rgb));
    }

    private static List<Span> italic(String text, int rgb) {
        return List.of(new Span(text, null, rgb, RichText.ITALIC, null, null));
    }

    private static Tip sword() {
        List<List<Span>> game = new ArrayList<>();
        game.add(line("Iron Sword", 0xFFFFFF));
        game.add(line("", GREY));
        game.add(line("When in Main Hand:", GREY));
        game.add(line(" 6 Attack Damage", 0x00AA00));
        game.add(line(" 1.6 Attack Speed", 0x00AA00));
        return HeldItemCard.fromLines(game, "minecraft:iron_sword");
    }

    private static Tip leggings() {
        List<List<Span>> game = new ArrayList<>();
        game.add(line("Diamond Leggings", 0xFFFFFF));
        game.add(line("", GREY));
        game.add(line("When on Legs:", GREY));
        game.add(line("+6 Armor", BLUE));
        game.add(line("+2 Armor Toughness", BLUE));
        game.add(line("", GREY));
        game.add(line("Durability: 495 / 495", 0xFFFFFF));
        game.add(line("minecraft:diamond_leggings", 0x555555));
        return HeldItemCard.fromLines(game, "minecraft:diamond_leggings");
    }

    private static Tip lore() {
        List<List<Span>> game = new ArrayList<>();
        game.add(line("Netherite Pickaxe", 0x55FFFF));
        game.add(line("Efficiency V", GREY));
        game.add(line("Unbreaking III", GREY));
        game.add(italic("Dug the first tunnel under the spawn.", 0xAA00AA));
        game.add(italic("Passed down through three seasons.", 0xAA00AA));
        game.add(italic("Never repaired, never lost.", 0xAA00AA));
        game.add(line("", GREY));
        game.add(line("When in Main Hand:", GREY));
        game.add(line(" 6 Attack Damage", 0x00AA00));
        game.add(line(" 1.2 Attack Speed", 0x00AA00));
        return HeldItemCard.fromLines(game, "minecraft:netherite_pickaxe");
    }

    private static Tip declared() {
        return HeldItemCard.compact(Tip.card().title("Copper Leggings").badge("Common", Role.TEXT_SOFT)
                .line(Span.of("When on Legs:", Role.TEXT_SOFT))
                .line(Span.of("+3 Armor", Role.ACCENT))
                .line(Span.of("Durability: ", Role.TEXT), Span.of("165 / 165", Role.GOOD))
                .held().line(Span.of("Crafted from four copper ingots and three more.", Role.TEXT_SOFT))
                .build());
    }

    private static List<List<Span>> pickaxe() {
        List<List<Span>> game = new ArrayList<>();
        game.add(line("Iron Pickaxe", 0xFFFFFF));
        game.add(line("Efficiency II", GREY));
        game.add(line("", GREY));
        game.add(line("When in Main Hand:", GREY));
        game.add(line(" 4 Attack Damage", 0x00AA00));
        game.add(line(" 1.2 Attack Speed", 0x00AA00));
        return game;
    }

    /** A worn pickaxe the game lists no durability for: the card adds it, and a mod's appended line. */
    private static Tip worn() {
        Tip appended = Tip.card().line(Span.of("Ore found: 212", Role.ACCENT)).build();
        return HeldItemCard.card(null, pickaxe(), ItemView.of("minecraft:iron_pickaxe"), new ItemLookup.Wear(200, 250),
            List.of(appended));
    }

    /** The same pickaxe with its icon beside the name, as an author who asks for it. */
    private static Tip withIcon() {
        HeldItemCard.showIcon(true);
        try {
            return HeldItemCard.card(null, pickaxe(), ItemView.of("minecraft:iron_pickaxe"), new ItemLookup.Wear(40, 250),
                List.of());
        } finally {
            HeldItemCard.showIcon(false);
        }
    }

    private static void card(Scene s, Tip tip) {
        s.add(new TipCardComponent(new Box("card", 8, 8, 0, 0), tip).padding(ItemTipLook.PAD));
    }

    @Override
    public void states(Stage stage) {
        stage.state("held item card, sword", 190, 70, s -> card(s, sword()));
        stage.state("armour with attributes and durability", 190, 90, s -> card(s, leggings()));
        stage.state("long lore cut", 190, 100, s -> card(s, lore()));
        stage.state("a mod's declared tip", 190, 90, s -> card(s, declared()));
        stage.state("worn pickaxe, durability and an appended line", 190, 100, s -> card(s, worn()));
        stage.state("icon beside the name", 190, 90, s -> card(s, withIcon()));
    }
}
