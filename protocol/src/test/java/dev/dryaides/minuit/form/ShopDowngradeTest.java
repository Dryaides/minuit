package dev.dryaides.minuit.form;

import dev.dryaides.minuit.wire.Fields;
import dev.dryaides.minuit.wire.InputMessage;
import dev.dryaides.minuit.wire.ScreenMessage;
import dev.dryaides.minuit.wire.WireNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A minuit 1.x client (form/1, no form.shop) gets a product card as text and a button; a current client gets it as sent. */
class ShopDowngradeTest {

    private final List<byte[]> sent = new ArrayList<>();
    private final FormServer<String> server = new FormServer<String>((p, b) -> this.sent.add(b), () -> 5_000)
            .shopFallback(p -> !p.equals("old"));
    private final List<String> presses = new ArrayList<>();

    private FormSession open(String player) {
        Form form = Form.custom("test:shop").title(Text.lit("Shop"))
                .product("bread", Text.lit("Bread"), new Image.Item("minecraft:bread"), 12)
                .build();
        return this.server.open(player, form, new FormHandler() {
            @Override
            public void pressed(FormSession s, String id) {
                ShopDowngradeTest.this.presses.add(id);
            }
        });
    }

    private WireNode root() {
        return ((ScreenMessage.Open) ScreenMessage.decode(this.sent.get(this.sent.size() - 1))).root();
    }

    private static WireNode find(WireNode node, String kind) {
        if (node.kind().equals(kind)) {
            return node;
        }
        for (WireNode child : node.children()) {
            WireNode found = find(child, kind);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Test
    void anOldClientGetsTheProductAsTextAndAButtonThatPressesIt() {
        FormSession s = open("old");
        WireNode root = root();

        assertNull(find(root, "product"));
        WireNode button = find(root, "button");
        assertEquals("bread", button.id());
        Text shown = Fields.readText(find(root, "text").field(Fields.LABEL).orElseThrow());
        this.server.receive("old", new InputMessage.Press(s.id(), 1, "bread").encode());
        assertEquals(List.of("bread"), this.presses);

        s.visible("bread", false);
        ScreenMessage.FieldSet hide = ((ScreenMessage.Patch) ScreenMessage.decode(this.sent.get(this.sent.size() - 1))).sets().get(0);
        assertEquals(find(root, "row").id(), hide.nodeId());
        assertEquals(Fields.VISIBLE, hide.tag());

        open("new");
        assertEquals(find(root(), "product").fallback().orElseThrow(), shown);
    }

    @Test
    void aCurrentClientGetsTheProductUnchanged() {
        open("new");
        WireNode product = find(root(), "product");

        assertEquals("bread", product.id());
        assertNull(find(root(), "button"));
    }
}
