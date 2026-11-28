package dev.dryaides.minuit.testmod;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dryaides.minuit.footprint.FootprintGrid;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;
import dev.dryaides.minuit.form.CloseReason;
import dev.dryaides.minuit.form.Footprints;
import dev.dryaides.minuit.form.Form;
import dev.dryaides.minuit.form.FormHandler;
import dev.dryaides.minuit.form.FormSession;
import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Role;
import dev.dryaides.minuit.form.Shop;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.server.MinuitServer;
import dev.dryaides.minuit.wire.FootprintWire;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Not shipped: opens server-driven forms through {@link MinuitServer#forms()} only. {@code /minuit_test footprint}
 * is the Savaru grid (8 by 9, an axe and a pickaxe 1x2, a sword 2x3), {@code footprint disabled} adds a 4 by 4 bank
 * the player cannot touch, {@code shop} sells bread, apples and emeralds and buys bread back. Every answer the server
 * gives is logged with the {@code [minuit_test]} prefix, which scripted runs grep. The shop keeps each player's coins,
 * bread held and stock in memory across reopenings until the server stops, so a run can check them after a buy.
 */
@Mod("minuit_testforms")
public final class TestFormsMod {

    private static final Logger LOG = LoggerFactory.getLogger("minuit_test");

    private static final Map<String, Size> SIZES = Map.of("axe", new Size(1, 2), "pickaxe", new Size(1, 2),
            "sword", new Size(2, 3));
    private static final Map<String, String> ITEMS = Map.of("axe", "minecraft:iron_axe",
            "pickaxe", "minecraft:iron_pickaxe", "sword", "minecraft:iron_sword");
    private static final FootprintRules<String> RULES = new FootprintRules<>() {
        @Override
        public Size size(String item) {
            return SIZES.get(item);
        }
    };

    /** What the shop pays per bread the player sells back. */
    private static final long BREAD_BUYBACK = 6;

    /** One player's side of the shop, kept while the server runs. */
    private static final class Wallet {
        long coins = 100;
        int bread;
        final Map<String, Integer> stock = new LinkedHashMap<>(Map.of("bread", 5, "apple", 20));

        int stock(String id) {
            return stock.getOrDefault(id, -1);
        }

        String stockLine() {
            return stock.entrySet().stream().map(e -> e.getKey() + " " + e.getValue()).toList().toString();
        }
    }

    private static final Map<UUID, Wallet> WALLETS = new ConcurrentHashMap<>();

    public TestFormsMod() {
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class,
                event -> event.getDispatcher().register(command()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("minuit_test")
                .then(Commands.literal("footprint")
                        .executes(c -> footprint(c.getSource().getPlayerOrException(), false))
                        .then(Commands.literal("disabled")
                                .executes(c -> footprint(c.getSource().getPlayerOrException(), true))))
                .then(Commands.literal("shop").executes(c -> shop(c.getSource().getPlayerOrException())))
                .then(Commands.literal("check")
                        .then(Commands.literal("coins").then(Commands.argument("n", LongArgumentType.longArg())
                                .executes(c -> check(c.getSource().getPlayerOrException(), "coins",
                                        LongArgumentType.getLong(c, "n")))))
                        .then(Commands.literal("stock").then(Commands.argument("item", StringArgumentType.word())
                                .then(Commands.argument("n", LongArgumentType.longArg())
                                        .executes(c -> check(c.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(c, "item"),
                                                LongArgumentType.getLong(c, "n")))))));
    }

    /**
     * {@code /minuit_test check coins <n>} and {@code check stock <item> <n>}: 1 when the player's shop state holds
     * that value, else 0, for a script's {@code expect} (which stores the command's result).
     */
    private static int check(ServerPlayer player, String what, long want) {
        Wallet w = WALLETS.computeIfAbsent(player.getUUID(), u -> new Wallet());
        long has = what.equals("coins") ? w.coins : w.stock(what);
        LOG.info("[minuit_test] check {} {} want {} has {}", player.getScoreboardName(), what, want, has);
        return has == want ? 1 : 0;
    }

    private static int footprint(ServerPlayer player, boolean disabled) {
        Footprints grids = new Footprints(id -> new FootprintWire.Piece(id, 0, 0, 1, 1, false,
                new Image.Item(ITEMS.get(id)), 1, 0, 0, Text.lit(id), List.of()), null);
        FootprintGrid<String> stash = new FootprintGrid<>(8, 9, RULES);
        stash.place("axe", 0, 0, false);
        stash.place("pickaxe", 1, 0, false);
        stash.place("sword", 2, 0, false);
        grids.grid("stash", stash);
        Form.Builder form = Form.custom("minuit_test:stash").title(Text.lit("Stash"))
                .footprints("stash", 8, 9, grids.pieces("stash"));
        if (disabled) {
            grids.grid("bank", new FootprintGrid<>(4, 4, RULES));
            form.footprints("bank", 4, 4, grids.pieces("bank"));
        }
        FormHandler logged = new FormHandler() {
            @Override
            public void moved(FormSession session, String id, FootprintWire.Move move) {
                grids.moved(session, id, move);
                LOG.info("[minuit_test] footprint {} move {} on {} to {},{} turned {} -> stash {}", player.getScoreboardName(),
                        move.pieceId(), id, move.col(), move.row(), move.turned(), grids.pieces("stash").stream()
                                .map(p -> p.id() + "@" + p.col() + "," + p.row()).toList());
            }

            @Override
            public void closed(FormSession session, CloseReason why) {
                LOG.info("[minuit_test] footprint {} closed {}", player.getScoreboardName(), why);
            }
        };
        FormSession session = MinuitServer.forms().open(player, form.build(), logged);
        if (disabled) {
            session.enabled("bank", false);
        }
        LOG.info("[minuit_test] footprint {} opened disabled={} minuit={}", player.getScoreboardName(), disabled,
                MinuitServer.client(player).isPresent());
        return 1;
    }

    private static int shop(ServerPlayer player) {
        String name = player.getScoreboardName();
        Wallet w = WALLETS.computeIfAbsent(player.getUUID(), u -> new Wallet());
        Map<String, Shop.Offer> offers = new LinkedHashMap<>();
        offers.put("bread", new Shop.Offer("bread", Text.lit("Bread"), new Image.Item("minecraft:bread"), 12, -1,
                w.stock("bread")));
        offers.put("apple", new Shop.Offer("apple", Text.lit("Apple"), new Image.Item("minecraft:apple"), 5, -1,
                w.stock("apple")));
        offers.put("emerald", new Shop.Offer("emerald", Text.lit("Emerald"), new Image.Item("minecraft:emerald"),
                40, 30, -1));
        FormHandler sell = new FormHandler() {
            @Override
            public void pressed(FormSession session, String id) {
                if (!id.equals("sell_bread")) {
                    return;
                }
                if (w.bread == 0) {
                    session.text("status", Text.lit("No bread to sell"));
                    LOG.info("[minuit_test] shop {} sell bread refused: none held, coins {}", name, w.coins);
                    return;
                }
                w.bread--;
                w.coins += BREAD_BUYBACK;
                session.amount("coins", w.coins);
                session.text("status", Text.lit("Sold 1 bread for " + BREAD_BUYBACK));
                LOG.info("[minuit_test] shop {} sold 1 bread for {}, coins {}, bread held {}", name, BREAD_BUYBACK,
                        w.coins, w.bread);
            }

            @Override
            public void closed(FormSession session, CloseReason why) {
                LOG.info("[minuit_test] shop {} closed {}", name, why);
            }
        };
        Shop shop = new Shop(offers::get, new Shop.Till() {
            @Override
            public long balance(FormSession session) {
                return w.coins;
            }

            @Override
            public Shop.Payment pay(FormSession session, List<Shop.Line> lines, long total) {
                w.coins -= total;
                for (Shop.Line line : lines) {
                    String id = line.offer().id();
                    if (id.equals("bread")) {
                        w.bread += line.quantity();
                    }
                    if (line.offer().limited()) {
                        w.stock.put(id, w.stock(id) - line.quantity());
                        Shop.Offer o = line.offer();
                        offers.put(id, new Shop.Offer(id, o.name(), o.image(), o.price(), o.salePrice(), w.stock(id)));
                    }
                }
                session.text("status", Text.lit("Bought for " + total));
                LOG.info("[minuit_test] shop {} bought {} for {}, coins {}, bread held {}, stock {}", name,
                        lines.stream().map(l -> l.quantity() + "x" + l.offer().id()).toList(), total, w.coins, w.bread,
                        w.stockLine());
                return Shop.Payment.DONE;
            }

            @Override
            public void refused(FormSession session, Shop.Result why) {
                LOG.info("[minuit_test] shop {} checkout refused {}, coins {}", name, why, w.coins);
            }
        }, "coins", "cart", sell);
        Form form = Form.custom("minuit_test:shop").title(Text.lit("Shop"))
                .balance("coins", Text.lit("Coins"), w.coins, null)
                .product("bread", Text.lit("Bread"), new Image.Item("minecraft:bread"), 12).stock(w.stock("bread"))
                .product("apple", Text.lit("Apple"), new Image.Item("minecraft:apple"), 5).stock(w.stock("apple"))
                .product("emerald", Text.lit("Emerald"), new Image.Item("minecraft:emerald"), 40).sale(30)
                .cart("cart", Text.lit("Buy"), lines -> { })
                .button("sell_bread", Text.lit("Sell 1 bread (" + BREAD_BUYBACK + ")"), Role.SECONDARY)
                .text("status", Text.lit(""))
                .build();
        MinuitServer.forms().open(player, form, shop);
        LOG.info("[minuit_test] shop {} opened, coins {}, bread held {}, stock {}, minuit={}", name, w.coins, w.bread,
                w.stockLine(), MinuitServer.client(player).isPresent());
        return 1;
    }
}
