package dev.dryaides.minuit.internal.formui;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.widget.CartComponent;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.form.Form;
import dev.dryaides.minuit.form.FormServer;
import dev.dryaides.minuit.form.FormSession;
import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Role;
import dev.dryaides.minuit.form.Shop;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;
import dev.dryaides.minuit.wire.InputMessage;
import dev.dryaides.minuit.wire.ScreenMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The in-game shop of the forms test mod, client panel wired to a real {@link FormServer} and {@link Shop}: three
 * cards, a cart, a sell button, on a 1600 by 900 window at GUI scale 2, so the body scrolls as it did in game.
 */
class FormPanelShopTest {

    private final List<byte[]> toClient = new ArrayList<>();
    private final FormServer<String> server = new FormServer<String>((p, b) -> this.toClient.add(b), () -> 5_000);
    private final long[] coins = {100};
    private FormPanel panel;
    private int delivered;

    @AfterEach
    void realClock() {
        HostState.clock(System::currentTimeMillis);
    }

    /** Four presses on the emerald card: one cart line of four at the 30 sale price, 120 in all. */
    @Test
    void fourAddsOfOneProductShowFourInTheCart() throws Exception {
        FormSession s = open();
        for (int i = 0; i < 4; i++) {
            this.server.receive("p", new InputMessage.Press(s.id(), 10 + i, "emerald").encode());
            deliver();
        }

        CartComponent cart = (CartComponent) this.panel.widget("cart");
        assertEquals(4, cart.cart().lines().get(0).quantity());
        assertEquals(120, cart.cart().total());
    }

    /** One bread, the body scrolled to the bottom, a click on Buy then Enter on the dialog: the till takes 12. */
    @Test
    void buyAfterScrollingOpensTheDialogAndItsConfirmReachesTheTill() throws Exception {
        open();
        // Through the panel, as in game: its presses carry the session's seq, which the server takes only counting up.
        List<BaseComponent> card = this.panel.widget("bread").stops();
        BaseComponent add = card.get(card.size() - 1);
        this.panel.mouseClicked(add.x() + add.w() / 2.0, add.y() + add.h() / 2.0, 0);
        this.panel.mouseReleased(add.x() + add.w() / 2.0, add.y() + add.h() / 2.0, 0);
        deliver();
        for (int i = 0; i < 20; i++) {
            this.panel.mouseScrolled(400, 100, -1);
        }

        CartComponent cart = (CartComponent) this.panel.widget("cart");
        for (BaseComponent stop : cart.stops()) {
            // Every control of the cart, the quantity stepper of the line included, sits inside the cart it belongs to.
            assertTrue(stop.y() >= cart.y() && stop.y() + stop.h() <= cart.y() + cart.h(), "stop at y " + stop.y());
        }
        BaseComponent buy = cart.checkoutButton();
        this.panel.mouseClicked(buy.x() + buy.w() / 2.0, buy.y() + buy.h() / 2.0, 0);
        this.panel.mouseReleased(buy.x() + buy.w() / 2.0, buy.y() + buy.h() / 2.0, 0);
        assertNotNull(this.panel.overlay(), "the checkout dialog");
        this.panel.keyPressed(InputKey.ENTER, false);
        deliver();

        assertEquals(88, this.coins[0]);
    }

    private FormSession open() throws Exception {
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(
                Path.of("src/main/resources/assets/minuit/minuit"), "minuit"), s -> { }));
        HostState.clock(() -> 1_000L);
        Map<String, Shop.Offer> offers = new LinkedHashMap<>();
        offers.put("bread", new Shop.Offer("bread", Text.lit("Bread"), new Image.Item("minecraft:bread"), 12, -1, 5));
        offers.put("apple", new Shop.Offer("apple", Text.lit("Apple"), new Image.Item("minecraft:apple"), 5, -1, 20));
        offers.put("emerald", new Shop.Offer("emerald", Text.lit("Emerald"), new Image.Item("minecraft:emerald"),
                40, 30, -1));
        Shop shop = new Shop(offers::get, new Shop.Till() {
            @Override
            public long balance(FormSession session) {
                return FormPanelShopTest.this.coins[0];
            }

            @Override
            public Shop.Payment pay(FormSession session, List<Shop.Line> lines, long total) {
                FormPanelShopTest.this.coins[0] -= total;
                return Shop.Payment.DONE;
            }
        }, "coins", "cart", null);
        Form form = Form.custom("test:shop").title(Text.lit("Shop"))
                .balance("coins", Text.lit("Coins"), this.coins[0], null)
                .product("bread", Text.lit("Bread"), new Image.Item("minecraft:bread"), 12).stock(5)
                .product("apple", Text.lit("Apple"), new Image.Item("minecraft:apple"), 5).stock(20)
                .product("emerald", Text.lit("Emerald"), new Image.Item("minecraft:emerald"), 40).sale(30)
                .cart("cart", Text.lit("Buy"), lines -> { })
                .button("sell_bread", Text.lit("Sell 1 bread (6)"), Role.SECONDARY)
                .text("status", Text.lit(""))
                .build();
        FormSession s = this.server.open("p", form, shop);
        ScreenMessage.Open opened = (ScreenMessage.Open) ScreenMessage.decode(this.toClient.get(0));
        this.delivered = 1;
        this.panel = FormPanel.of(Themes.SLATE, (key, a) -> key, t -> 6 * t.length(), 800, 450, opened,
                in -> this.server.receive("p", in.encode()));
        return s;
    }

    private void deliver() {
        while (this.delivered < this.toClient.size()) {
            if (ScreenMessage.decode(this.toClient.get(this.delivered++)) instanceof ScreenMessage.Patch patch) {
                this.panel.apply(patch);
            }
        }
    }
}
