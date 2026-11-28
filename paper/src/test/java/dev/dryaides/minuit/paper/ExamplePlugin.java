package dev.dryaides.minuit.paper;

import dev.dryaides.minuit.footprint.FootprintGrid;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;
import dev.dryaides.minuit.form.Footprints;
import dev.dryaides.minuit.form.Form;
import dev.dryaides.minuit.form.FormHandler;
import dev.dryaides.minuit.form.FormSession;
import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Role;
import dev.dryaides.minuit.form.Shop;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.form.Value;
import dev.dryaides.minuit.wire.FootprintWire;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;

/**
 * How a plugin serves a form, not shipped: {@code /volume} opens a slider and a save button, {@code /footprints}
 * the Savaru grid (8 by 9, an axe and a pickaxe 1x2, a sword 2x3) whose moves the server checks. A minuit client
 * draws it with the player's theme, a vanilla client gets the same form as a dialog (the grid as a list of pieces).
 */
public final class ExamplePlugin extends JavaPlugin {

    private static final Form VOLUME = Form.custom("example:volume").title(Text.lit("Volume"))
            .slider("volume", Text.lit("Volume"), 0, 100, 5, 80)
            .text("status", Text.lit(""))
            .footer(r -> r.button("save", Text.lit("Save"), Role.PRIMARY))
            .build();

    private static final Map<String, Size> SIZES = Map.of("axe", new Size(1, 2), "pickaxe", new Size(1, 2),
            "sword", new Size(2, 3));
    private static final Map<String, String> ITEMS = Map.of("axe", "minecraft:iron_axe",
            "pickaxe", "minecraft:iron_pickaxe", "sword", "minecraft:iron_sword");

    private PaperForms forms;

    @Override
    public void onEnable() {
        this.forms = PaperForms.of(this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            return false;
        }
        if (command.getName().equals("footprints")) {
            Footprints f = savaru();
            if (args.length > 0 && args[0].equals("disabled")) {
                f.grid("bank", new FootprintGrid<>(4, 4, new FootprintRules<String>() {
                    @Override
                    public Size size(String item) {
                        return SIZES.get(item);
                    }
                }));
                FormSession s = this.forms.forms().open(player, Form.custom("example:stash").title(Text.lit("Stash"))
                        .footprints("stash", 8, 9, f.pieces("stash"))
                        .footprints("bank", 4, 4, f.pieces("bank")).build(), f);
                s.enabled("bank", false);
                return true;
            }
            this.forms.forms().open(player, Form.custom("example:stash").title(Text.lit("Stash"))
                    .footprints("stash", 8, 9, f.pieces("stash")).build(), f);
            return true;
        }
        if (command.getName().equals("shop")) {
            long[] coins = {100};
            Map<String, Shop.Offer> offers = Map.of(
                    "bread", new Shop.Offer("bread", Text.lit("Bread"), new Image.Item("minecraft:bread"), 12, -1, 3),
                    "apple", new Shop.Offer("apple", Text.lit("Apple"), new Image.Item("minecraft:apple"), 5, -1, 20));
            Shop shop = new Shop(offers::get, new Shop.Till() {
                @Override
                public long balance(FormSession session) {
                    return coins[0];
                }

                @Override
                public Shop.Payment pay(FormSession session, List<Shop.Line> lines, long total) {
                    coins[0] -= total;
                    return Shop.Payment.DONE;
                }
            }, "coins", "cart", null);
            this.forms.forms().open(player, Form.custom("example:shop").title(Text.lit("Shop"))
                    .balance("coins", Text.lit("Coins"), coins[0], null)
                    .product("bread", Text.lit("Bread"), new Image.Item("minecraft:bread"), 12).stock(3)
                    .product("apple", Text.lit("Apple"), new Image.Item("minecraft:apple"), 5).stock(20)
                    .cart("cart", Text.lit("Buy"), lines -> { })
                    .build(), shop);
            return true;
        }
        this.forms.forms().open(player, VOLUME, new FormHandler() {
            @Override
            public void pressed(FormSession session, String id) {
                if (session.value("volume") instanceof Value.Num(int volume)) {
                    session.text("status", Text.lit("Saved " + volume));
                }
            }
        });
        return true;
    }

    /** One grid a player: each open starts from the Savaru picture. */
    private static Footprints savaru() {
        Footprints f = new Footprints(id -> new FootprintWire.Piece(id, 0, 0, 1, 1, false,
                new Image.Item(ITEMS.get(id)), 1, 0, 0, Text.lit(id), List.of()), null);
        FootprintGrid<String> g = new FootprintGrid<>(8, 9, new FootprintRules<String>() {
            @Override
            public Size size(String item) {
                return SIZES.get(item);
            }
        });
        g.place("axe", 0, 0, false);
        g.place("pickaxe", 1, 0, false);
        g.place("sword", 2, 0, false);
        return f.grid("stash", g);
    }
}
